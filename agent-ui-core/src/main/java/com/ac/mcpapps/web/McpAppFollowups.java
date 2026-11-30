package com.ac.mcpapps.web;

import com.ac.agui.protocol.AgUiRunAgentInput;
import com.ac.mcpapps.core.McpAppException;
import com.ac.mcpapps.core.McpAppService;
import com.ac.richui.core.context.RunScope;
import com.agui.community.core.agent.Context;
import java.util.ArrayList;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Pattern;

/** Resolves authorized App facts before passing selected-account questions to the Agent. */
public final class McpAppFollowups {
    private static final Pattern SELECTED_ACCOUNT = Pattern.compile(
            "(?:所选|选中)账户(?=的|涉及|[\\s，,]*(?:交易|流水|资金|金额|币种|方向))"
                    + "|\\bselected account(?='s\\b|\\s+(?:transactions?|amounts?|involves?|was|is)\\b)",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern TRANSACTIONS = Pattern.compile(
            "交易|流水|金额|币种|方向|小计|\\b(?:transactions?|amounts?|currenc(?:y|ies)|subtotals?)\\b",
            Pattern.CASE_INSENSITIVE);
    private final McpAppService apps;

    public McpAppFollowups(McpAppService apps) { this.apps = apps; }

    public record Prepared(AgUiRunAgentInput input, String facts, String modelContext, boolean needsSelection) {}

    public AgUiRunAgentInput enrich(AgUiRunAgentInput input, RunScope scope) {
        return prepare(input, scope).input();
    }

    public Prepared prepare(AgUiRunAgentInput input, RunScope scope) {
        Optional<McpAppService.FollowupData> selection;
        Map<?, ?> props = input.forwardedProps() instanceof Map<?, ?> map ? map : Map.of();
        if (props.containsKey("appFollowupRef")) {
            Object ref = props.get("appFollowupRef");
            if (!(ref instanceof String text) || text.length() > 256) throw new McpAppException("APP_FOLLOWUP_INVALID");
            selection = Optional.of(apps.consumeFollowupData(text, scope));
        } else if (asksAboutSelectedTransactions(input)) {
            String receipt = props.get("appSelectionReceipt") instanceof String text && text.length() <= 256 ? text : null;
            try {
                selection = apps.recallSelectedTransactions(scope, receipt);
            } catch (McpAppException error) {
                if (error.code().equals("APP_FOLLOWUP_INVALID") || receipt == null) {
                    return new Prepared(input, "", "", true);
                }
                throw error;
            }
            if (selection.isEmpty()) return new Prepared(input, "", "", true);
        } else {
            return new Prepared(input, "", "", false);
        }
        return selection.map(value -> {
            var context = new ArrayList<Context>();
            context.add(new Context("Authorized MCP App selection", value.modelContext()));
            context.addAll(input.context());
            var enriched = new AgUiRunAgentInput(input.threadId(), input.runId(), input.parentRunId(), input.state(),
                    input.messages(), input.tools(), context, input.trustedForwardedProps(), input.resume());
            return new Prepared(enriched, value.facts(), value.modelContext(), false);
        }).orElseGet(() -> new Prepared(input, "", "", true));
    }

    private boolean asksAboutSelectedTransactions(AgUiRunAgentInput input) {
        if (input.messages().isEmpty() || !input.resume().isEmpty()) return false;
        var latest = input.messages().getLast();
        if (!"user".equals(latest.role().value()) || latest.content() == null) return false;
        return SELECTED_ACCOUNT.matcher(latest.content()).find() && TRANSACTIONS.matcher(latest.content()).find();
    }
}
