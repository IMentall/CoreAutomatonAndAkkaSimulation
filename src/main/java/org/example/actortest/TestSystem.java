package org.example.actortest;

import akka.actor.typed.ActorRef;
import akka.actor.typed.ActorSystem;
import akka.actor.typed.Behavior;
import akka.actor.typed.Terminated;
import akka.actor.typed.javadsl.ActorContext;
import akka.actor.typed.javadsl.Behaviors;
import automaton.core.CoreProbabilisticAutomaton;
import automaton.state.State;
import org.example.fact.Fact;
import org.example.fact.StartTest;

public class TestSystem {

    private final int n;
    private final State initialState;


    public TestSystem(int n, State initialState) {
        this.n = n;
        this.initialState = initialState;
    }

    public void startTest() {
        startTest(0);
    }

    public void startTest(long timeOutSeconds) {
        ActorSystem.create(createTestBehavior(n, initialState, timeOutSeconds), "system");
    }

    private Behavior<Void> createTestBehavior(int n, State initialState, long timeOutSeconds) {
        return Behaviors.setup(ctx -> {

            //Актор статистики
            ActorRef<Fact> statMaker = ctx.spawn(StatisticActor.create(), "stat");

            //Актор-логгер
            ActorRef<Fact> logger = ctx.spawn(LoggerActor.create(statMaker), "logger");

            //Актор-мониторинг
            ActorRef<Fact> monitoring = ctx.spawn(MonitoringActor.create(n, logger), "monitoring");

            //N акторов-тестировщиков
            for (int i = 1; i <= n; i++) {
                ActorRef<Fact> tester = ctx.spawn(TesterActor.create(new CoreProbabilisticAutomaton(initialState), monitoring), "tester" + i);
                tester.tell(new StartTest(i, timeOutSeconds));
            }

            ctx.watch(statMaker);
            return waitTermination(ctx);
        });
    }

    //Ждем окончание работы Актора статистики, для завершения программы
    private Behavior<Void> waitTermination(ActorContext<Void> ctx) {
        return Behaviors.receive(Void.class)
                .onSignal(Terminated.class, signal -> {
                    ctx.getLog().info("All testers finished. Stopping program");
                    ctx.getSystem().terminate();
                    return Behaviors.stopped();
                })
                .build();
    }
}