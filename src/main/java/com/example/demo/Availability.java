package com.example.demo;

public enum Availability {
    UNDECIDED("Undecided"), AVAILABLE("Available"), UNAVAILABLE("Unavailable");

    private final String label;

    Availability(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
