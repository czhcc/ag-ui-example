import {buildResumeArray, HttpAgent} from '@ag-ui/client'
import type {AgentSubscriber} from '@ag-ui/client'
import type {CustomEvent, Interrupt, Message, RunAgentInput} from '@ag-ui/core'
import {computed, getCurrentInstance, getCurrentScope, onScopeDispose, provide, shallowRef} from 'vue'
import {appHostKey} from '../mcp-apps/client.ts'
import type {McpAppsOptions} from '../mcp-apps/client.ts'
import {validateApp} from '../mcp-apps/types.ts'
import type {McpAppDescriptor, McpAppFollowup} from '../mcp-apps/types.ts'
import {safeToolResult, updateSurface, validateSurface} from './presentation.ts'
import {resultHostKey} from './registry.ts'
import {fetchResult} from './stream.ts'
import type {AgentStreamOptions, ResultRequestOptions} from './stream.ts'
import {protectAgentResponse} from './transport.ts'
import type {ProtectedResponse} from './transport.ts'
import type {DrillDownEvent, MessagePart, RichMessage, RunActivity, RunLogEntry, UiSurface} from './types.ts'

type Credentials = AgentStreamOptions['credentials']
type ResumeDecision = 'approve' | 'reject' | 'cancel'

export interface UseAgentOptions {
    threadId?: string
    url?: string
    fetchImpl?: typeof fetch
    headers?: AgentStreamOptions['headers']
    credentials?: Credentials
    metadata?: {locale?: string; timeZone?: string; clientName?: string}
    result?: ResultRequestOptions
    app?: Pick<McpAppsOptions, 'url' | 'sandboxUrl' | 'headers' | 'fetchImpl' | 'credentials'>
}

export interface SendOptions {
    signal?: AbortSignal
}

type Intent =
    | {kind: 'SEND' | 'CONTINUE'; message: Message; selectionReceipt?: string}
    | {kind: 'DRILL'; message: Message}
    | {kind: 'APP_FOLLOWUP'; message: Message; followup: McpAppFollowup}
    | {kind: 'RESUME'; parentRunId: string; checkpoint?: unknown; replies: NonNullable<RunAgentInput['resume']>}

type Segment =
    | {kind: 'text'; messageId: string; from: number; to: number}
    | {kind: 'ui' | 'mcp_app'; id: string; messageId?: string}
type Run = {
    id: string
    intent: Intent
    status: RunActivity['status']
    segments: Segment[]
    assistantIds: Set<string>
    openAssistantIds: Set<string>
    reasoningIds: Set<string>
    toolLabels: Map<string, string>
    logs: RunLogEntry[]
    subagents: string[]
    checkpoint?: unknown
    interrupts: Interrupt[]
    transport?: ProtectedResponse
    cancellation?: Promise<void>
}
type Selection = {receipt: string | null; pending: boolean}
type Session = {
    threadId: string
    agent: HttpAgent
    lifetime: AbortController
    active?: Run
    runs: Run[]
    paused?: Run
    selections: Map<string, Selection>
    followups: Set<string>
    surfaces: Map<string, UiSurface>
    apps: Map<string, McpAppDescriptor>
}

const customNames = new Map([
    ['ui.surface.create', 'create'], ['ac.rich-ui.surface.create', 'create'],
    ['ui.surface.update', 'update'], ['ac.rich-ui.surface.update', 'update'],
    ['mcp.app.create', 'app'], ['ac.mcp-apps.create', 'app'],
])
const uuid = () => globalThis.crypto?.randomUUID?.() ?? Date.now() + '-' + Math.random().toString(16).slice(2)
const object = (value: unknown): value is Record<string, unknown> =>
    value !== null && typeof value === 'object' && !Array.isArray(value)

function freezeJson<T>(value: T): T {
    function freeze(item: unknown): void {
        if (item && typeof item === 'object') {
            for (const child of Object.values(item)) freeze(child)
            Object.freeze(item)
        }
    }
    const clone = JSON.parse(JSON.stringify(value)) as T
    freeze(clone)
    return clone
}

function makeUser(content: string): Message {
    return {role: 'user', id: 'message-' + uuid(), content}
}

