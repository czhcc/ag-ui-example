import test from 'node:test'
import assert from 'node:assert/strict'
import {HttpAgent} from '@ag-ui/client'
import {createRenderer, defineComponent, h} from 'vue'
import {useAgent} from '../src/core/useAgent.ts'
import {useResultContext} from '../src/core/registry.ts'
import {appRequest, useAppOptions} from '../src/mcp-apps/client.ts'
import {protectAgentResponse} from '../src/core/transport.ts'
import {agentFixture, custom, text} from './support/agent-fixture.ts'

const wireResponse = (frames: unknown[]) => new Response(frames.map(frame => 'data:' + JSON.stringify(frame) + '\n\n').join(''),
    {headers: {'content-type': 'text/event-stream'}})

test('official messages and state are deeply frozen; ordinary turns send only the current user message', async () => {
    const {host, requests} = agentFixture([
        [
            ...text('first', 'reply1'),
            {type: 'TOOL_CALL_START', toolCallId: 'call', toolCallName: 'test_tool', parentMessageId: 'reply1'},
            {type: 'TOOL_CALL_ARGS', toolCallId: 'call', delta: '{"count":1}'},
            {type: 'TOOL_CALL_END', toolCallId: 'call'},
            {type: 'STATE_SNAPSHOT', snapshot: {nested: {items: [{count: 1}]}}},
            {type: 'STATE_DELTA', delta: [{op: 'replace', path: '/nested/items/0/count', value: 2}]},
        ],
        text('second', 'reply2'),
    ])
    await host.send('first question')
    const state = host.state.value as {nested: {items: {count: number}[]}}
    const assistant = host.messages.value.find(message => message.id === 'reply1')
    assert.equal(assistant?.role, 'assistant')
    assert.equal(state.nested.items[0].count, 2)
    assert.throws(() => { state.nested.items[0].count = 3 }, TypeError)
    assert.throws(() => { state.nested.items.push({count: 5}) }, TypeError)
    assert.throws(() => { assistant.content = 'changed' }, TypeError)
    assert.throws(() => { assistant.toolCalls[0].function.arguments = '{}' }, TypeError)
    await host.send('second question')
    assert.equal(host.messages.value.find(message => message.id === 'reply1')?.content, 'first')
    assert.equal(assistant.toolCalls[0].function.arguments, '{"count":1}')
    assert.deepEqual(requests.map(request => request.messages.map((m: {content: string}) => m.content)), [['first question'], ['second question']])
    assert.equal(host.threadId.value, 'thread')
    const originalRun = requests[0].runId
    assert.notEqual(requests[1].runId, originalRun)
    host.switchThread('other')
    assert.equal(host.messages.value.length, 0)
    assert.equal(requests.length, 2)
})

test('resume uses the complete selection, original run and official checkpoint, without a user message', async () => {
    const state = {table: {slot: 1}}
    const on = {id: 'a', reason: 'permission', expiresAt: new Date(Date.now() + 5 * 60_000).toISOString()}
    const second = {...on, id: 'b'}
    const output: any[] = []
    const host = useAgent({threadId: 'scope', fetchImpl: async (_input, init) => {
        const payload = JSON.parse(String(init?.body))
        output.push(payload)
        const {threadId, runId, parentRunId} = payload
        return wireResponse(output.length === 1 ? [
            {type: 'RUN_STARTED', threadId, runId}, {type: 'STATE_SNAPSHOT', snapshot: state},
            {type: 'RUN_FINISHED', runId, threadId, outcome: {type: 'interrupt', interrupts: [on, second]}},
        ] : [{type: 'RUN_STARTED', runId, threadId, parentRunId}, {type: 'RUN_FINISHED', runId, threadId}])
    }})
    const parent = await host.send('first')
    assert.deepEqual(host.interrupts.value.map(interrupt => interrupt.id), ['a', 'b'])
    await assert.rejects(host.resume({a: 'approve'}), /全部审批/)
    assert.equal(output.length, 1)
    await host.resume({a: 'approve', b: 'cancel'})
    assert.equal(output[1].parentRunId, parent)
    assert.deepEqual(output[1].messages, [])
    assert.deepEqual(output[1].state, state)
    assert.deepEqual(output[1].resume, [
        {interruptId: 'a', status: 'resolved', payload: {approved: true}}, {interruptId: 'b', status: 'cancelled'},
    ])
    assert.equal(host.messages.value.filter(message => message.role === 'user').length, 1)
})

