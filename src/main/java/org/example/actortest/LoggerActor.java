package org.example.actortest;

import akka.actor.typed.ActorRef;
import akka.actor.typed.Behavior;
import akka.actor.typed.javadsl.AbstractBehavior;
import akka.actor.typed.javadsl.ActorContext;
import akka.actor.typed.javadsl.Behaviors;
import akka.actor.typed.javadsl.Receive;
import org.example.fact.Fact;
import org.example.fact.FinalReport;
import org.example.fact.PrintStats;

import java.util.Map;


class LoggerActor extends AbstractBehavior<Fact> {

    static Behavior<Fact> create(ActorRef<Fact> statMaker) {
        return Behaviors.setup(ctx -> new LoggerActor(ctx, statMaker));
    }

    private final ActorRef<Fact> statMaker;

    private LoggerActor(ActorContext<Fact> context, ActorRef<Fact> statMaker) {
        super(context);
        this.statMaker = statMaker;
    }

    @Override
    public Receive<Fact> createReceive() {
        return newReceiveBuilder()
                .onMessage(FinalReport.class, this::onFinalReport)
                .build();
    }

    private Behavior<Fact> onFinalReport(FinalReport report) {
        getContext().getLog().info("===========UX TEST REPORT===========");
        getContext().getLog().info("Total tests: {}", report.totalTests());
        getContext().getLog().info("Successful tests: {}", report.successfulTest());
        getContext().getLog().info("Failed tests: {}", report.failedTests());
        getContext().getLog().info("Timeout: {} seconds", report.timeoutSeconds());

        double successRate = (double) (100 * report.successfulTest()) / Math.max(1, report.totalTests());
        getContext().getLog().info("Success rate: {}%", successRate);

        getContext().getLog().info("============DETAIL REPORT===========");

        report.testResults().entrySet()
                .stream()
                .sorted(Map.Entry.comparingByKey())
                .forEach(entry -> {
            getContext().getLog().info("Tester-{}:", entry.getKey());
            getContext().getLog().info("\t\tResult: {}", !entry.getValue().success() ? "failed" : "success");
            getContext().getLog().info("\t\tState: {}", entry.getValue().stateName());
            getContext().getLog().info("\t\tReason: {}", entry.getValue().reason());
        });

        getContext().getLog().info("====================================");

        statMaker.tell(new PrintStats(report));

        return Behaviors.stopped();
    }
}