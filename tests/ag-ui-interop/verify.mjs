import assert from 'node:assert/strict';
import fs from 'node:fs';
import path from 'node:path';
import { spawn } from 'node:child_process';
import { HttpAgent } from '@ag-ui/client';
import Ajv2020 from 'ajv/dist/2020.js';

const evidence = process.env.RF02_EVIDENCE;
assert.ok(evidence, 'Set RF02_EVIDENCE to a protected output directory');
fs.mkdirSync(evidence, {recursive:true});
const surefireReport = new URL('../../agent-ui-core/target/surefire-reports/TEST-com.ac.agui.web.stream.AgUiEventStreamTest.xml', import.meta.url);
const classpath = process.env.RF02_TEST_CLASSPATH ??
  fs.readFileSync(surefireReport, 'utf8').match(/name="surefire\.test\.class\.path" value="([^"]+)"/)?.[1].replaceAll('&amp;', '&');
assert.ok(classpath, 'Run Maven tests or supply RF02_TEST_CLASSPATH');
const schema = JSON.parse(fs.readFileSync(new URL('./schema.json', import.meta.url)));
const ajv = new Ajv2020({ strict: false, allErrors: true, validateFormats: false });
ajv.addSchema(schema);
const validInput = ajv.getSchema(schema.$id + '#RunAgentInput');
const validFrame = ajv.getSchema(schema.$id);
const server = spawn(process.env.RF02_JAVA ?? 'java', ['-cp', classpath,
  'com.ac.agui.web.stream.AgUiInteropFixture', '--server.address=127.0.0.1', '--server.port=0',
  '--spring.main.web-application-type=reactive', '--ac.ag-ui.run-timeout=3s']);
let log = '';
const results = {};
const captures = [];
const actualFetch = globalThis.fetch;
globalThis.fetch = async (...args) => {
  const response = await actualFetch(...args);
  if (response.headers.get('content-type')?.includes('text/event-stream')) captures.push(response.clone().text());
  return response;
};
for (const stream of [server.stdout, server.stderr]) stream.on('data', chunk => { log += chunk.toString(); });

