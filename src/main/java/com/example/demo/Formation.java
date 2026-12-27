package com.example.demo;

import java.util.Arrays;
import java.util.List;

public enum Formation {
    FOUR_THREE_THREE("4-3-3", "LW CF RW", "LCM CM RCM", "LB LCB RCB RB", "GK"),
    FOUR_FOUR_TWO("4-4-2", "LS RS", "LM LCM RCM RM", "LB LCB RCB RB", "GK"),
    THREE_FIVE_TWO("3-5-2", "LS RS", "LM LCM CM RCM RM", "LCB CB RCB", "GK");

    private final String label;
    private final List<List<String>> rows;

    Formation(String label, String... rows) {
        this.label = label;
        this.rows = Arrays.stream(rows).map(row -> List.of(row.split(" "))).toList();
    }

    public String getLabel() {
        return label;
    }

    public List<List<String>> getRows() {
        return rows;
    }

    List<String> positions() {
        return rows.stream().flatMap(List::stream).toList();
    }
}
