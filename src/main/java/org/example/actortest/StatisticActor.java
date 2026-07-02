package org.example.actortest;

import akka.actor.typed.Behavior;
import akka.actor.typed.javadsl.AbstractBehavior;
import akka.actor.typed.javadsl.ActorContext;
import akka.actor.typed.javadsl.Behaviors;
import akka.actor.typed.javadsl.Receive;
import org.example.fact.Fact;
import org.example.fact.FinalReport;
import org.example.fact.PrintStats;
import org.example.fact.TestResult;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.Map;
import java.util.stream.Collectors;

class StatisticActor extends AbstractBehavior<Fact> {

    static Behavior<Fact> create() {
        return Behaviors.setup(StatisticActor::new);
    }

    private StatisticActor(ActorContext<Fact> context) {
        super(context);
    }

    @Override
    public Receive<Fact> createReceive() {
        return newReceiveBuilder()
                .onMessage(PrintStats.class, this::onPrintStats)
                .build();
    }

    private Behavior<Fact> onPrintStats(PrintStats stats) throws IOException {
        FinalReport report = stats.report();

        //Берем шаблон для формирования отчета
        String template = Files.readString(Path.of("src/main/resources/templates/ux_report.html"));

        //Готовим данные
        double successRate = (double) 100 * report.successfulTest() / Math.max(1, report.totalTests());

        Map<String, Long> reasonCounts = report.testResults().values().stream()
                .filter(r -> !r.success())
                .collect(Collectors.groupingBy(TestResult::reason, Collectors.counting()));

        //Собираем замены
        Map<String, String> replacements = new HashMap<>();
        replacements.put("{{totalTests}}", String.valueOf(report.totalTests()));
        replacements.put("{{successfulTests}}", String.valueOf(report.successfulTest()));
        replacements.put("{{failedTests}}", String.valueOf(report.failedTests()));
        replacements.put("{{successRate}}", String.format("%.2f%%", successRate));
        replacements.put("{{timeoutSeconds}}", String.valueOf(report.timeoutSeconds()));

        replacements.put("{{successData}}", report.successfulTest() + "," + report.failedTests());

        replacements.put("{{reasonLabels}}", reasonCounts.keySet().stream()
                .map(s -> "'" + s.replace("'", "\\'") + "'")
                .collect(Collectors.joining(",")));

        replacements.put("{{reasonValues}}", reasonCounts.values().stream()
                .map(String::valueOf)
                .collect(Collectors.joining(",")));

        replacements.put("{{reasonStatsList}}", reasonCounts.entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue().reversed())
                .map(e -> "<li>" + e.getKey() + ": " + e.getValue() + "</li>")
                .collect(Collectors.joining()));

        replacements.put("{{testerTableRows}}", buildTesterTableRows(report));

        //Заменяем всё в цикле
        String html = template;
        for (Map.Entry<String, String> entry : replacements.entrySet()) {
            html = html.replace(entry.getKey(), entry.getValue());
        }

        //Сохраняем
        Path path = Paths.get("ux_test_report.html");
        Files.writeString(path, html);
        getContext().getLog().info("HTML report generated: {}", path.toAbsolutePath());

        return Behaviors.stopped();
    }

    private String buildTesterTableRows(FinalReport report) {
        StringBuilder sb = new StringBuilder();
        report.testResults().entrySet().stream()
                .sorted(Map.Entry.comparingByKey())
                .forEach(e -> sb.append("<tr>")
                        .append("<td>").append("Tester-").append(e.getKey()).append("</td>")
                        .append("<td>").append(e.getValue().success() ? "Success" : "Failed").append("</td>")
                        .append("<td>").append(e.getValue().stateName()).append("</td>")
                        .append("<td>").append(e.getValue().reason()).append("</td>")
                        .append("</tr>"));
        return sb.toString();
    }
}