function prepareRequest(input: RunAgentInput, session: Session, run: Run, metadata: UseAgentOptions['metadata']): RunAgentInput {
    if (input.threadId !== session.threadId || input.runId !== run.id) throw new Error('AGENT_SCOPE_MISMATCH')
    const intent = run.intent
    const forwardedProps = {
        locale: metadata?.locale, timeZone: metadata?.timeZone, clientName: metadata?.clientName ?? '@ac/agent-ui',
        ...(intent.kind === 'CONTINUE' && intent.selectionReceipt ? {appSelectionReceipt: intent.selectionReceipt} : {}),
        ...(intent.kind === 'APP_FOLLOWUP' ? {
            appFollowupRef: intent.followup.appFollowupRef,
            appSelectionReceipt: intent.followup.selectionReceipt ?? undefined,
        } : {}),
    }
    if (intent.kind === 'RESUME') return {
        runId: run.id, threadId: session.threadId, messages: [], tools: [], context: [], forwardedProps,
        parentRunId: intent.parentRunId, state: intent.checkpoint, resume: intent.replies,
    }
    const messages = input.messages.filter(message => message.id === intent.message.id && message.role === 'user')
    if (messages.length !== 1) throw new Error('AGENT_MESSAGE_MISMATCH')
    return {
        threadId: session.threadId, runId: run.id, messages, tools: [], context: [], forwardedProps,
        state: {}, resume: [], ...(intent.kind === 'APP_FOLLOWUP' ? {parentRunId: intent.followup.parentRunId} : {}),
    }
}

function textOf(message?: Message): string {
    return typeof message?.content === 'string' ? message.content : ''
}

function recordCustom(session: Session, run: Run, event: CustomEvent, messages: readonly Readonly<Message>[]) {
    const wire = event as unknown as Record<string, unknown>
    if ((wire.runId != null && wire.runId !== run.id) || (wire.threadId != null && wire.threadId !== session.threadId)) return
    const action = customNames.get(event.name)
    const {value} = event
    if (!action && event.name.startsWith('subagent.')) {
        if (run.subagents.length < 20) run.subagents.push(event.name.slice(0, 128))
        return
    }
    if (!action && ['mcp.app.update', 'mcp.app.error', 'mcp.app.remove'].includes(event.name) && object(value)) {
        const app = typeof value.appInstanceId === 'string' && session.apps.get(value.appInstanceId)
        if (!app || app.originRunId !== run.id || !Number.isSafeInteger(value.revision) || Number(value.revision) <= app.revision) return
        const revision = Number(value.revision)
        session.apps.set(app.appInstanceId, {
            ...app, revision, needsSync: app.needsSync || revision !== app.revision + 1,
            ...(event.name === 'mcp.app.update' && typeof value.resultRef === 'string' ? {resultRef: value.resultRef} : {}),
            ...(event.name === 'mcp.app.error' ? {error: typeof value.code === 'string' ? value.code.slice(0, 128) : 'APP_FAILED'} : {}),
            ...(event.name === 'mcp.app.remove' ? {status: 'CLOSED'} : {}),
        })
        return
    }
    if (!action || !object(value)) return
    if (action === 'app') {
        const descriptor = validateApp(value, session.threadId, run.id)
        if (!descriptor || session.apps.has(descriptor.appInstanceId)) return
        session.apps.set(descriptor.appInstanceId, descriptor)
        run.segments.push({kind: 'mcp_app', id: descriptor.appInstanceId, messageId: descriptor.messageId})
        return
    }
    if (typeof value.surfaceId !== 'string') return
    const current = session.surfaces.get(value.surfaceId)
    if (action === 'update') {
        if (!current || current.runId !== run.id) return
        const next = updateSurface(current, value)
        if (next) session.surfaces.set(next.surfaceId, next)
        return
    }
    if (current) return
    const surface = validateSurface(value, session.threadId, run.id)
    if (!surface) return
    session.surfaces.set(surface.surfaceId, surface)
    const byTool = typeof wire.toolCallId === 'string' ? messages.find(message =>
        message.role === 'assistant' && message.toolCalls?.some(call => call.id === wire.toolCallId)) : undefined
    const attached = typeof wire.messageId === 'string' ? wire.messageId : byTool?.id
    const messageId = attached && run.assistantIds.has(attached) ? attached
        : run.openAssistantIds.size === 1 ? [...run.openAssistantIds][0] : undefined
    run.segments.push({kind: 'ui', id: surface.surfaceId, messageId})
}

