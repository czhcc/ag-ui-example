package com.ac.mcpapps.core;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SelectedTransactionSampleTest {
    private final ObjectMapper mapper = new ObjectMapper();

    @Test void separatesSelectedAccountsAndSubtotalsByCurrencyAndDirection() {
        var transactions = List.of(
                row("a1", "a", "b", "10.02", "CNY"),
                row("a2", "a", "c", "0.03", "CNY"),
                row("a3", "c", "a", "7.00", "USD"),
                row("a4", "c", "a", "2.50", "CNY"),
                row("b1", "b", "c", "100.00", "USD"));
        var data = mapper.valueToTree(Map.of("entityId", "root", "transactions", transactions));
        String a = SelectedTransactionSample.project(mapper, data, Set.of("a")).describe();
        assertTrue(a.contains("Root entity (graph provenance only): root"));
        assertTrue(a.contains("4 rows supplied from 4 matching rows"));
        assertTrue(a.contains("CNY OUT: 2 transactions, 10.05"));
        assertTrue(a.contains("USD IN: 1 transactions, 7.00"));
        assertTrue(a.contains("CNY IN: 1 transactions, 2.50"));
        assertFalse(a.contains("100.00"));
        assertFalse(a.contains("b1"));

        String b = SelectedTransactionSample.project(mapper, data, Set.of("b")).describe();
        assertTrue(b.contains("2 rows supplied from 2 matching rows"));
        assertTrue(b.contains("CNY IN: 1 transactions, 10.02"));
        assertTrue(b.contains("USD OUT: 1 transactions, 100.00"));
        assertFalse(b.contains("a3"));
        assertFalse(b.contains("not-for-model"));
    }

    @Test void capsSampleRowsAndUsesAmountsOnlyFromTheSuppliedRows() {
        var rows = new ArrayList<Map<String, Object>>();
        for (int i = 0; i < 22; i++) rows.add(row("sample-" + i, "a", "b", "0.10", "USD"));
        String sample = SelectedTransactionSample.project(mapper, mapper.valueToTree(Map.of(
                "entityId", "root", "transactions", rows, "filters", Map.of("minimumAmount", "0.10"))), Set.of("a")).describe();
        assertTrue(sample.contains("20 rows supplied from 22 matching rows"));
        assertTrue(sample.contains("USD OUT: 20 transactions, 2.00"));
        assertTrue(sample.contains("minimumAmount"));
        assertTrue(sample.contains("This context supplies at most 20 rows"));
        assertTrue(sample.contains("These are samples, not a complete ledger"));
        assertTrue(sample.contains("No links between inbound and outbound transactions are provided"));
        assertFalse(sample.contains("sample-20"));
    }

    @Test void displaysEveryVisibleRowAndKeepsCurrencyAndDirectionSubtotalsSeparate() {
        var sample = SelectedTransactionSample.project(mapper, mapper.valueToTree(Map.of(
                "entityId", "root-only",
                "filters", Map.of("startTime", "2025-04-01T09:00:00+08:00", "endTime", "2025-04-02T09:00:00+08:00",
                        "minimumAmount", "0.001"),
                "transactions", List.of(row("debit-1", "a", "b", "2.371", "CHF"),
                        row("debit-2", "a", "c", "0.629", "CHF"), row("credit", "c", "a", "19.57", "JPY"),
                        row("internal", "a", "b", "7.91", "CAD"),
                        row("foreign", "c", "d", "99.99", "GBP")))), Set.of("a", "b"));
        String facts = sample.facts();
        assertTrue(facts.contains("样本 4 笔"));
        assertTrue(facts.contains("2025-04-01T09:00:00+08:00 至 2025-04-02T09:00:00+08:00"));
        assertTrue(facts.contains("最低金额筛选：0.001"));
        assertTrue(facts.contains("debit-1｜未提供｜CHF｜所选账户间划转｜2.371"));
        assertTrue(facts.contains("debit-2｜未提供｜CHF｜转出｜0.629"));
        assertTrue(facts.contains("credit｜未提供｜JPY｜转入｜19.57"));
        assertTrue(facts.contains("CHF 所选账户间划转：2.371（1 笔）"));
        assertTrue(facts.contains("CHF 转出：0.629（1 笔）"));
        assertTrue(facts.contains("JPY 转入：19.57（1 笔）"));
        assertFalse(facts.contains("root-only"));
        assertFalse(facts.contains("foreign"));
        assertFalse(facts.contains("GBP"));
    }

    @Test void oneCurrencyShowsOnlyItsObservedDirectionAndAnEmptySelectionHasNoAmounts() {
        var graph = mapper.valueToTree(Map.of("transactions", List.of(row("only", "payer", "payee", "43.125", "EUR"))));
        String received = SelectedTransactionSample.project(mapper, graph, Set.of("payee")).facts();
        assertTrue(received.contains("EUR 转入：43.125（1 笔）"));
        assertFalse(received.contains("转出"));
        String sent = SelectedTransactionSample.project(mapper, graph, Set.of("payer")).facts();
        assertTrue(sent.contains("EUR 转出：43.125（1 笔）"));
        assertFalse(sent.contains("转入"));
        String empty = SelectedTransactionSample.project(mapper, graph, Set.of("different")).facts();
        assertTrue(empty.contains("样本 0 笔"));
        assertTrue(empty.contains("没有交易样本"));
        assertFalse(empty.contains("43.125"));
        assertFalse(empty.contains("小计"));
    }

    private static Map<String, Object> row(String id, String source, String target, String amount, String currency) {
        return Map.of("id", id, "source", source, "target", target, "amount", amount, "currency", currency,
                "unrelated", "not-for-model");
    }
}