const frames = raw => raw.split(/\r?\n/).filter(line => line.startsWith('data:')).map(line => JSON.parse(line.slice(5)));
function verify(events) {
  assert.ok(events.length);
  for (const event of events) assert.ok(validFrame(event), JSON.stringify({ event, errors: validFrame.errors }));
  assert.equal(events.filter(e => ['RUN_FINISHED', 'RUN_ERROR'].includes(e.type)).length, 1);
  assert.ok(['RUN_FINISHED', 'RUN_ERROR'].includes(events.at(-1).type));
}
const user = content => ({ id: 'question', role: 'user', content });
const header = { 'X-Fixture-Subject': 'one' };
const postHeaders = { ...header, 'content-type': 'application/json' };
const input = (threadId, runId, messages) => ({threadId, runId, messages, protocolVersion: '1.0'});
const count = prefix => log.split(/\r?\n/).filter(line => line === prefix).length;
try {
  let port;
  for (let i = 0; i < 100 && !port; i++) {
    port = log.match(/Netty started on port (\d+)/)?.[1];
    if (server.exitCode !== null) throw Error(log);
    if (!port) await new Promise(resolve => setTimeout(resolve, 100));
  }
  assert.ok(port, log);
  const url = 'http://127.0.0.1:' + port + '/api/agent';
  const capabilities = await actualFetch(url+'/capabilities',{headers:header});
  assert.equal(capabilities.status,200);
  results.capabilities = await capabilities.json();
  assert.equal(results.capabilities.approvalArgumentEditing,false);
  async function send(name, body, status = 200, headers = postHeaders) {
    const response = await actualFetch(url, {method:'POST', headers, body:JSON.stringify(body), signal:AbortSignal.timeout(9000)});
    const raw = await response.text();
    results[name] = {status:response.status,body,raw};
    assert.equal(response.status, status, raw);
    if (status !== 200) return;
    const all = frames(raw);
    verify(all);
    return all;
  }
  async function official(name, threadId, messages, initialState, params) {
    const position = captures.length;
    const agent = new HttpAgent({ url, headers:header, threadId, initialMessages:messages, initialState });
    const observed = [];
    await agent.runAgent(params, { onEvent: ({event}) => { observed.push(event); } });
    const raw = await captures[position];
    const wire = frames(raw);
    results[name] = { wire, observed, state:agent.state };
    verify(wire);
    assert.deepEqual(wire, observed);
    return results[name];
  }
  const tools = await official('tool-state', 'tools', [user('tools')], { filter:'active', authority:'ignored' }, {runId:'tools-run'});
  assert.deepEqual(tools.state, {filter:'active'});
  assert.equal(tools.wire[1].type, 'STATE_SNAPSHOT');
  assert.equal(new Set(tools.wire.filter(e=>e.type==='TEXT_MESSAGE_START').map(e=>e.messageId)).size, 2);
  for (const value of ['alpha', 'beta']) {
    const call = tools.wire.filter(e=>e.toolCallId===value+'-call');
    assert.deepEqual(call.map(e=>e.type), ['TOOL_CALL_START','TOOL_CALL_ARGS','TOOL_CALL_ARGS','TOOL_CALL_END','TOOL_CALL_RESULT']);
    assert.deepEqual(JSON.parse(call.filter(e=>e.type==='TOOL_CALL_ARGS').map(e=>e.delta).join('')), {value});
    assert.ok(call[0].parentMessageId);
    assert.equal(count('INTEROP_EXEC '+value), 1);
  }
  assert.ok(!JSON.stringify(tools.wire).includes('OUTBOUND_CANARY'));
  assert.ok(!JSON.stringify(tools.wire).includes('FUTURE_CANARY'));
  const failure = await official('tool-fails', 'tool-fail', [user('tool-error')], undefined, {runId:'tool-fail'});
  const failedTool = failure.wire.find(e=>e.type==='TOOL_CALL_RESULT' && e.toolCallId==='failed-tool');
  assert.equal(JSON.parse(failedTool.content).kind,'TOOL_ERROR');
  assert.equal(count('INTEROP_EXEC failure'),1);
  assert.ok(!JSON.stringify(failure).includes('PRIVATE_TOOL_FAILURE'));
  const oversizeTool = await send('tool-bound',input('bound','tool-bound',[user('tool-overflow')]));
  assert.equal(oversizeTool.at(-1).type,'RUN_ERROR');
  assert.ok(!log.includes('INTEROP_EXEC '+ 'b'.repeat(10)));
  const canary = await official('argument-canary','canary',[user('argument-canary')],undefined,{runId:'canary'});
  assert.ok(canary.wire.some(event=>event.type==='TOOL_CALL_ARGS'));
  assert.equal(count('INTEROP_EXEC fixture@example.test'),1);
  assert.ok(!JSON.stringify(canary.wire).includes('fixture@example.test'));

  const mixed = input('media','mixed',[user([{type:'text',text:'first ',metadata:{futureHint:'safe extension'}},
    {type:'image',source:{type:'url',value:'https://example.invalid/demo'}},
    {type:'audio',source:{type:'data',value:'YQ==',mimeType:'audio/mpeg'}},
    {type:'document',source:{type:'file',value:'demo-file',provider:'other-provider'}},
    {type:'text',text:'second'}])]);
  assert.ok(validInput(mixed));
  assert.equal((await send('media',mixed)).find(e=>e.type==='TEXT_MESSAGE_CONTENT').delta,'first second');
  const bad = structuredClone(mixed);
  bad.runId='bad';
  bad.messages[0].content[1].source.type='unknown';
  assert.equal(validInput(bad),false);
  await send('media-malformed',bad,400);
  const unsafe = structuredClone(mixed);
  unsafe.runId='unsafe';
  unsafe.messages[0].content[1].source.value='file:///synthetic-fixture';
  await send('media-unsafe',unsafe,400);
  const mediaOnly = input('media','only',[user([mixed.messages[0].content[1]])]);
  assert.equal((await send('media-only',mediaOnly)).at(-1).type,'RUN_FINISHED');
  assert.ok(log.includes('INTEROP_MODEL first second'));
  await send('forged-developer',input('forged','developer',[{id:'s',role:'developer',content:'Synthetic spoof'}]),400);
  await send('forged-tool',input('forged','tool',[{id:'s',role:'tool',toolCallId:'fake',content:'Synthetic spoof'}]),400);
  await send('no-run-id',{threadId:'invalid',messages:[]},400);
  const malformedJson = await actualFetch(url,{method:'POST',headers:postHeaders,body:'{"runId":'});
  assert.equal(malformedJson.status,400);
  results.malformedJson = {status:malformedJson.status};
  await send('oversized',input('invalid','large',[user('x'.repeat(260000))]),400);
  await send('unknown-version',{...input('invalid','version',[user('safe')]),protocolVersion:'2.0'},400);
  const absent = await send('state-omitted',input('state','omitted',[user('safe')]));
  assert.ok(!absent.some(event=>event.type==='STATE_SNAPSHOT'));
  const scalar = await send('state-scalar',{...input('state','scalar',[user('safe')]),state:7});
  assert.equal(scalar[1].type,'STATE_SNAPSHOT');
  assert.equal(scalar[1].snapshot,7);
  const emptyState = await send('state-empty',{...input('state','empty',[user('safe')]),state:{}});
  assert.deepEqual(emptyState[1].snapshot,{});
  await send('state-null',{...input('state','null',[user('safe')]),state:null},400);
  const untrustedHeader = 'DEMO_HEADER_CANARY';
  const headerIsolation = await send('authentication-header-isolated',input('state','header',[user('public-text')]),200,
    {...postHeaders,Authorization:'Bearer '+untrustedHeader,Cookie:'demo_session='+untrustedHeader});
  assert.ok(!JSON.stringify(headerIsolation).includes(untrustedHeader));
  assert.ok(!log.includes(untrustedHeader));
  const firstScope = input('shared','same-id',[user('scope-memory')]);
  const first = await send('scope-seed',firstScope);
  const userChange = {...postHeaders,'X-Fixture-Subject':'other-user'};
  const tenantChange = {...postHeaders,'X-Fixture-Tenant':'other-tenant'};
  const askMemory = input('shared','same-id',[user('check-memory')]);
  const owners = await Promise.all([send('same-id-other-user',askMemory,200,userChange),
    send('same-id-other-tenant',askMemory,200,tenantChange)]);
  for (const wire of owners) assert.equal(wire.find(e=>e.type==='TEXT_MESSAGE_CONTENT').delta,'empty scope');
  const fromMemory = await send('scope-continued',input('shared','next-id',[user('check-memory')]));
  assert.equal(fromMemory.find(e=>e.type==='TEXT_MESSAGE_CONTENT').delta,'same scope');
  const replayed = await fetch(url,{method:'POST',headers:{...postHeaders,'Last-Event-ID':'same-id:1'},
    body:JSON.stringify(firstScope)});
  const replayWire = frames(await replayed.text());
  results.replay = {status:replayed.status,wire:replayWire};
  assert.equal(replayed.status,200);
  assert.deepEqual(replayWire,first.slice(1));
  await send('conflicting-run-id',askMemory,409);
  const shared = input('shared-consumer','same-payload',[user('parallel-consumer-canary')]);
  const consumers = await Promise.all(['same-body-one','same-body-two'].map(name=>send(name,shared)));
  assert.deepEqual(consumers[0],consumers[1]);
  assert.equal(count('INTEROP_MODEL parallel-consumer-canary'),1);
  const foreignReplay = await actualFetch(url,{method:'POST',headers:{...postHeaders,
    'X-Fixture-Subject':'not-part-of-the-run','Last-Event-ID':'same-id:1'},body:JSON.stringify(firstScope)});
  assert.equal(foreignReplay.status,400);
  results.foreignReplay = {status:foreignReplay.status};
  const longRun=input('replay-limit','long',[user('long-replay')]);
  const longFrames=await send('long-replay',longRun);
  assert.ok(longFrames.length>512);
  await send('expired-replay-without-cursor',longRun,410);
  const stale = await actualFetch(url,{method:'POST',headers:{...postHeaders,'Last-Event-ID':'long:1'},
    body:JSON.stringify(longRun)});
  assert.equal(stale.status,410);
  results.expiredReplay={status:stale.status};

  async function pause(thread, state, mode = 'permission') {
    const opened = await send(thread+'-parent',{...input(thread,'parent',[user(mode)]),state});
    const pending = opened.at(-1).outcome.interrupts;
    assert.equal(pending.length,2);
    assert.ok(pending.every(item=>item.responseSchema&&item.expiresAt&&!item.metadata));
    for (const {responseSchema} of pending) {
      assert.equal(responseSchema.additionalProperties,false);
      assert.deepEqual(Object.keys(responseSchema.properties).sort(),['approved','reason']);
      const accepts = ajv.compile(responseSchema);
      assert.ok(accepts({approved:true}));
      assert.ok(accepts({approved:false,reason:'Details'}));
      assert.ok(!accepts({approved:true,editedArgs:{value:'edited-safe-value'}}));
    }
    return pending.map(item=>({interruptId:item.id,status:'resolved',payload:{approved:item.toolCallId==='ask-one'}}));
  }
  function resume(thread,runId,decisions) {return {...input(thread,runId,[]),parentRunId:'parent',resume:decisions};}
  const set = await pause('approval');
  await send('wrong-subject',resume('approval','wrong-subject',set),400,{...postHeaders,'X-Fixture-Subject':'foreign'});
  await send('wrong-parent',{...resume('approval','wrong-parent',set),parentRunId:'foreign'},400);
  await send('missing',resume('approval','partial',set.slice(0,1)),400);
  await send('extra',resume('approval','extra',[...set,{interruptId:'extra',status:'cancelled'}]),400);
  await send('duplicate-entry',resume('approval','duplicates',[set[0],set[0]]),400);
  await send('wrong-type',resume('approval','type',[{...set[0],payload:{approved:'yes'}},set[1]]),400);
  await send('wrong-id',resume('approval','wrong-id',[{...set[0],interruptId:'not-the-original-id'},set[1]]),400);
  assert.equal(count('INTEROP_APPROVED allowed'),0);
  const accepted = await official('official-resume','approval',[],undefined,{runId:'accepted',parentRunId:'parent',resume:set});
  assert.equal(accepted.wire[0].parentRunId,'parent');
  assert.equal(accepted.wire.at(-1).type,'RUN_FINISHED');
  assert.equal(count('INTEROP_APPROVED allowed'),1);
  const racing = await pause('race');
  const contenders = await Promise.all(['a','b'].map(async id=>{
    const response = await actualFetch(url,{method:'POST',headers:postHeaders,body:JSON.stringify(resume('race',id,racing))});
    const raw = await response.text();
    results['race-'+id] = {status:response.status,raw};
    if (response.status===200) verify(frames(raw));
    return response.status;
  }));
  assert.deepEqual(contenders.sort(),[200,400]);
  await send('replay-rejected',resume('race','replay',racing),400);
  assert.equal(count('INTEROP_RECOVERY a')+count('INTEROP_RECOVERY b'),1);
  assert.equal(count('INTEROP_RECOVERY replay'),0);
  assert.equal(count('INTEROP_APPROVED allowed'),2);
  assert.equal(count('INTEROP_APPROVED refused'),0);
  const checkpoint = {approvalCase:'persisted',permissions:'canary'};
  const inherited = await pause('inherited',checkpoint);
  const recovered = await send('resume-inherited-state',resume('inherited','resumed',
    inherited.map(item=>({...item,payload:{approved:false}}))));
  assert.deepEqual(recovered.find(e=>e.type==='STATE_SNAPSHOT').snapshot,{approvalCase:'persisted'});
  assert.equal(count('INTEROP_STATE persisted'),2);
  assert.equal(count('INTEROP_APPROVED allowed'),2);
  assert.equal(count('INTEROP_APPROVED refused'),0);

  const abandoned = await pause('abandon');
  const abandonedFrames = await send('cancel-approval',resume('abandon','abandoned',
    abandoned.map(item=>({interruptId:item.interruptId,status:'cancelled'}))));
  assert.equal(abandonedFrames.at(-1).type,'RUN_FINISHED');
  const abandonedResults = abandonedFrames.filter(event=>event.type==='TOOL_CALL_RESULT');
  assert.equal(abandonedResults.length,2);
  assert.ok(abandonedResults.every(event=>JSON.parse(event.content).summary==='Tool approval was abandoned'));
  assert.equal(count('INTEROP_APPROVED allowed'),2);
  assert.equal(count('INTEROP_APPROVED refused'),0);

  async function advance(seconds) {
    const response = await actualFetch(new URL('/fixture/clock/'+seconds,url), {method:'POST'});
    assert.equal(response.status,200);
  }
  const aboutToExpire = await pause('before-expiry');
  const atExpiry = await pause('at-expiry');
  const pastExpiry = await pause('past-expiry');
  await advance(299);
  await send('before-timing-cutoff',resume('before-expiry','before',
    aboutToExpire.map(item=>({...item,payload:{approved:false}}))));
  await advance(1);
  await send('at-timing-cutoff',resume('at-expiry','equal',atExpiry),400);
  await advance(1);
  await send('beyond-timing-cutoff',resume('past-expiry','later',pastExpiry),400);
  const cleared = await send('past-expiry-abandoned',resume('past-expiry','clear',
    pastExpiry.map(item=>({interruptId:item.interruptId,status:'cancelled'}))));
  assert.equal(cleared.at(-1).type,'RUN_FINISHED');
  assert.equal(count('INTEROP_APPROVED allowed'),2);
  assert.equal(count('INTEROP_APPROVED refused'),0);

  for (const [mode, expectedCode] of [['permission-failure','INVALID_INPUT_ERROR'],['permission-timeout','RUN_TIMEOUT']]) {
    const prior = count('INTEROP_APPROVED allowed');
    const decisions = await pause(mode,undefined,mode);
    const body = resume(mode,'child',decisions);
    const attempted = await send(mode,body);
    assert.equal(attempted.at(-1).type,'RUN_ERROR');
    assert.equal(attempted.at(-1).code,expectedCode);
    assert.ok(!JSON.stringify(attempted).includes('PRIVATE_RESUME_FAILURE'));
    assert.equal(count('INTEROP_APPROVED allowed'),prior+1);
    assert.deepEqual(await send(mode+'-replay',body),attempted);
    await send(mode+'-resubmitted',resume(mode,'second',decisions),400);
    assert.equal(count('INTEROP_APPROVED allowed'),prior+1);
  }
  const beforeRecoveryCancel = count('INTEROP_APPROVED allowed');
  const recoveryScope = 'permission-cancel';
  const recoveryDecisions = await pause(recoveryScope,undefined,recoveryScope);
  const recoveryBody = resume(recoveryScope,'child',recoveryDecisions);
  const stopping = await actualFetch(url,{method:'POST',headers:postHeaders,body:JSON.stringify(recoveryBody)});
  for(let i=0;i<80&&count('INTEROP_APPROVED allowed')===beforeRecoveryCancel;i++) {
    await new Promise(resolve=>setTimeout(resolve,25));
  }
  const recoveryStop = await actualFetch(url+'/threads/'+recoveryScope+'/runs/child',{method:'DELETE',headers:header});
  const recoveryEvents = frames(await stopping.text());
  assert.equal(recoveryStop.status,202);
  verify(recoveryEvents);
  assert.equal(recoveryEvents.at(-1).outcome.type,'cancelled');
  assert.equal(count('INTEROP_APPROVED allowed'),beforeRecoveryCancel+1);
  assert.deepEqual(await send('recovery-cancel-replay',recoveryBody),recoveryEvents);
  await send('recovery-cancel-resubmit',resume(recoveryScope,'second',recoveryDecisions),400);
  assert.equal(count('INTEROP_APPROVED allowed'),beforeRecoveryCancel+1);
  results['recovery-cancelled'] = recoveryEvents;

  const response = await actualFetch(url,{method:'POST',headers:postHeaders,
    body:JSON.stringify(input('cancel','explicit',[user('slow')]))});
  const deletion = await actualFetch(url+'/threads/cancel/runs/explicit',{method:'DELETE',headers:header});
  assert.equal(deletion.status,202);
  const cancelled = frames(await response.text());
  results.cancelled = cancelled;
  verify(cancelled);
  assert.equal(cancelled.at(-1).outcome.type,'cancelled');
  assert.ok(count('INTEROP_CANCEL observed')>=1);
  const beforeRace = ['alpha','beta'].map(value=>count('INTEROP_EXEC '+value));
  const racingRun = await actualFetch(url,{method:'POST',headers:postHeaders,
    body:JSON.stringify(input('completion-race','completion-race',[user('tools')]))});
  const [close, racingBody] = await Promise.all([
    actualFetch(url+'/threads/completion-race/runs/completion-race',{method:'DELETE',headers:header}),
    racingRun.text(),
  ]);
  const racingFrames = frames(racingBody);
  verify(racingFrames);
  const racingTerminal = racingFrames.at(-1);
  assert.ok([202,404].includes(close.status));
  assert.equal(racingTerminal.type,'RUN_FINISHED');
  assert.equal(racingTerminal.outcome?.type==='cancelled',close.status===202);
  for (const [index,value] of ['alpha','beta'].entries()) {
    assert.ok(count('INTEROP_EXEC '+value)-beforeRace[index]<=1);
  }
  results['completion-cancel-race'] = {status:close.status,events:racingFrames,sideEffectsBefore:beforeRace,
    sideEffectsAfter:['alpha','beta'].map(value=>count('INTEROP_EXEC '+value))};
  const failed = await send('failed',input('failed','exception',[user('model-error')]));
  assert.equal(failed.at(-1).type,'RUN_ERROR');
  assert.ok(!JSON.stringify(failed).includes('PRIVATE_PROVIDER_ERROR'));
  const timeout = await send('timeout',input('deadline','timeout',[user('slow')]));
  assert.equal(timeout.at(-1).code,'RUN_TIMEOUT');

  // Same question, parent, fixture tools, and edited value as the independent RF-02-002 failure.
  const editThread = 'observed-schema-contract';
  const recoveryCount = () => log.split(/\r?\n/).filter(line=>line.startsWith('INTEROP_RECOVERY ')).length;
  const toolCount = () => log.split(/\r?\n/).filter(line=>line.startsWith('INTEROP_APPROVED ')).length;
  const beforeEdit = {nativeRecoveries:recoveryCount(),effects:toolCount()};
  const unedited = await pause(editThread);
  const edited = structuredClone(unedited);
  edited.find(item=>item.payload.approved).payload.editedArgs = {value:'edited-safe-value'};
  const disallowed = [
    ['with-edit',edited],
    ['with-edit-abandoned',edited.map(item=>item.payload.approved?{...item,status:'cancelled'}:item)],
    ['with-edit-on-envelope',[{...unedited[0],editedArgs:{value:'edited-safe-value'}},unedited[1]]],
    ['with-unrecognized-edit',[{...unedited[0],payload:{approved:true,arguments:{value:'edited-safe-value'}}},unedited[1]]],
    ['with-unrecognized-abandonment-edit',[{...unedited[0],status:'cancelled',payload:{arguments:{value:'edited-safe-value'}}},unedited[1]]],
  ];
  for (const [id,decisions] of disallowed) {
    await send(id,resume(editThread,id,decisions),400);
    assert.equal(JSON.parse(results[id].raw).code,'INVALID_RESUME');
    assert.equal(recoveryCount(),beforeEdit.nativeRecoveries);
    assert.equal(toolCount(),beforeEdit.effects);
  }
  const beforeControl = {nativeRecoveries:recoveryCount(),effects:toolCount()};
  const control = await official('same-parent-no-edit-control',editThread,[],undefined,{
    runId:'no-edit',parentRunId:'parent',resume:unedited,
  });
  assert.equal(control.wire[0].parentRunId,'parent');
  assert.equal(control.wire.at(-1).type,'RUN_FINISHED');
  for (const [id,kind] of [['ask-one','TOOL_RESULT'],['ask-two','TOOL_ERROR']]) {
    const outcomes = control.wire.filter(event=>event.type==='TOOL_CALL_RESULT'&&event.toolCallId===id);
    assert.equal(outcomes.length,1);
    assert.equal(JSON.parse(outcomes[0].content).kind,kind);
  }
  assert.equal(count('INTEROP_RECOVERY no-edit'),1);
  assert.equal(count('INTEROP_APPROVED edited-safe-value'),0);
  assert.equal(count('INTEROP_APPROVED refused'),0);
  assert.equal(recoveryCount(),beforeControl.nativeRecoveries+1);
  assert.equal(toolCount(),beforeControl.effects+1);
  assert.equal(log.split(/\r?\n/).filter(line=>line.startsWith('INTEROP_APPROVED ')).at(-1),'INTEROP_APPROVED allowed');
  results['editing-approval-counters'] = {
    beforeEdit,beforeControl,afterControl:{nativeRecoveries:recoveryCount(),effects:toolCount()},
    rejectedRunIds:disallowed.map(([id])=>id),
  };
  console.log('Native product Controller and Adapter: official HttpAgent/Schema, tools, state, media, HITL, cancel, errors and timeout');
} finally {
  globalThis.fetch = actualFetch;
  server.kill();
  fs.writeFileSync(path.join(evidence,'official-http-interop.json'),JSON.stringify(results,null,2));
  fs.writeFileSync(path.join(evidence,'official-http-interop-server.log'),log);
}
