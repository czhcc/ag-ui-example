import {ref, watch} from 'vue'
import type {RunActivity} from '@ac/agent-ui'

const MAX_AGE = 30 * 60 * 1_000
const MAX_ENTRIES = 50
const MAX_BYTES = 32 * 1024
const labels = new Set(['finished', 'cancelled', 'interrupted', 'error', 'disconnected', 'aborted'])
type Entry = {time: number; status: RunActivity['status']}

export function clearLegacyHistory() {
    try {
        for (const key of Object.keys(sessionStorage)) {
            if (key === 'agent-thread-id' || key.startsWith('agent-history:')) sessionStorage.removeItem(key)
        }
    } catch { /* Storage may be disabled by the browser. */ }
}

export function useDemoHistory(identity: Record<string, string>) {
    const enabled = ref(false)
    const entries = ref<Entry[]>([])
    let key: string | undefined

    async function enable() {
        const identityDigest = await crypto.subtle.digest('SHA-256', new TextEncoder().encode(JSON.stringify(identity)))
        if (!enabled.value) return
        key = 'ac-agent-demo:v1:' + Array.from(new Uint8Array(identityDigest), byte => byte.toString(16).padStart(2, '0')).join('')
        try {
            const value = sessionStorage.getItem(key) ?? '[]'
            if (new TextEncoder().encode(value).byteLength > MAX_BYTES) { clear(); return }
            const parsed: unknown = JSON.parse(value)
            const now = Date.now()
            entries.value = Array.isArray(parsed) ? parsed.filter((entry: Entry) =>
                entry && labels.has(entry.status) && Number.isSafeInteger(entry.time)
                && entry.time <= now && entry.time > now - MAX_AGE).slice(-MAX_ENTRIES)
                .map(({time, status}) => ({time, status})) : []
        } catch { clear() }
    }

    function clear() {
        entries.value = []
        try { if (key) sessionStorage.removeItem(key) } catch { /* Storage is optional. */ }
    }

    function record(status: RunActivity['status']) {
        if (!enabled.value || !key || !labels.has(status)) return
        const time = Date.now()
        entries.value = [...entries.value.filter(item => item.time > time - MAX_AGE), {time, status}].slice(-MAX_ENTRIES)
        try { sessionStorage.setItem(key, JSON.stringify(entries.value)) } catch { /* Storage is optional. */ }
    }

    watch(enabled, value => { if (value) void enable().catch(clear); else clear() })
    return {enabled, entries, record, clear}
}
