package org.example.fact;

import java.util.Map;

public record FinalReport(long timeoutSeconds, int totalTests, int successfulTest, int failedTests, Map<Integer, TestResult> testResults) implements Fact {}
