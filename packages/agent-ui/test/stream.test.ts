import test from 'node:test'
import assert from 'node:assert/strict'
import {streamAgent} from '../src/core/stream.ts'

const encoder = new TextEncoder()
const request = {threadId: 'thread', runId: 'run', messages: []}
const event = (value: unknown, id?: string) => (id ? 'id:' + id + '\n' : '') + 'data:' + JSON.stringify(value) + '\n\n'
const known = {type: 'CUSTOM', name: 'demo.rich', value: '末😀'}
const wireFetch = (body: BodyInit) => async () => new Response(body, {headers: {'content-type': 'text/event-stream'}})

function source(parts: Uint8Array[], {open = false, failRead = false, cleanupFails = false} = {}) {
    let pulls = 0
    let cancels = 0
    const body = new ReadableStream({
        pull(controller) {
            const index = pulls++
            if (index < parts.length) { controller.enqueue(parts[index]); return }
            if (failRead) controller.error(new Error('fixture read failure'))
            else if (!open) controller.close()
        },
        cancel() {
            cancels++
            if (cleanupFails) throw new Error('fixture cancel failed')
        },
    }, {highWaterMark: 0})
    return {body, stats: () => ({pulls, cancels, locked: body.locked})}
}

test('stateless official decoding preserves multiline data, all splits, known events and legacy cursor order', async () => {
    const combined = event({type: 'FUTURE_EVENT', value: 'unknown'}, 'r:2')
        + event(known, 'r:3') + event({type: 'STEP_STARTED', stepName: 'official but outside legacy'}, 'r:4')
        + 'id:r:5\n: keep-alive\n\n' + 'id: \nid:r:6\n\n' + 'id:r:7\ndata:\t \n\n'
        + 'id:r:8\ndata:\u00a0' + JSON.stringify(known) + '\n\n' + event({type: 'CUSTOM'}, 'r:9')
    const expected = ['id:r:2', 'id:r:3', 'event:CUSTOM', 'id:r:4', 'id:r:5', 'id:r:7',
        'id:r:8', 'event:CUSTOM', 'id:r:9', 'event:CUSTOM']
    const signal = new AbortController().signal
    let splitPositions = 0
    for (const eol of ['\n', '\r\n', '\r']) {
        const bytes = encoder.encode(combined.replaceAll('\n', eol))
        for (let split = 0; split <= bytes.length; split++) {
            const parts = [bytes.subarray(0, split), bytes.subarray(split)].filter(chunk => chunk.length)
            const wire = source(parts)
            const trace = []
            await streamAgent(request, event => trace.push('event:' + event.type), signal, {
                credentials: 'include', lastEventId: 'previous:1', onEventId: id => trace.push('id:' + id),
                fetchImpl: async (_url, init) => {
                    assert.equal(init.signal, signal)
                    assert.equal(init.credentials, 'include')
                    assert.equal(init.headers.get('Last-Event-ID'), 'previous:1')
                    assert.equal(init.body, JSON.stringify(request))
                    return wireFetch(wire.body)()
                },
            })
            assert.deepEqual(trace, expected)
            assert.equal(wire.stats().locked, false)
            splitPositions++
        }
    }
    assert.equal(splitPositions, 1083)
    const events = []
    await streamAgent(request, e => events.push(e.type), undefined, {fetchImpl: wireFetch(
        '\n\n: keep-alive\n\ndata: {"type":"RUN_STARTED",\ndata: "threadId":"thread","runId":"run"}\n\n'
        + 'data: {"type":"RUN_FINISHED","threadId":"thread","runId":"run"}\n\n',
    )})
    assert.deepEqual(events, ['RUN_STARTED', 'RUN_FINISHED'])
})

