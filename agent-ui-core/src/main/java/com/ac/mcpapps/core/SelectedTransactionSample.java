package com.ac.mcpapps.core;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Projects the authorized graph snapshot into an account-scoped model context. */
final class SelectedTransactionSample {
    private static final int MAX_ROWS = 20;
    private static final List<String> ROW_FIELDS = List.of("id", "source", "target", "amount", "currency", "time");

    private record Group(String currency, String direction) {}
    private record Subtotal(int count, BigDecimal amount) {
        Subtotal add(Subtotal other) {
            return new Subtotal(count + other.count, amount.add(other.amount));
        }
    }

    private SelectedTransactionSample() {}

    static String describe(ObjectMapper mapper, JsonNode data, Set<String> selected) {
        var rows = mapper.createArrayNode();
        var subtotals = new LinkedHashMap<Group, Subtotal>();
        int matchingRows = 0;
        int unpricedRows = 0;
        for (var tx : data.path("transactions")) {
            boolean fromSelection = selected.contains(tx.path("source").asText());
            boolean toSelection = selected.contains(tx.path("target").asText());
            if (!fromSelection && !toSelection) continue;
            matchingRows++;
            if (rows.size() >= MAX_ROWS) continue;

            String direction = fromSelection && toSelection ? "INTERNAL" : fromSelection ? "OUT" : "IN";
            var row = mapper.createObjectNode();
            for (String field : ROW_FIELDS) {
                if (tx.hasNonNull(field)) row.set(field, tx.get(field));
            }
            row.put("direction", direction);
            rows.add(row);

            String currency = tx.path("currency").asText();
            BigDecimal amount = amount(tx.path("amount"));
            if (currency.isBlank() || amount == null) {
                unpricedRows++;
                continue;
            }
            subtotals.merge(new Group(currency, direction), new Subtotal(1, amount), Subtotal::add);
        }

        StringBuilder totals = new StringBuilder();
        subtotals.forEach((group, subtotal) -> totals.append("\n").append(group.currency()).append(' ')
                .append(group.direction()).append(": ").append(subtotal.count()).append(" transactions, ")
                .append(subtotal.amount().toPlainString()));
        return "Analysis scope: selected account(s) " + selected + "\n"
                + "Root entity (graph provenance only): " + data.path("entityId").asText() + "\n"
                + "Authorized graph filters: " + data.path("filters") + "\n"
                + "Selected-account transaction sample: " + rows.size() + " rows supplied from " + matchingRows
                + " matching rows in the filtered graph snapshot. This context supplies at most " + MAX_ROWS
                + " rows, independently of browser detail pages. These are samples, not a complete ledger.\n"
                + "Each row is a separate observation. No links between inbound and outbound transactions are provided.\n"
                + "Computed subtotals for supplied sample rows by currency and direction "
                + "(IN to selection, OUT from selection, INTERNAL within selection; no FX rate). "
                + "Rows without a usable currency or amount: " + unpricedRows + "."
                + totals + "\nSelected-account sample transactions: " + rows;
    }

    private static BigDecimal amount(JsonNode value) {
        try {
            return new BigDecimal(value.asText());
        } catch (NumberFormatException ignored) {
            return null;
        }
    }
}
