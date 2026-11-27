# Architecture decisions

- `mcp-contract` is framework-neutral and contains semantic business/result contracts only.
- `mcp-server` owns query, aggregation, authorization boundaries and MCP exposure.
- `agent-ui-core` contains AgentScope adaptation, result retention, UI events, and app hosting.
- `agent-server` configures the example Agent, model, and MCP connections.
- `structuredContent` is the primary result path; text JSON exists only for interoperability.
- Presentation hints never contain renderer-specific code or configuration.
- Spring AI MCP server dependencies remain in the separate MCP service.