test('malformed frames notify their cursor but never read or deliver a later frame', async () => {
    for (const bad of [null, [], 23, 'text', {}, {type: 1}, NaN]) {
        const trace = []
        const body = source([encoder.encode(event(known, 'r:1') + event(bad, 'r:2') + event(known, 'r:3'))], {open: true})
        await assert.rejects(streamAgent(request, message => trace.push(message.type), undefined, {
            onEventId: id => trace.push(id), fetchImpl: wireFetch(body.body),
        }), /AG-UI event must be a JSON object with a type/)
        assert.deepEqual(trace, ['r:1', 'CUSTOM', 'r:2'])
        assert.deepEqual(body.stats(), {pulls: 1, cancels: 1, locked: false})
    }
})

test('open malformed JSON fails with the decoder error and cleans up once without external Abort', async () => {
    for (const cleanupFails of [false, true]) {
        const body = source([encoder.encode('data:{"type":\n\n'), encoder.encode(event(known, 'r:3'))], {open: true, cleanupFails})
        const trace: unknown[] = []
        await assert.rejects(streamAgent(request, value => trace.push(value), undefined, {
            onEventId: id => trace.push(id), fetchImpl: wireFetch(body.body),
        }), SyntaxError)
        assert.deepEqual(trace, [])
        assert.deepEqual(body.stats(), {pulls: 1, cancels: 1, locked: false})
    }
})

test('limits UTF-16 frames and HTTP errors and distinguishes reading, abort and truncation', async () => {
    const prefix = 'data:{"type":"CUSTOM","name":"demo","value":"'
    for (const character of ['x', '😀']) {
        for (const over of [false, true]) {
            const size = 1_000_000 - prefix.length - 2 + Number(over)
            const encoded = prefix + character.repeat(Math.floor(size / character.length)) + 'x'.repeat(size % character.length) + '"}\n\n'
            const body = source([encoder.encode(encoded)], {open: over})
            const read = streamAgent(request, () => {}, undefined, {fetchImpl: wireFetch(body.body)})
            if (over) await assert.rejects(read, /exceeds the client limit/)
            else await read
            assert.equal(body.stats().locked, false)
            assert.equal(body.stats().cancels, Number(over))
        }
    }
    const unfinished = source([encoder.encode('data:' + '😀'.repeat(520_000))], {open: true})
    await assert.rejects(streamAgent(request, () => {}, undefined, {fetchImpl: wireFetch(unfinished.body)}), /exceeds/)
    assert.equal(unfinished.stats().cancels, 1)
    const bad = source([encoder.encode('data:')], {failRead: true})
    await assert.rejects(streamAgent(request, () => {}, undefined, {fetchImpl: wireFetch(bad.body)}), /fixture read failure/)
    assert.equal(bad.stats().locked, false)
    const aborted = source([encoder.encode('data:')], {open: true})
    const controller = new AbortController()
    const loading = streamAgent(request, () => {}, controller.signal, {fetchImpl: wireFetch(aborted.body)})
    setTimeout(() => controller.abort(), 5)
    await assert.rejects(loading, {name: 'AbortError'})
    assert.equal(aborted.stats().cancels, 1)
    assert.equal(aborted.stats().locked, false)
    const trace = []
    await streamAgent(request, e => trace.push(e.type), undefined, {
        fetchImpl: wireFetch(event(known) + 'data:{"type":"RUN_FINISHED"}'),
    })
    assert.deepEqual(trace, ['CUSTOM'])
    for (const [length, code] of [[16_384, 'HTTP_STATUS'], [16_385, 'HTTP_BODY_LIMIT']] as const) {
        const body = source([encoder.encode('private marker'.padEnd(length))], {open: length > 16_384})
        await assert.rejects(streamAgent(request, () => {}, undefined, {
            fetchImpl: async () => new Response(body.body, {status: 429}),
        }), (failure: Error) => failure.message.includes(code) && failure.message.includes('429') && !failure.message.includes('private marker'))
        assert.equal(body.stats().locked, false)
        assert.equal(body.stats().cancels, Number(length > 16_384))
    }
})