// Ordered display segments only. Text is sliced from official messages.
function renderRun(run: Run, owner: Session, messages: Map<string, Message>): RichMessage[] {
    const result: RichMessage[] = []
    if (run.intent.kind !== 'RESUME') {
        const user = messages.get(run.intent.message.id)
        if (user) result.push({id: user.id, runId: run.id, role: 'user', parts: [{kind: 'text', text: textOf(user)}]})
    }
    const groups: {key: string; start: number; parts: MessagePart[]}[] = []
    for (const [start, segment] of run.segments.entries()) {
        const key = segment.messageId ?? 'unbound'
        const group = groups.at(-1)
        const parts = group?.key === key ? group.parts : []
        if (segment.kind === 'text') {
            const text = textOf(messages.get(segment.messageId)).slice(segment.from, segment.to)
            if (text) parts.push({kind: 'text', text})
        } else if (segment.kind === 'ui') {
            const surface = owner.surfaces.get(segment.id)
            if (surface) parts.push({kind: 'ui', surfaceId: segment.id, surface})
        } else {
            const descriptor = owner.apps.get(segment.id)
            if (descriptor) parts.push({kind: 'mcp_app', appInstanceId: segment.id, descriptor})
        }
        if (parts.length && group?.parts !== parts) groups.push({key, start, parts})
    }
    if (!groups.length && (run.status === 'running' || run.status === 'error' || run.logs.length)) {
        groups.push({key: 'pending', start: -1, parts: []})
    }
    return result.concat(groups.map(({start, parts}, index) => ({
        id: run.id + ':display:' + start,
        runId: run.id, role: 'assistant', parts,
        streaming: run.status === 'running' && index === groups.length - 1, failed: run.status === 'error',
    })))
}

function summarizeActivity(run: Run, source: Map<string, Message>): RunActivity {
    return {id: run.id, status: run.status, state: run.checkpoint, interrupts: run.interrupts, logs: run.logs,
        reasoning: [...run.reasoningIds].map(id => textOf(source.get(id)).slice(0, 16_000)).filter(Boolean),
        subagents: run.subagents}
}

