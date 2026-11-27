import test from 'node:test'
import assert from 'node:assert/strict'
import {randomUUID} from 'node:crypto'
import {readFileSync} from 'node:fs'
import {streamAgent, fetchResult} from '../src/core/stream.ts'
import {createAgentUiState, reduceAgentUiEvent} from '../src/core/reducer.ts'
import type {AgUiEvent} from '../src/core/types.ts'

const enabled = process.env.AC_LIVE_PHASE_TWO === '1'
const base = process.env.AC_AGENTSCOPE_URL ?? 'http://localhost:8082'
const headers = {
    'X-Tenant-Id': process.env.AC_TEST_TENANT ?? 'local-tenant',
    'X-User-Id': process.env.AC_TEST_USER ?? 'local-user',
}
const source = readFileSync(new URL('../../../docs/测试问句.md', import.meta.url), 'utf8')
const section = source.slice(source.indexOf('## 15.'))
const prompts = new Map([...section.matchAll(/### 15\.(\d+)[^\r\n]*[\s\S]*?\r?\n> ([^\r\n]+)/g)]
    .map(match => [Number(match[1]), match[2]]))
const cases = [
    {number: 1, tool: 'kg_knowledge_overview', component: 'Metric', count: 3},
    {number: 2, tool: 'kg_entity_cards', component: 'EntityCard', count: 2},
    {number: 3, tool: 'kg_relation_tree', component: 'Tree', count: 2},
    {number: 4, tool: 'kg_activity_heatmap', component: 'Heatmap', count: 9},
    {number: 5, tool: 'kg_relationship_path', component: 'RelationshipPath', count: 2},
    {number: 6, tool: 'kg_evidence_chain', component: 'EvidenceChain', count: 2},
]

for (const item of cases) {
    test(`phase-two question 15.${item.number}: ${item.component}`, {skip: !enabled, timeout: 150_000}, async () => {
        const question = prompts.get(item.number)
        assert.ok(question, `Missing test question 15.${item.number}`)
        const threadId = `phase-two-${randomUUID()}`
        const runId = `phase-two-${randomUUID()}`
        const events: AgUiEvent[] = []
        const uiState = createAgentUiState()
        const signal = AbortSignal.timeout(140_000)
        await streamAgent({threadId, runId, state: {}, tools: [], context: [], forwardedProps: {},
            messages: [{id: randomUUID(), role: 'user', content: question}]},
        event => {
            events.push(event)
            reduceAgentUiEvent(uiState, event, runId)
            if (process.env.AC_TRACE_PHASE_TWO === '1'
                && ['TOOL_CALL_START', 'TOOL_CALL_ARGS', 'TOOL_CALL_RESULT', 'CUSTOM'].includes(event.type))
                process.stdout.write(`${item.number}: ${JSON.stringify(event).slice(0, 700)}\n`)
        }, signal, {url: `${base}/api/agent`, headers})
        assert.equal(events.at(-1)?.type, 'RUN_FINISHED', `Last event: ${JSON.stringify(events.at(-1))}`)
        assert.ok(events.some(event => event.type === 'TOOL_CALL_START'
            && event.toolCallName.includes(item.tool)), `Missing ${item.tool}`)
        const surfaces = events.filter(event => event.type === 'CUSTOM' && event.name === 'ui.surface.create')
        const matching = surfaces.find(event => event.type === 'CUSTOM'
            && (event.value as {components?: Array<{type: string}>})?.components?.[0]?.type === item.component)
        assert.ok(matching && matching.type === 'CUSTOM', `Missing ${item.component} surface`)
        const surface = matching.value as {surfaceId: string; dataRef: string; profileVersion: string}
        assert.equal(surface.profileVersion, '1.1')
        assert.ok(uiState.surfaces[surface.surfaceId], 'Frontend did not register the surface')
        assert.equal(uiState.surfaces[surface.surfaceId]?.validationIssue, undefined,
            `Surface rejected by frontend: ${JSON.stringify(uiState.surfaces[surface.surfaceId]?.validationIssue)}`)
        const result = await fetchResult(surface.dataRef, {threadId, runId, signal},
            {resultUrl: `${base}/api/results`, headers})
        assert.equal((result.data as unknown[]).length, item.count)
    })
}

test('phase-two question 15.7: same-run tree update', {skip: !enabled, timeout: 150_000}, async () => {
    const question = prompts.get(7)
    assert.ok(question)
    const threadId = `phase-two-${randomUUID()}`
    const runId = `phase-two-${randomUUID()}`
    const events: AgUiEvent[] = []
    const signal = AbortSignal.timeout(140_000)
    await streamAgent({threadId, runId, state: {}, tools: [], context: [], forwardedProps: {},
        messages: [{id: randomUUID(), role: 'user', content: question}]},
    event => {
        events.push(event)
        if (process.env.AC_TRACE_PHASE_TWO === '1'
            && ['TOOL_CALL_START', 'TOOL_CALL_ARGS', 'TOOL_CALL_RESULT', 'CUSTOM'].includes(event.type))
            process.stdout.write(`7: ${JSON.stringify(event).slice(0, 700)}\n`)
    }, signal, {url: `${base}/api/agent`, headers})
    assert.equal(events.at(-1)?.type, 'RUN_FINISHED')
    const created = events.find(event => event.type === 'CUSTOM' && event.name === 'ui.surface.create')
    const updated = events.find(event => event.type === 'CUSTOM' && event.name === 'ui.surface.update')
    assert.ok(created && created.type === 'CUSTOM')
    assert.ok(updated && updated.type === 'CUSTOM')
    assert.equal(events.filter(event => event.type === 'CUSTOM' && event.name === 'ui.surface.update').length, 1)
    const updateCall = events.findIndex(event => event.type === 'TOOL_CALL_START' && event.toolCallName === 'ui_update')
    assert.ok(events.indexOf(created) < updateCall && updateCall < events.indexOf(updated))
    const before = created.value as {surfaceId: string; dataRef: string}
    const after = updated.value as {surfaceId: string; dataRef: string; revision: number;
        components: Array<{id: string; type: string}>}
    assert.equal(after.surfaceId, before.surfaceId)
    assert.notEqual(after.dataRef, before.dataRef)
    assert.equal(after.revision, 2)
    assert.deepEqual(after.components.map(({id, type}) => ({id, type})), [{id: 'org-tree', type: 'Tree'}])
    const result = await fetchResult(after.dataRef, {threadId, runId, signal},
        {resultUrl: `${base}/api/results`, headers})
    assert.equal((result.data as unknown[]).length, 3)
})
