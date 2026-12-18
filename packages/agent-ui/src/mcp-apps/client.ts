import {inject, type InjectionKey} from 'vue'
import type {McpAppFollowup} from './types'

export interface McpAppsOptions {
    sandboxUrl: string
    headers?: () => HeadersInit | Promise<HeadersInit>
    credentials?: RequestCredentials
    fetchImpl?: typeof fetch
    url?: string
    signal?: AbortSignal
    onFollowup?: (intent: McpAppFollowup) => Promise<void>
    onSelection?: (instanceId: string, threadId: string, receipt: string | null, pending: boolean) => void
    isBusy?: () => boolean
}

export const appHostKey: InjectionKey<() => McpAppsOptions | undefined> = Symbol('agent-ui app host')
let defaults: McpAppsOptions | undefined

export function configureMcpApps(value: McpAppsOptions) { defaults = {...value} }

export function useAppOptions(): McpAppsOptions | undefined {
    const config = inject(appHostKey, () => defaults)()
    return config && {...config}
}

export async function appRequest<T>(config: McpAppsOptions, id: string, path = '', body?: unknown,
    method?: string, signal?: AbortSignal): Promise<T> {
    const headers = new Headers(await config.headers?.())
    headers.set('Content-Type', 'application/json')
    const boundSignal = signal && config.signal ? AbortSignal.any([signal, config.signal]) : signal ?? config.signal
    boundSignal?.throwIfAborted()
    const base = config.url ?? '/api/mcp-apps/instances'
    const response = await (config.fetchImpl ?? fetch)(base.replace(/\/$/, '') + '/' + encodeURIComponent(id) + path, {
        method: method ?? (body === undefined ? 'GET' : 'POST'),
        credentials: config.credentials ?? 'include', signal: boundSignal, headers,
        body: body === undefined ? undefined : JSON.stringify(body),
    })
    if (!response.ok) {
        const value = await response.json().catch(() => ({})) as {code?: unknown}
        throw new Error(typeof value.code === 'string' && /^APP_[A-Z_]{1,60}$/.test(value.code)
            ? value.code : 'APP_HTTP_' + response.status)
    }
    const value = await response.json() as T
    boundSignal?.throwIfAborted()
    return value
}