export function useAgent(options: UseAgentOptions = {}) {
    const config = Object.freeze({...options,
        metadata: options.metadata && Object.freeze({...options.metadata}),
        app: options.app && Object.freeze({...options.app}), result: options.result && Object.freeze({...options.result}),
    })
    const url = config.url ?? '/api/agent'
    const request = config.fetchImpl ?? globalThis.fetch.bind(globalThis)
    const credentials = config.credentials ?? 'same-origin'
    let logId = 0
    let disposed = false
    let session: Session
    const threadId = shallowRef(options.threadId ?? 'thread-' + uuid())
    const activeRunId = shallowRef<string | null>(null)
    const error = shallowRef('')
    const snapshot = shallowRef(freezeJson({
        messages: [] as Message[], state: {} as unknown, richMessages: [] as RichMessage[],
        activities: {} as Record<string, RunActivity>, surfaces: [] as UiSurface[], apps: [] as McpAppDescriptor[],
        interrupts: [] as Interrupt[],
    }))

    function current(owner: Session) { return !disposed && owner === session && !owner.lifetime.signal.aborted }

    function publish(owner: Session, messages: readonly Readonly<Message>[] = owner.agent.messages, state: unknown = owner.agent.state) {
        if (!current(owner)) return
        const source = new Map(messages.map(message => [message.id, message]))
        snapshot.value = freezeJson({
            messages: messages.map(message => message.role === 'tool'
                ? {...message, content: JSON.stringify(safeToolResult(textOf(message)))}
                : message),
            state, richMessages: owner.runs.flatMap(run => renderRun(run, owner, source)),
            activities: Object.fromEntries(owner.runs.map(run => [run.id, summarizeActivity(run, source)])),
            surfaces: [...owner.surfaces.values()], apps: [...owner.apps.values()], interrupts: owner.paused?.interrupts ?? [],
        })
    }

    function makeSession(id: string): Session {
        const owner: Session = {
            threadId: id, lifetime: new AbortController(), runs: [], selections: new Map(),
            followups: new Set(), surfaces: new Map(), apps: new Map(),
            agent: new HttpAgent({url, threadId: id, fetch: async (address, init) => {
                const run = owner.active
                if (!run || !current(owner)) throw new Error('AGENT_SCOPE_MISMATCH')
                const input = prepareRequest(JSON.parse(String(init?.body)) as RunAgentInput, owner, run, config.metadata)
                const headers = new Headers(init?.headers)
                new Headers(await resolveHeaders()).forEach((value, key) => headers.set(key, value))
                const signal = init?.signal ? AbortSignal.any([init.signal, owner.lifetime.signal]) : owner.lifetime.signal
                signal.throwIfAborted()
                run.transport = await protectAgentResponse(
                    await request(address, {...init, headers, credentials, signal, body: JSON.stringify(input)}), signal,
                )
                return run.transport.response
            }}),
        }
        return owner
    }

    function resolveHeaders() {
        return typeof config.headers === 'function' ? config.headers() : config.headers ?? {}
    }

    session = makeSession(threadId.value)

    function log(run: Run, kind: RunLogEntry['kind'], title: string, detail?: string) {
        if (run.logs.length >= 250) return
        run.logs.push({id: ++logId, time: new Date().toLocaleTimeString(), kind, title: title.slice(0, 128), detail: detail?.slice(0, 2_000)})
    }

    function finish(run: Run, status: RunActivity['status']) {
        if (run.status !== 'running') return
        run.status = status
        const titles = {
            running: '执行中', finished: '本轮执行结束', interrupted: '等待人工处理', cancelled: '本轮已取消',
            disconnected: '连接中断，运行状态未确认', aborted: '本地读取已停止', error: '本轮执行失败',
        }
        log(run, 'run_end', titles[status])
    }

    function subscribe(owner: Session, run: Run): AgentSubscriber {
        const active = () => current(owner) && owner.active === run
        return {
            onRunStartedEvent() {
                if (active()) log(run, 'run_start', '本轮执行开始')
            },
            onTextMessageStartEvent({event}) {
                if (!active()) return
                if (!event.role || event.role === 'assistant') {
                    // Anchor preceding rich parts once, to the first assistant message in this Run.
                    if (run.assistantIds.size === 0) {
                        for (const segment of run.segments) {
                            if (segment.kind !== 'text') segment.messageId ??= event.messageId
                        }
                    }
                    run.assistantIds.add(event.messageId)
                    run.openAssistantIds.add(event.messageId)
                }
                log(run, 'llm_start', '开始生成回复')
            },
            onTextMessageEndEvent({event}) {
                if (!active()) return
                run.openAssistantIds.delete(event.messageId)
                log(run, 'llm_end', '回复生成完成')
            },
            onToolCallStartEvent({event}) {
                if (!active()) return
                if (run.toolLabels.size < 250) run.toolLabels.set(event.toolCallId, event.toolCallName)
                log(run, 'tool_start', '调用 ' + event.toolCallName)
            },
            onToolCallResultEvent({event, messages}) {
                if (!active()) return
                const parent = messages.find(message => message.role === 'assistant'
                    && message.toolCalls?.some(call => call.id === event.toolCallId))
                const name = parent?.role === 'assistant'
                    ? parent.toolCalls?.find(call => call.id === event.toolCallId)?.function.name : undefined
                const result = safeToolResult(typeof event.content === 'string' ? event.content : undefined)
                log(run, 'tool_end', (name ?? 'Tool') + ' 返回',
                    [result.summary, result.resultRef ? 'resultRef: ' + result.resultRef : ''].filter(Boolean).join('\n'))
                publish(owner)
            },
            onCustomEvent({event, messages}) {
                if (!active()) return
                recordCustom(owner, run, event, messages)
                if (customNames.has(event.name)) log(run, 'ui', event.name)
                publish(owner)
            },
            onStateSnapshotEvent({event}) {
                if (active()) run.checkpoint = freezeJson(event.snapshot)
            },
            onReasoningMessageContentEvent({event}) {
                if (active() && run.reasoningIds.size < 20) run.reasoningIds.add(event.messageId)
            },
            onTextMessageContentEvent({event, textMessageBuffer}) {
                if (!active() || !run.assistantIds.has(event.messageId)) return
                const from = textMessageBuffer.length
                const to = from + event.delta.length
                const last = run.segments.at(-1)
                if (last?.kind === 'text' && last.messageId === event.messageId && last.to === from) last.to = to
                else run.segments.push({kind: 'text', messageId: event.messageId, from, to})
            },
            onMessagesChanged({messages, state}) {
                if (active()) publish(owner, messages, state)
            },
            onStateChanged({messages, state}) {
                if (active()) publish(owner, messages, state)
            },
            onRunFinishedEvent(params) {
                if (!active() || params.event.runId !== run.id || params.event.threadId !== owner.threadId) return
                finish(run, params.outcome === 'cancelled' ? 'cancelled' : params.outcome === 'interrupt' ? 'interrupted' : 'finished')
                if (params.outcome === 'interrupt') {
                    run.interrupts = freezeJson(params.interrupts)
                    owner.paused = run
                } else if (run.intent.kind === 'RESUME') owner.paused = undefined
                publish(owner, params.messages, params.state)
            },
            onRunErrorEvent({event}) {
                if (!active()) return
                if (event.code === 'abort') finish(run, 'aborted')
                else {
                    const message = event.message.slice(0, 512)
                    error.value = message
                    log(run, 'error', event.code ?? '执行出错', message)
                    finish(run, 'error')
                }
                publish(owner)
            },
            onRunFailed({error: failure}) {
                if (active()) void run.transport?.stop(failure)
            },
        }
    }

    async function execute(intent: Intent, options: SendOptions = {}) {
        const owner = session
        if (!current(owner) || owner.active || options.signal?.aborted
            || (owner.paused && intent.kind !== 'RESUME')) return null
        const run: Run = {
            id: 'run-' + uuid(), intent, status: 'running', segments: [], assistantIds: new Set(),
            openAssistantIds: new Set(), reasoningIds: new Set(), toolLabels: new Map(), logs: [], subagents: [], interrupts: [],
        }
        owner.active = run
        owner.runs.push(run)
        activeRunId.value = run.id
        error.value = ''
        const externalAbort = () => {
            finish(run, 'aborted')
            owner.agent.abortRun()
            void run.transport?.stop(options.signal?.reason)
        }
        options.signal?.addEventListener('abort', externalAbort, {once: true})
        try {
            if (intent.kind !== 'RESUME') await owner.agent.addMessage(intent.message)
            publish(owner)
            if (options.signal?.aborted || !current(owner)) { finish(run, 'aborted'); return null }
            await owner.agent.runAgent({
                runId: run.id, ...(intent.kind === 'RESUME' ? {resume: intent.replies} : {}),
            }, subscribe(owner, run))
        } catch (failure) {
            if (current(owner) && run.status === 'running') {
                error.value = failure instanceof Error ? failure.message.slice(0, 512) : 'Agent connection failed'
                log(run, 'error', '连接失败', error.value)
                finish(run, 'error')
            }
        } finally {
            options.signal?.removeEventListener('abort', externalAbort)
            await run.transport?.stop(new DOMException('Run closed', 'AbortError')).catch(() => {})
            run.transport = undefined
            finish(run, 'disconnected')
            owner.active = undefined
            if (current(owner)) {
                activeRunId.value = null
                publish(owner)
            }
        }
        return run.id
    }

    function send(content: string, options?: SendOptions) {
        const question = content.trim()
        if (!question) return Promise.resolve(null)
        const selections = [...session.selections.values()]
        const selectionReceipt = selections.length === 1 && !selections[0].pending ? selections[0].receipt ?? undefined : undefined
        return execute({kind: session.runs.length ? 'CONTINUE' : 'SEND', message: makeUser(question), selectionReceipt}, options)
    }

    function drillDown(event: DrillDownEvent) {
        const surface = session.surfaces.get(event.surfaceId)
        if (!surface || surface.validationIssue || surface.threadId !== threadId.value
            || (event.runId !== undefined && surface.runId !== event.runId)
            || (event.revision !== undefined && surface.revision !== event.revision)
            || !surface.components.some(component => component.props.drillDown?.dimension === event.dimension
                && component.props.drillDown.enabled) || !event.question.trim()) return Promise.resolve(null)
        return execute({kind: 'DRILL', message: makeUser(event.question.trim())})
    }

    async function followup(owner: Session, intent: McpAppFollowup) {
        const app = intent.appInstanceId && owner.apps.get(intent.appInstanceId)
        const selection = intent.appInstanceId && owner.selections.get(intent.appInstanceId)
        const receipt = selection ? selection.receipt : null
        if (!current(owner) || !app || owner.active || owner.paused || owner.followups.has(intent.appFollowupRef)
            || !intent.appFollowupRef || !intent.question.trim() || intent.threadId !== owner.threadId
            || intent.parentRunId !== app.originRunId || (selection && selection.pending) || receipt !== (intent.selectionReceipt ?? null)) {
            throw new Error('APP_FOLLOWUP_INVALID')
        }
        owner.followups.add(intent.appFollowupRef)
        await execute({kind: 'APP_FOLLOWUP', message: makeUser(intent.question.trim()), followup: {...intent}})
    }

    function resume(decisions: Readonly<Record<string, ResumeDecision>>, options?: SendOptions) {
        const paused = session.paused
        if (!paused || Object.keys(decisions).length !== paused.interrupts.length
            || paused.interrupts.some(({id}) => !['approve', 'reject', 'cancel'].includes(decisions[id]))) {
            return Promise.reject(new Error('请选择全部审批项'))
        }
        const replies = buildResumeArray(paused.interrupts, Object.fromEntries(paused.interrupts.map(({id}) =>
            [id, decisions[id] === 'cancel' ? {status: 'cancelled'}
                : {status: 'resolved', payload: {approved: decisions[id] === 'approve'}}])))
        return execute({kind: 'RESUME', parentRunId: paused.id, checkpoint: paused.checkpoint, replies}, options)
    }

    function cancel() {
        const owner = session
        const run = owner.active
        if (!run || !current(owner) || run.status !== 'running') return Promise.resolve()
        run.cancellation ??= (async () => {
            try {
                const target = url.replace(/\/$/, '') + '/threads/' + encodeURIComponent(owner.threadId) + '/runs/' + encodeURIComponent(run.id)
                const response = await request(target, {method: 'DELETE', credentials, headers: await resolveHeaders(), signal: owner.lifetime.signal})
                if (response.status !== 202 && current(owner) && owner.active === run && run.status === 'running') {
                    error.value = '取消尚未确认（HTTP ' + response.status + '）'
                }
                await response.body?.cancel()
            } catch {
                if (current(owner) && owner.active === run) error.value = '取消尚未确认'
            }
        })()
        return run.cancellation
    }

    function closeSession(owner: Session) {
        owner.lifetime.abort()
        owner.agent.abortRun()
        owner.selections.clear()
        owner.followups.clear()
    }

    function switchThread(id = 'thread-' + uuid()) {
        if (disposed) return
        closeSession(session)
        threadId.value = id
        session = makeSession(id)
        error.value = ''
        activeRunId.value = null
        publish(session)
    }

    function dispose() {
        if (disposed) return
        disposed = true
        closeSession(session)
        activeRunId.value = null
    }

    if (getCurrentScope()) onScopeDispose(dispose)
    if (getCurrentInstance()) {
        provide(appHostKey, () => {
            const owner = session
            if (!config.app) return undefined
            return {
                ...config.app, headers: config.app.headers ?? resolveHeaders,
                credentials: config.app.credentials ?? credentials, fetchImpl: config.app.fetchImpl ?? request,
                signal: owner.lifetime.signal, isBusy: () => !current(owner) || !!owner.active || !!owner.paused,
                onFollowup: intent => followup(owner, intent),
                onSelection(id, thread, receipt, pending) {
                    if (!current(owner) || thread !== owner.threadId || !owner.apps.has(id)) return
                    if (receipt || pending) owner.selections.set(id, {receipt, pending})
                    else owner.selections.delete(id)
                },
            }
        })
        provide(resultHostKey, () => {
            const owner = session
            return (dataRef, context) => {
                if (!current(owner) || (context?.threadId && context.threadId !== owner.threadId)) {
                    return Promise.reject(new DOMException('Result scope closed', 'AbortError'))
                }
                const signal = context?.signal ? AbortSignal.any([context.signal, owner.lifetime.signal]) : owner.lifetime.signal
                return fetchResult(dataRef, {...context, signal}, {
                    ...config.result, headers: config.result?.headers ?? resolveHeaders,
                    credentials: config.result?.credentials ?? credentials, fetchImpl: config.result?.fetchImpl ?? request,
                }).then(result => {
                    signal.throwIfAborted()
                    return result
                })
            }
        })
    }

    return {
        threadId: computed(() => threadId.value), activeRunId: computed(() => activeRunId.value),
        running: computed(() => activeRunId.value !== null), error: computed(() => error.value),
        messages: computed(() => snapshot.value.messages), state: computed(() => snapshot.value.state),
        richMessages: computed(() => snapshot.value.richMessages), activities: computed(() => snapshot.value.activities),
        surfaces: computed(() => snapshot.value.surfaces), apps: computed(() => snapshot.value.apps),
        interrupts: computed(() => snapshot.value.interrupts), send, drillDown, cancel, resume, switchThread, dispose,
    }
}
