import assert from 'node:assert/strict';
import { readFileSync, writeFileSync } from 'node:fs';
import { URL } from 'node:url';
import { HttpAgent } from '@ag-ui/client';
import Ajv2020 from 'ajv/dist/2020.js';

const [planPath, evidencePath] = process.argv.slice(2);
assert.ok(planPath && evidencePath, 'Pass the frozen RF-01 execution plan and a private evidence path');
const base = new URL(process.env.REVIEW_AGENT_URL);
assert.ok(['localhost', '127.0.0.1', '[::1]'].includes(base.hostname) && !base.username && !base.password,
  'The real-model smoke test connects to a local Agent service');
const plan = JSON.parse(readFileSync(planPath, 'utf8'));
const schema = JSON.parse(readFileSync(new URL('./schema.json', import.meta.url), 'utf8'));
const validate = new Ajv2020({ strict: false, validateFormats: false }).compile(schema);
assert.ok(plan.cases?.B?.prompt && plan.cases.B.expected, 'The plan must include the actual MCP time window and truth');

const headers = { 'X-Tenant-Id': 'rf02-review-demo', 'X-User-Id': 'rf02-official-client' };
const events = [];
const agent = new HttpAgent({
  url: new URL('/api/agent', base).href,
  threadId: 'rf02-model-smoke',
  initialMessages: [{ id: 'official-demo-input', role: 'user', content: plan.cases.B.prompt }],
  headers,
});
try {
  await agent.runAgent({ runId: 'rf02-model-smoke-1' }, {
    onEvent: ({ event }) => { events.push(event); },
  });
  events.forEach(event => assert.ok(validate(event), JSON.stringify(validate.errors)));
  const starts = events.filter(event => event.type === 'TOOL_CALL_START');
  for (const required of ['kg_activity_statistics', 'ui_render']) {
    const call = starts.find(event => event.toolCallName === required);
    assert.ok(call, 'Missing tool ' + required);
    assert.equal(events.filter(event => event.type === 'TOOL_CALL_RESULT' && event.toolCallId === call.toolCallId).length, 1);
  }
  const chart = events.find(event => event.type === 'CUSTOM' && event.name === 'ac.rich-ui.surface.create');
  assert.ok(!events.some(event => event.type === 'CUSTOM' && event.name === 'ui.surface.create'));
  assert.ok(chart?.value?.dataRef && chart.value.components.some(component => component.type === 'Chart'));
  assert.ok(events.some(event => event.type === 'TEXT_MESSAGE_CONTENT' && event.delta.trim()));
  assert.equal(events.filter(event => ['RUN_FINISHED', 'RUN_ERROR'].includes(event.type)).length, 1);
  assert.equal(events.at(-1).type, 'RUN_FINISHED');
  assert.ok(!events.at(-1).outcome || events.at(-1).outcome.type === 'success');
  console.log('Official HttpAgent received actual MCP tool results, standard terminal and Chart CUSTOM');
} finally {
  writeFileSync(evidencePath, JSON.stringify({ input: plan.cases.B, events }, null, 2), { flag: 'wx' });
}
