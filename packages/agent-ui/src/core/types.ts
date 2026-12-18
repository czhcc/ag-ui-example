import type {AGUIEvent, Interrupt, Message, ResumeEntry, RunAgentInput as OfficialRunAgentInput} from '@ag-ui/core'

export type {Message as AgUiMessage, Context as AgUiContext, Tool as AgUiTool} from '@ag-ui/core'
export type Role = Message['role']
export type AgUiEvent = AGUIEvent
export type AgUiInterrupt = Interrupt
export type AgUiResume = ResumeEntry
export type RunAgentInput = Pick<OfficialRunAgentInput, 'threadId' | 'runId' | 'messages'>
    & Partial<Omit<OfficialRunAgentInput, 'threadId' | 'runId' | 'messages'>>

export interface SurfaceComponent {
    id: string
    type: string
    props: {
        subType?: string
        title?: string
        description?: string
        encoding?: Record<string, unknown>
        options?: Record<string, unknown>
        drillDown?: DrillDownHint
        [key: string]: unknown
    }
}

export type SurfaceValidationCode =
    | 'UNKNOWN_PROFILE'
    | 'UNSUPPORTED_PROFILE_VERSION'
    | 'INVALID_SURFACE'

export interface SurfaceValidationIssue {
    code: SurfaceValidationCode
    message: string
}

export interface UiSurface {
    profile: string
    profileVersion: string
    surfaceId: string
    dataRef: string
    components: SurfaceComponent[]
    revision?: number
    threadId?: string
    runId?: string
    validationIssue?: SurfaceValidationIssue
}

export interface DrillDownHint {
    enabled: boolean
    dimension: string
    label?: string
    promptTemplate: string
}

export interface DrillDownEvent {
    question: string
    surfaceId: string
    dimension: string
    value: unknown
    runId?: string
    revision?: number
}

export type MessagePart =
    | {kind: 'mcp_app'; appInstanceId: string; descriptor: import('../mcp-apps/types').McpAppDescriptor}
    | {kind: 'text'; text: string}
    | {kind: 'ui'; surfaceId: string; surface: UiSurface}

export interface RichMessage {
    id: string
    runId: string
    role: Role
    parts: readonly MessagePart[]
    streaming?: boolean
    failed?: boolean
}

export interface SafeToolResult {
    kind?: string
    summary?: string
    resultRef?: string
}

export interface RunLogEntry {
    id: number
    time: string
    kind: 'run_start' | 'llm_start' | 'tool_start' | 'tool_end' | 'ui' | 'llm_end' | 'run_end' | 'error'
    title: string
    detail?: string
}

export interface RunActivity {
    id: string
    status: 'running' | 'finished' | 'interrupted' | 'cancelled' | 'disconnected' | 'aborted' | 'error'
    state?: unknown
    interrupts: readonly Interrupt[]
    reasoning: readonly string[]
    logs: readonly RunLogEntry[]
    subagents: readonly string[]
}

export interface ResultPayload {
    resultRef: string
    serverCode?: string
    toolName?: string
    data: unknown
    summary: {count?: number; description?: string} | null
    resultMeta?: {requestId?: string; generatedAt?: string; attributes?: Record<string, unknown>} | null
    expiresAtEpochMs?: number | null
}

export type ResultUnavailableReason = 'forbidden' | 'not-found' | 'expired' | 'http-error'

export interface ResultFetchContext {
    threadId?: string
    runId?: string
    signal?: AbortSignal
}

export type RendererProps = {
    component: SurfaceComponent
    result: ResultPayload
}

export type RendererComponent = abstract new (...args: never[]) => unknown

export interface AgentUiOptions {
    fetchResult?: (dataRef: string, context?: ResultFetchContext) => Promise<ResultPayload>
    resultUrl?: string
    resultHeaders?: HeadersInit | (() => HeadersInit | Promise<HeadersInit>)
    credentials?: RequestCredentials
    renderers?: Record<string, RendererComponent>
}
