import {useAgent} from './useAgent.ts'
import type {AgUiEvent, AgUiResume, RunAgentInput} from './types.ts'
import type {AgentStreamOptions} from './stream.ts'

export interface UseConversationOptions {
    threadId?: string
    stream?: (input: RunAgentInput, onEvent: (event: AgUiEvent) => void, signal?: AbortSignal) => Promise<void>
    streamOptions?: AgentStreamOptions
    initialState?: unknown
    forwardedProps?: Record<string, unknown>
}

interface LegacySendOptions {parentRunId?: string; resume?: AgUiResume[]; signal?: AbortSignal}

/** Existing conversation entry point, backed by the same official host. */
export function useConversation(options: UseConversationOptions = {}) {
    const {threadId, stream, streamOptions, forwardedProps} = options
    const metadata = Object.fromEntries(Object.entries(forwardedProps ?? {})
        .filter(([key, value]) => ['locale', 'timeZone', 'clientName'].includes(key) && typeof value === 'string'))
    const agent = useAgent({
        threadId, metadata, url: streamOptions?.url, headers: streamOptions?.headers,
        credentials: streamOptions?.credentials,
        fetchImpl: stream ? async (url, init) => {
            if (init?.method === 'DELETE') return (streamOptions?.fetchImpl ?? fetch)(url, init)
            const encoder = new TextEncoder()
            const signal = init?.signal ?? undefined
            const input = JSON.parse(String(init?.body)) as RunAgentInput
            return new Response(new ReadableStream({
                start(controller) {
                    void stream(input, event => {
                        if (!signal?.aborted) controller.enqueue(encoder.encode('data: ' + JSON.stringify(event) + '\n\n'))
                    }, signal).then(() => controller.close(), error => controller.error(error)).catch(() => {})
                },
            }), {headers: {'Content-Type': 'text/event-stream'}})
        } : streamOptions?.fetchImpl,
    })
    function send(content: string, config: LegacySendOptions = {}) {
        if (!config.resume?.length) return agent.send(content, config)
        const ui = agent.interrupts.value
        if (config.resume.some(entry => !ui.some(interrupt => interrupt.id === entry.interruptId)
            || (entry.payload && typeof entry.payload === 'object' && 'editedArgs' in entry.payload))) {
            return Promise.reject(new Error('INVALID_RESUME'))
        }
        return agent.resume(Object.fromEntries(config.resume.map(entry =>
            [entry.interruptId, entry.status === 'cancelled' ? 'cancel'
                : (entry.payload as {approved?: unknown} | undefined)?.approved === true ? 'approve' : 'reject'])), config)
    }
    return {...agent, messages: agent.richMessages, sending: agent.running, send}
}
