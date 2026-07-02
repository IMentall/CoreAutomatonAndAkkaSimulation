package org.example.actortest;

import akka.actor.typed.ActorRef;
import akka.actor.typed.Behavior;
import akka.actor.typed.javadsl.AbstractBehavior;
import akka.actor.typed.javadsl.ActorContext;
import akka.actor.typed.javadsl.Behaviors;
import akka.actor.typed.javadsl.Receive;
import org.example.fact.Fact;
import org.example.fact.FinalReport;
import org.example.fact.TestResult;

import java.util.HashMap;
import java.util.Map;

class MonitoringActor extends AbstractBehavior<Fact> {

    static Behavior<Fact> create(int expectedTests, ActorRef<Fact> logger) {
        return Behaviors.setup(ctx -> new MonitoringActor(ctx, expectedTests, logger));
    }

    private final int expectedTests;
    private final ActorRef<Fact> logger;

    private int totalTests = 0;
    private int successfulTests = 0;
    private int failedTests = 0;

    private final Map<Integer, TestResult> testResults = new HashMap<>();

    private MonitoringActor(ActorContext<Fact> context, int expectedTests, ActorRef<Fact> logger) {
        super(context);
        this.expectedTests = expectedTests;
        this.logger = logger;
    }

    @Override
    public Receive<Fact> createReceive() {
        return newReceiveBuilder()
                .onMessage(TestResult.class, this::onTestResult)
                .build();
    }

    private Behavior<Fact> onTestResult(TestResult result) {
        totalTests++;

        if (result.success()) successfulTests++;
        else failedTests++;

        testResults.put(result.testerId(), result);

        long timeout = result.timeoutSeconds();

        if (totalTests == expectedTests) {
            logger.tell(new FinalReport(timeout, totalTests, successfulTests, failedTests, testResults));
            return Behaviors.stopped();
        }

        return this;
    }
}
