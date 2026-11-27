package com.ac.mcpapps.core;

import com.ac.richui.core.text.BoundedText;
import com.ac.richui.core.text.SensitiveTextSanitizer;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Projects the authorized graph snapshot once for both model context and displayed facts. */
final class SelectedTransactionSample {
    private static final int MAX_ROWS = 20;
    private static final List<String> ROW_FIELDS = List.of("id", "source", "target", "amount", "currency", "time");
    private static final SensitiveTextSanitizer SANITIZER = new SensitiveTextSanitizer();

    private record Group(String currency, String direction) {}
    private record Subtotal(int count, BigDecimal amount) {
        Subtotal add(Subtotal other) {
            return new Subtotal(count + other.count, amount.add(other.amount));
        }
    }

    record Sample(String describe, String facts) {}

    private SelectedTransactionSample() {}

    static Sample project(ObjectMapper mapper, JsonNode data, Set<String> selected) {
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
        var filters = data.path("filters");
        String context = "Analysis scope: selected account(s) " + selected + "\n"
                + "Root entity (graph provenance only): " + data.path("entityId").asText() + "\n"
                + "Authorized graph filters: " + filters + "\n"
                + "Selected-account transaction sample: " + rows.size() + " rows supplied from " + matchingRows
                + " matching rows in the filtered graph snapshot. This context supplies at most " + MAX_ROWS
                + " rows, independently of browser detail pages. These are samples, not a complete ledger.\n"
                + "Each row is a separate observation. No links between inbound and outbound transactions are provided.\n"
                + "Computed subtotals for supplied sample rows by currency and direction "
                + "(IN to selection, OUT from selection, INTERNAL within selection; no FX rate). "
                + "Rows without a usable currency or amount: " + unpricedRows + "."
                + totals + "\nSelected-account sample transactions: " + rows;
        return new Sample(context, formatFacts(selected, filters, rows, matchingRows, subtotals, unpricedRows));
    }

    private static String formatFacts(Set<String> selected, JsonNode filters, ArrayNode rows,
                                      int matchingRows, Map<Group, Subtotal> subtotals, int unpricedRows) {
        StringBuilder text = new StringBuilder("已核对的交易样本\n所选账户：")
                .append(BoundedText.sanitizeAndLimit(String.join("、", selected), SANITIZER, 512))
                .append("\n筛选时间：").append(cell(filters.path("startTime").asText()))
                .append(" 至 ").append(cell(filters.path("endTime").asText()));
        if (filters.hasNonNull("minimumAmount")) {
            text.append("\n最低金额筛选：").append(cell(filters.path("minimumAmount").asText()));
        }
        text.append("\n样本 ").append(rows.size()).append(" 笔（授权筛选快照中符合所选账户的交易 ")
                .append(matchingRows).append(" 笔）。样本不代表完整账目。");
        if (rows.isEmpty()) return text.append("\n当前范围没有交易样本。").toString();

        text.append("\n\n逐笔交易（编号｜时间｜币种｜方向｜金额）");
        for (JsonNode row : rows) {
            BigDecimal value = amount(row.path("amount"));
            text.append("\n- ").append(cell(row.path("id").asText())).append("｜")
                    .append(cell(row.path("time").asText())).append("｜")
                    .append(cell(row.path("currency").asText())).append("｜")
                    .append(directionLabel(row.path("direction").asText())).append("｜")
                    .append(value == null ? "未提供可核对金额" : value.toPlainString());
        }
        text.append("\n\n按币种、方向的小计");
        subtotals.forEach((group, subtotal) -> text.append("\n- ").append(cell(group.currency())).append(' ')
                .append(directionLabel(group.direction())).append("：").append(subtotal.amount().toPlainString())
                .append("（").append(subtotal.count()).append(" 笔）"));
        if (unpricedRows > 0) {
            text.append("\n").append(unpricedRows).append(" 笔缺少可核对的金额或币种，未计入小计。");
        }
        return text.toString();
    }

    private static String directionLabel(String direction) {
        return switch (direction) {
            case "IN" -> "转入";
            case "OUT" -> "转出";
            default -> "所选账户间划转";
        };
    }

    private static String cell(String value) {
        if (value.isBlank()) return "未提供";
        return BoundedText.sanitizeAndLimit(value.replace('\n', ' ').replace('\r', ' ').replace('｜', ' '),
                SANITIZER, 80);
    }

    private static BigDecimal amount(JsonNode value) {
        try {
            BigDecimal amount = new BigDecimal(value.asText());
            // Keep decimal expansion and alignment bounded without rounding accepted amounts.
            return amount.precision() + Math.abs((long) amount.scale()) <= 64 ? amount : null;
        } catch (NumberFormatException ignored) {
            return null;
        }
    }
}
