package com.ac.mcpapps.web;

import io.agentscope.core.agui.model.RunAgentInput;
import com.ac.mcpapps.core.McpAppException;
import com.ac.mcpapps.core.McpAppService;
import com.ac.richui.core.context.RunScope;
import io.agentscope.core.agui.model.AguiContext;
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

    public record Prepared(RunAgentInput input, String facts, String modelContext, boolean needsSelection) {}

    public RunAgentInput enrich(RunAgentInput input, RunScope scope) {
        return prepare(input, scope).input();
    }

    public Prepared prepare(RunAgentInput input, RunScope scope) {
        Optional<McpAppService.FollowupData> selection;
        Map<?, ?> props = input.getForwardedProps();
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
            var context = new ArrayList<AguiContext>();
            context.add(new AguiContext("Authorized MCP App selection", value.modelContext()));
            context.addAll(input.getContext());
            var enriched = new RunAgentInput(input.getThreadId(), input.getRunId(),
                    input.getMessages(), input.getTools(), context, input.getState(), Map.of(), input.getResume());
            return new Prepared(enriched, value.facts(), value.modelContext(), false);
        }).orElseGet(() -> new Prepared(input, "", "", true));
    }

    private boolean asksAboutSelectedTransactions(RunAgentInput input) {
        if (input.getMessages().isEmpty() || !input.getResume().isEmpty()) return false;
        var latest = input.getMessages().getLast();
        if (!latest.isUserMessage() || latest.getTextContent() == null) return false;
        return SELECTED_ACCOUNT.matcher(latest.getTextContent()).find() && TRANSACTIONS.matcher(latest.getTextContent()).find();
    }
}