test('scoped App and Result bindings do not mix hosts or revive a disposed host', async () => {
    const renderer = createRenderer({
        createElement: () => ({}), createText: () => ({}), createComment: () => ({}),
        insert() {}, remove() {}, setText() {}, setElementText() {}, patchProp() {},
        parentNode: () => null, nextSibling: () => null,
    })
    const seen: {url: string; user: string | null; credentials?: RequestCredentials}[] = []
    let reply!: () => void
    const held = new Promise<void>(resolve => { reply = resolve })
    function mount(label: string) {
        let appConfig: ReturnType<typeof useAppOptions>
        let result!: ReturnType<typeof useResultContext>
        const child = defineComponent({setup() {
            appConfig = useAppOptions()
            result = useResultContext()
            return () => h('span')
        }})
        const app = renderer.createApp(defineComponent({setup() {
            useAgent({threadId: 'same', headers: {'X-User-Id': label}, credentials: 'include',
                app: {sandboxUrl: 'https://sandbox.invalid', url: '/app-' + label},
                result: {resultUrl: '/result-' + label},
                fetchImpl: async (url, init) => {
                    seen.push({url: String(url), user: new Headers(init?.headers).get('X-User-Id'), credentials: init?.credentials})
                    if (String(url).includes('/late')) await held
                    return Response.json({resultRef: 'demo-result', scenario: label})
                }})
            return () => h(child)
        }}))
        app.mount({})
        assert.ok(appConfig)
        const bound = appConfig
        return {app: (id: string) => appRequest(bound, id), result: (id: string) => result.fetchResult(id, {threadId: 'same'}),
            dispose: () => app.unmount()}
    }
    const a = mount('a'), b = mount('b')
    await Promise.all([b.result('one'), a.app('one'), b.app('two'), a.result('two')])
    const old = a.app('late')
    const rejection = assert.rejects(old, {name: 'AbortError'})
    await Promise.resolve()
    a.dispose()
    await b.result('after')
    reply()
    await rejection
    b.dispose()
    assert.equal(seen.length, 6)
    assert.ok(seen.every(item => item.url.includes('-' + item.user + '/') && item.credentials === 'include'))
})

test('official main transport retains STEP events and isolates a truncated terminal', async () => {
    const received: string[] = []
    const ids = {runId: 'main', threadId: 'thread'}
    const frames = [
        {type: 'RUN_STARTED', ...ids},
        {type: 'FUTURE_EVENT'},
        {type: 'STEP_STARTED', stepName: 'demo'},
        custom('demo.visible', {}),
        {type: 'STEP_FINISHED', stepName: 'demo'},
        {type: 'RUN_FINISHED', ...ids},
    ]
    const agent = new HttpAgent({url: 'http://fixture.invalid', threadId: ids.threadId,
        fetch: async () => (await protectAgentResponse(wireResponse(frames))).response})
    await agent.runAgent({runId: ids.runId}, {onEvent: ({event}) => { received.push(event.type) }})
    assert.deepEqual(received, ['RUN_STARTED', 'STEP_STARTED', 'CUSTOM', 'STEP_FINISHED', 'RUN_FINISHED'])
    const host = useAgent({threadId: 'thread', fetchImpl: async (_url, init) => {
        const {threadId, runId} = JSON.parse(String(init?.body))
        return new Response('data:' + JSON.stringify({type: 'RUN_STARTED', threadId, runId}) + '\n\n'
            + 'data:' + JSON.stringify({type: 'RUN_FINISHED', threadId, runId}), {headers: {'content-type': 'text/event-stream'}})
    }})
    const run = await host.send('question')
    assert.equal(host.activities.value[run!].status, 'disconnected')
})
