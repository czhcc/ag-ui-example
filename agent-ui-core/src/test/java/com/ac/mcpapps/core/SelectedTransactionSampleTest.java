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
        String a = SelectedTransactionSample.describe(mapper, data, Set.of("a"));
        assertTrue(a.contains("Root entity (graph provenance only): root"));
        assertTrue(a.contains("4 rows supplied from 4 matching rows"));
        assertTrue(a.contains("CNY OUT: 2 transactions, 10.05"));
        assertTrue(a.contains("USD IN: 1 transactions, 7.00"));
        assertTrue(a.contains("CNY IN: 1 transactions, 2.50"));
        assertFalse(a.contains("100.00"));
        assertFalse(a.contains("b1"));

        String b = SelectedTransactionSample.describe(mapper, data, Set.of("b"));
        assertTrue(b.contains("2 rows supplied from 2 matching rows"));
        assertTrue(b.contains("CNY IN: 1 transactions, 10.02"));
        assertTrue(b.contains("USD OUT: 1 transactions, 100.00"));
        assertFalse(b.contains("a3"));
        assertFalse(b.contains("not-for-model"));
    }

    @Test void capsSampleRowsAndUsesAmountsOnlyFromTheSuppliedRows() {
        var rows = new ArrayList<Map<String, Object>>();
        for (int i = 0; i < 22; i++) rows.add(row("sample-" + i, "a", "b", "0.10", "USD"));
        String sample = SelectedTransactionSample.describe(mapper, mapper.valueToTree(Map.of(
                "entityId", "root", "transactions", rows, "filters", Map.of("minimumAmount", "0.10"))), Set.of("a"));
        assertTrue(sample.contains("20 rows supplied from 22 matching rows"));
        assertTrue(sample.contains("USD OUT: 20 transactions, 2.00"));
        assertTrue(sample.contains("minimumAmount"));
        assertTrue(sample.contains("This context supplies at most 20 rows"));
        assertTrue(sample.contains("These are samples, not a complete ledger"));
        assertTrue(sample.contains("No links between inbound and outbound transactions are provided"));
        assertFalse(sample.contains("sample-20"));
    }

    private static Map<String, Object> row(String id, String source, String target, String amount, String currency) {
        return Map.of("id", id, "source", source, "target", target, "amount", amount, "currency", currency,
                "unrelated", "not-for-model");
    }
}
