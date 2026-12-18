import {isRecognizedEvent, parseSSEStream, runHttpRequest} from '@ag-ui/client'
import {filter, map, tap} from 'rxjs'
import {protectAgentResponse} from './transport.ts'
import type {ProtectedResponse} from './transport.ts'
import type {AgUiEvent, ResultFetchContext, ResultPayload, ResultUnavailableReason, RunAgentInput} from './types'

export interface AgentStreamOptions {
    url?: string
    fetchImpl?: typeof fetch
    headers?: HeadersInit | (() => HeadersInit | Promise<HeadersInit>)
    credentials?: RequestCredentials
    lastEventId?: string
    onEventId?: (eventId: string) => void
}

export interface ResultRequestOptions extends AgentStreamOptions {
    resultUrl?: string
}

export class ResultUnavailableError extends Error {
    constructor(public readonly status: number, public readonly reason: ResultUnavailableReason) {
        super(reason === 'forbidden'
            ? 'You do not have access to this result.'
            : reason === 'expired'
                ? 'This result has expired. Run the query again.'
                : reason === 'not-found'
                    ? 'This result is no longer available.'
                    : `Result request failed (${status}).`)
        this.name = 'ResultUnavailableError'
    }
}

const legacyEvents = new Set<string>([
    'RUN_STARTED', 'RUN_FINISHED', 'RUN_ERROR',
    'TEXT_MESSAGE_START', 'TEXT_MESSAGE_CONTENT', 'TEXT_MESSAGE_END',
    'TOOL_CALL_START', 'TOOL_CALL_ARGS', 'TOOL_CALL_END', 'TOOL_CALL_RESULT',
    'STATE_SNAPSHOT', 'STATE_DELTA', 'CUSTOM',
    'REASONING_START', 'REASONING_MESSAGE_CHUNK', 'REASONING_MESSAGE_START', 'REASONING_MESSAGE_CONTENT',
    'REASONING_MESSAGE_END', 'REASONING_END',
])

/** Stateless official decoding for the existing stream/replay API. */
export async function streamAgent(
    request: RunAgentInput,
    onEvent: (event: AgUiEvent) => void,
    signal?: AbortSignal,
    options: AgentStreamOptions = {},
): Promise<void> {
    if (!request.threadId?.trim() || !request.runId?.trim()) throw new Error('AG-UI threadId and runId are required')
    if (!Array.isArray(request.messages)) throw new Error('AG-UI messages must be an array')
    let transport: ProtectedResponse | undefined
    const decoded = parseSSEStream(runHttpRequest(async () => {
        const headers = new Headers(await resolveHeaders(options.headers))
        headers.set('Accept', 'text/event-stream')
        headers.set('Content-Type', 'application/json')
        if (options.lastEventId) headers.set('Last-Event-ID', options.lastEventId)
        const response = await (options.fetchImpl ?? fetch)(options.url ?? '/api/agent', {
            method: 'POST', headers, credentials: options.credentials ?? 'same-origin',
            body: JSON.stringify(request), signal,
        })
        transport = await protectAgentResponse(response, signal, options)
        return transport.response
    }))
    await new Promise<void>((resolve, reject) => {
        decoded.pipe(map(value => {
            if (value === null || typeof value !== 'object' || Array.isArray(value) || typeof value.type !== 'string') {
                throw new Error('AG-UI event must be a JSON object with a type')
            }
            return value as AgUiEvent
        }), filter(event => legacyEvents.has(event.type) && isRecognizedEvent(event)), tap(onEvent)).subscribe({
            complete: resolve,
            error(error: unknown) {
                // The stateless decoder's internal subscription does not propagate teardown.
                void Promise.resolve(transport?.stop(error)).then(() => reject(error), () => reject(error))
            },
        })
    })
}

/** Fetches a stored result with run ownership and browser credentials. */
export async function fetchResult(
    dataRef: string,
    context: ResultFetchContext = {},
    options: ResultRequestOptions = {},
): Promise<ResultPayload> {
    if (!dataRef) throw new Error('dataRef is required')
    const doFetch = options.fetchImpl ?? fetch
    const base = options.resultUrl ?? '/api/results'
    const query = new URLSearchParams()
    if (context.threadId) query.set('threadId', context.threadId)
    if (context.runId) query.set('runId', context.runId)
    const queryString = query.toString()
    const suffix = queryString ? `?${queryString}` : ''
    const response = await doFetch(`${base.replace(/\/$/, '')}/${encodeURIComponent(dataRef)}${suffix}`, {
        method: 'GET',
        headers: await resolveHeaders(options.headers),
        credentials: options.credentials ?? 'same-origin',
        signal: context.signal,
    })
    if (!response.ok) {
        const reason: ResultUnavailableReason = response.status === 403
            ? 'forbidden'
            : response.status === 410
                ? 'expired'
                : response.status === 404 ? 'not-found' : 'http-error'
        throw new ResultUnavailableError(response.status, reason)
    }
    return (await response.json()) as ResultPayload
}

async function resolveHeaders(
    source?: HeadersInit | (() => HeadersInit | Promise<HeadersInit>),
): Promise<HeadersInit> {
    return typeof source === 'function' ? await source() : source ?? {}
}
