import test from 'node:test'
import assert from 'node:assert/strict'
import {agentFixture, custom, text} from './support/agent-fixture.ts'

const app = {profile: 'ac.mcp-app', profileVersion: '1.0', appInstanceId: 'app_1', messageId: 'reply',
    threadId: 'thread', toolCallId: 'call', title: '资金流', resourceHash: 'sha256:' + 'a'.repeat(64),
    resultRef: 'result', revision: 1}

test('App mixes with text in order and deduplicates old/new creation', async () => {
    const [start, first, end] = text('之前')
    const {host} = agentFixture([input => {
        const model = {...app, originRunId: input.runId}
        return [start, first, custom('mcp.app.create', model), custom('ac.mcp-apps.create', model),
            {...first, delta: '之后'}, end,
            custom('mcp.app.update', {appInstanceId: 'app_1', revision: 2, resultRef: 'new'}),
            custom('mcp.app.update', {appInstanceId: 'app_1', revision: 1, resultRef: 'old'})]
    }])
    await host.send('question')
    assert.deepEqual(host.richMessages.value.find(message => message.role === 'assistant')?.parts.map(p => p.kind),
        ['text', 'mcp_app', 'text'])
    assert.equal(host.apps.value[0].resultRef, 'new')
})

test('App rejects forged scope, unknown versions, URLs and prototype keys', async () => {
    for (const change of [{threadId: 'other'}, {originRunId: 'other'}, {profileVersion: '9'},
        {resourceHash: 'url'}, {url: 'https://evil'}, {appInstanceId: '__proto__'}]) {
        const {host} = agentFixture([input => [custom('ac.mcp-apps.create', {...app, originRunId: input.runId, ...change})]])
        await host.send('question')
        assert.equal(host.apps.value.length, 0)
    }
})

test('App updates cannot cross creating runs and gaps require snapshot sync', async () => {
    const {host} = agentFixture([
        input => [custom('mcp.app.create', {...app, originRunId: input.runId}),
            custom('mcp.app.update', {appInstanceId: 'app_1', revision: 3, resultRef: 'new'})],
        [custom('mcp.app.remove', {appInstanceId: 'app_1', revision: 4})],
    ])
    await host.send('one')
    assert.equal(host.apps.value[0].needsSync, true)
    await host.send('two')
    assert.equal(host.apps.value[0].status, undefined)
})
