import assert from 'node:assert/strict'
import {writeFile} from 'node:fs/promises'
import {pathToFileURL} from 'node:url'

/** Verify the demo data and freeze the exact positive input before any model run. */
export async function freezeActivityWindow(endpoint) {
    let sessionId
    let id = 0
    const person = 'person-001'

    async function rpc(method, params, notify = false) {
        const requestId = ++id
        const response = await fetch(endpoint, {
            method: 'POST', redirect: 'error', signal: AbortSignal.timeout(15000),
            headers: {
                'Content-Type': 'application/json', Accept: 'application/json, text/event-stream',
                ...(sessionId ? {'Mcp-Session-Id': sessionId, 'MCP-Protocol-Version': '2025-06-18'} : {}),
            },
            body: JSON.stringify({jsonrpc: '2.0', ...(notify ? {} : {id: requestId}), method, params}),
        })
        assert.ok(response.ok, method + ' returned HTTP ' + response.status)
        sessionId ??= response.headers.get('Mcp-Session-Id')
        if (notify) return
        const body = await response.text()
        const sse = body.split(/\r?\n/).find(line => line.startsWith('data:'))
        const message = JSON.parse(sse ? sse.slice(5) : body)
        assert.equal(message.id, requestId)
        assert.equal(message.error, undefined, method + ': ' + JSON.stringify(message.error))
        return message.result
    }

    await rpc('initialize', {protocolVersion: '2025-06-18', capabilities: {},
        clientInfo: {name: 'activity-window-test', version: '1'}})
    await rpc('notifications/initialized', {}, true)
    const {tools} = await rpc('tools/list', {})

    async function call(name, positional, named) {
        const tool = tools.find(item => item.name === name)
        assert.ok(tool, 'MCP did not advertise ' + name)
        const args = Object.fromEntries(Object.keys(tool.inputSchema.properties)
            .map(key => [key, /^arg\d+$/.test(key) ? positional[Number(key.slice(3))] : named[key]]))
        assert.ok(Object.values(args).every(value => value !== undefined), 'Unexpected MCP parameter for ' + name)
        const result = await rpc('tools/call', {name, arguments: args})
        assert.notEqual(result.isError, true)
        const envelope = result.structuredContent ?? JSON.parse(result.content[0].text)
        assert.equal(envelope.success, true)
        return {name, args, envelope}
    }

    // The demo seeds recent activity relative to the service's startup day.
    // These discovery bounds are never sent to the model.
    const now = Date.now()
    const start = new Date(now - 45 * 86400000).toISOString()
    const end = new Date(now + 4 * 86400000).toISOString()
    const discovery = await call('kg_list_activity', [person, start, end, ''],
        {personId: person, startTime: start, endTime: end, city: ''})
    assert.ok(discovery.envelope.data.length > 0, 'The demo activity discovery query is empty')
    const times = discovery.envelope.data.map(row => new Date(row.occurredAt).toISOString()).sort()
    const startTime = times[0]
    const endTime = times.at(-1)
    const byCity = {}
    for (const row of discovery.envelope.data) byCity[row.city] = (byCity[row.city] ?? 0) + 1

    const check = await call('kg_activity_statistics', [person, startTime, endTime], {personId: person, startTime, endTime})
    assert.deepEqual(Object.fromEntries(check.envelope.data.map(row => [row.city, row.count])), byCity)
    assert.equal(check.envelope.summary.count, Object.keys(byCity).length)
    assert.equal(check.envelope.presentation.mode, 'RECOMMENDED')
    const prompt = '调用 kg_activity_statistics 查询 ' + person + ' 从 ' + startTime + ' 到 ' + endTime
        + '（含两个端点）的活动城市统计。然后调用 ui_render 展示结果并给出文字总结。'
    return {frozenAt: new Date(now).toISOString(), person, startTime, endTime, prompt,
        expected: {groupCount: Object.keys(byCity).length, activityCount: times.length, byCity}, discovery, check}
}

if (process.argv[1] && import.meta.url === pathToFileURL(process.argv[1]).href) {
    const [endpoint, output] = process.argv.slice(2)
    assert.ok(endpoint && output, 'Usage: node activity-window.mjs <mcp-endpoint> <new-evidence-json>')
    const fixture = await freezeActivityWindow(endpoint)
    await writeFile(output, JSON.stringify(fixture, null, 2) + '\n', {flag: 'wx'})
}
