# @ac/agent-ui

Vue 3 rich-interaction SDK for AG-UI. The official `@ag-ui/client` HttpAgent owns standard messages,
tool calls, state and run processing. The Vue SDK adds rich presentation, result loading and MCP
Apps. The example backend is the AgentScope service `agent-server`.

## Connect an agent

Call `useAgent` from the Vue component setup that owns the conversation and its rich components.

```ts
import {useAgent} from '@ac/agent-ui'

const agent = useAgent({
  credentials: 'include',
  app: {sandboxUrl: 'https://sandbox.example.org/'},
})

await agent.send('Show recent activity')
```

Bind `agent.richMessages.value` to `RichMessageView`. Standard messages and State are deeply
read-only reactive projections. Use `cancel`, `resume`, `drillDown` and `switchThread` for the
corresponding actions. Vue scope disposal closes the session; call `dispose` for use outside
a Vue scope. The SDK keeps conversation history in memory.

`streamAgent` remains available for integrations that need raw per-event callbacks and cursors
instead of a Vue conversation. It uses the official decoder without managing conversation state.
New conversations should use `useAgent`; `useConversation` delegates to that same implementation.

## Rich UI and result access

The default wire names are `ac.rich-ui.surface.create`, `ac.rich-ui.surface.update` and
`ac.mcp-apps.create`. The Vue SDK also accepts the corresponding older names. Surface profiles
`ac.rich-ui/1.0` and `ac.rich-ui/1.1` are supported. Invalid surfaces, unknown components
and unavailable results show a safe fallback.

Set the `result` and `app` options on the owning `useAgent` to customize the two APIs. Result
requests carry their owning thread and run, with distinct safe responses for 403, 404 and 410.
Use same-origin credentials or gateway-injected identity in production. The server authorizes
each result and App request.

```ts
import {registerRenderer} from '@ac/agent-ui'
import HeatmapRenderer from './HeatmapRenderer.vue'

registerRenderer('Heatmap', HeatmapRenderer)
```

Renderers receive `{component, result}`. Execution logs and activity panels project safe tool
summaries from standard event data.
