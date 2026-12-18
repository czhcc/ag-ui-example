import test from 'node:test'
import assert from 'node:assert/strict'
import {randomUUID} from 'node:crypto'
import {streamAgent} from '../src/core/stream.ts'
import type {AgUiEvent} from '../src/core/types.ts'

const enabled = process.env.AC_LIVE_ACTIVITY_CLARIFICATION === '1'
const headers = {
    'X-Tenant-Id': process.env.AC_TEST_TENANT ?? 'local-tenant',
    'X-User-Id': process.env.AC_TEST_USER ?? 'local-user',
}
const base = process.env.AC_AGENTSCOPE_URL ?? 'http://localhost:8082'

for (const prompt of [
    '调用 kg_activity_statistics 查询 person-001 的活动城市统计，然后调用 ui_render 展示结果并给出文字总结。',
    '请查一下 person-001 的活动城市统计。我没有指定开始或结束时间，请按工具的查询规则处理。',
]) {
    test('Activity statistics ask for dates when neither bound was supplied: ' + prompt,
        {skip: !enabled, timeout: 180_000}, async () => {
            const events: AgUiEvent[] = []
            await streamAgent({
                threadId: 'activity-clarification-' + randomUUID(), runId: randomUUID(),
                state: {}, tools: [], context: [], forwardedProps: {},
                messages: [{id: randomUUID(), role: 'user', content: prompt}],
            }, event => events.push(event), AbortSignal.timeout(170_000), {
                url: base + '/api/agent', headers,
            })
            assert.equal(events[0]?.type, 'RUN_STARTED')
            assert.deepEqual(events.filter(e => e.type === 'RUN_FINISHED' || e.type === 'RUN_ERROR')
                .map(e => e.type), ['RUN_FINISHED'])
            assert.ok(!events.some(e => e.type === 'TOOL_CALL_START'))
            assert.ok(!events.some(e => e.type === 'CUSTOM' && ['ui.surface.create', 'ac.rich-ui.surface.create'].includes(e.name)))
            const answer = events.map(e => e.type === 'TEXT_MESSAGE_CONTENT' ? e.delta : '').join('')
            assert.match(answer, /开始|起始|起点/)
            assert.match(answer, /结束|截止|终点/)
            assert.match(answer, /提供|指定|告知|给出|请输入|补充/)
        })
}
