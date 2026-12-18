const MAX_FRAME_UNITS = 1_000_000
const MAX_ERROR_BYTES = 16_384
const publicCodes = new Set(['INVALID_RESUME', 'INVALID_LAST_EVENT_ID', 'RUN_ID_CONFLICT'])

export interface ProtectedResponse {
    response: Response
    stop: (error: unknown) => Promise<void>
}

export async function protectAgentResponse(
    response: Response, signal?: AbortSignal, legacy?: {onEventId?: (id: string) => void},
): Promise<ProtectedResponse> {
    if (!response.ok) return {response: await safeErrorResponse(response, signal), stop: async () => {}}
    const contentType = response.headers.get('content-type')?.split(';')[0]?.trim().toLowerCase()
    if (!response.body || contentType !== 'text/event-stream') {
        await response.body?.cancel().catch(() => {})
        throw new Error('INVALID_CONTENT_TYPE')
    }

    const reader = response.body.getReader()
    const decoder = new TextDecoder()
    const encoder = new TextEncoder()
    let controller: ReadableStreamDefaultController<Uint8Array>
    let settlement: Promise<void> | undefined
    let current = ''
    let decoded = ''
    let offset = 0
    let previousBreak = false
    let pendingCR = false
    let ended = false

    const onAbort = () => { void stop(signal?.reason ?? new DOMException('Aborted', 'AbortError')) }

    function cleanup(cancel: boolean): Promise<void> {
        settlement ??= Promise.resolve().then(async () => {
            signal?.removeEventListener('abort', onAbort)
            try {
                if (cancel) await reader.cancel()
            } catch {
                // Cleanup cannot replace the transport or decoder error.
            } finally {
                reader.releaseLock()
                decoded = current = ''
            }
        })
        return settlement
    }

    function stop(error: unknown): Promise<void> {
        if (settlement) return settlement
        const done = cleanup(true)
        controller.error(error)
        return done
    }

    const stream = new ReadableStream<Uint8Array>({
        start(value) {
            controller = value
            signal?.addEventListener('abort', onAbort, {once: true})
            if (signal?.aborted) onAbort()
        },
        async pull(value) {
            try {
                while (!settlement) {
                    if (offset === decoded.length) {
                        if (ended) {
                            await cleanup(false)
                            value.close()
                            return
                        }
                        const next = await reader.read()
                        if (settlement) return
                        ended = next.done
                        decoded = ended ? decoder.decode() : decoder.decode(next.value, {stream: true})
                        offset = 0
                    }
                    while (offset < decoded.length) {
                        let unit = decoded[offset++]
                        if (pendingCR && unit === '\n') { pendingCR = false; continue }
                        pendingCR = unit === '\r'
                        if (pendingCR) unit = '\n'
                        if (unit === '\n' && previousBreak) {
                            const frame = current.slice(0, -1)
                            current = ''
                            previousBreak = false
                            const wire = legacy ? legacyFields(frame, legacy.onEventId) : frame
                            if (!settlement) value.enqueue(encoder.encode(wire + '\n\n'))
                            return
                        }
                        current += unit
                        previousBreak = unit === '\n'
                        if (current.length - Number(previousBreak) > MAX_FRAME_UNITS) {
                            throw new Error('AG-UI SSE frame exceeds the client limit')
                        }
                    }
                }
            } catch (error) {
                await stop(error)
            }
        },
        cancel() { return cleanup(true) },
    }, {highWaterMark: 0})

    return {response: new Response(stream, {status: response.status, headers: response.headers}), stop}
}

function legacyFields(frame: string, onEventId?: (id: string) => void): string {
    const lines = frame.split('\n')
    const id = lines.find(line => line.startsWith('id:'))?.slice(3).trim()
    if (id) onEventId?.(id)
    const data = lines.filter(line => line.startsWith('data:'))
    const singleEmpty = data.length === 1 && data[0].slice(5).trimStart() === ''
    return lines.flatMap(line => !line.startsWith('data:') ? [line] : singleEmpty ? [] : ['data:' + line.slice(5).trimStart()]).join('\n')
}

async function safeErrorResponse(response: Response, signal?: AbortSignal): Promise<Response> {
    const reader = response.body?.getReader()
    const decoder = new TextDecoder()
    let code = 'HTTP_STATUS'
    let bytes = 0
    let detail = ''
    let ended = false
    const onAbort = () => { void reader?.cancel().catch(() => {}) }
    signal?.addEventListener('abort', onAbort, {once: true})
    try {
        if (signal?.aborted) onAbort()
        if (reader) while (!ended) {
            const item = await reader.read()
            signal?.throwIfAborted()
            if (item.done) { ended = true; detail += decoder.decode(); break }
            bytes += item.value.byteLength
            if (bytes > MAX_ERROR_BYTES) { code = 'HTTP_BODY_LIMIT'; break }
            detail += decoder.decode(item.value, {stream: true})
        }
        if (ended) {
            try {
                const value: unknown = JSON.parse(detail)
                const offered = (value as {code?: unknown} | null)?.code
                if (typeof offered === 'string' && publicCodes.has(offered)) code = offered
            } catch { /* Unstructured and unsafe details remain private. */ }
        }
    } catch {
        signal?.throwIfAborted()
        code = 'HTTP_BODY_READ_FAILED'
    } finally {
        signal?.removeEventListener('abort', onAbort)
        if (!ended && !signal?.aborted) await reader?.cancel().catch(() => {})
        reader?.releaseLock()
    }
    return new Response(JSON.stringify({code}), {
        status: response.status, headers: {'content-type': 'application/json'},
    })
}
