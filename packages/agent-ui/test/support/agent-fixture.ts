import {useAgent} from '../../src/core/useAgent.ts'

type Prototype = {type: string; [name: string]: unknown}
type Scenario = Prototype[] | ((input: Record<string, any>) => Prototype[])

export const custom = (name: string, value: unknown) => ({type: 'CUSTOM', name, value})
export const text = (delta: string, messageId = 'reply') => [
    {type: 'TEXT_MESSAGE_START', messageId, role: 'assistant'},
    {type: 'TEXT_MESSAGE_CONTENT', messageId, delta},
    {type: 'TEXT_MESSAGE_END', messageId},
]
export function agentFixture(scenarios: Scenario[]) {
    const requests: Record<string, any>[] = []
    const host = useAgent({threadId: 'thread', fetchImpl: async (_url, init) => {
        const input = JSON.parse(String(init?.body))
        const current = scenarios[requests.length]
        requests.push(input)
        const run = {runId: input.runId, threadId: input.threadId}
        const parts = typeof current === 'function' ? current(input) : current
        const frames = [{type: 'RUN_STARTED', ...run}, ...parts, {type: 'RUN_FINISHED', ...run}]
        return new Response(frames.map(e => 'data:' + JSON.stringify(e) + '\n\n').join(''),
            {headers: {'content-type': 'text/event-stream'}})
    }})
    return {host, requests}
}
