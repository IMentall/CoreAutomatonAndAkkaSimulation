package org.example.fact;

public record TestResult(long timeoutSeconds, int testerId, boolean success, String stateName, String reason) implements Fact {}
