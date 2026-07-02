package org.example.actortest;

import akka.actor.typed.ActorRef;
import akka.actor.typed.Behavior;
import akka.actor.typed.javadsl.*;
import automaton.core.CoreProbabilisticAutomaton;
import automaton.state.State;
import org.example.fact.*;

import java.time.Duration;

class TesterActor extends AbstractBehavior<Fact> {

    static Behavior<Fact> create(CoreProbabilisticAutomaton automaton, ActorRef<Fact> monitoringActor) {
        return Behaviors.withTimers(
                timers -> Behaviors.setup(
                        ctx -> new TesterActor(ctx, timers, automaton, monitoringActor)));
    }

    private final TimerScheduler<Fact> timers;
    private final CoreProbabilisticAutomaton automaton;
    private final ActorRef<Fact> monitoringActor;

    private int testerId;
    private long timeout;
    private boolean searchCompleted = false;
    private boolean clickCompleted = false;

    private TesterActor(ActorContext<Fact> context, TimerScheduler<Fact> timers, CoreProbabilisticAutomaton automaton, ActorRef<Fact> monitoringActor) {
        super(context);
        this.timers = timers;
        this.automaton = automaton;
        this.monitoringActor = monitoringActor;
    }

    @Override
    public Receive<Fact> createReceive() {
        return newReceiveBuilder()
                .onMessage(StartTest.class, this::onStartTest)
                .onMessage(SearchAttempt.class, this::onSearchAttempt)
//                .onMessage(ClickAttempt.class, this::onClickAttempt)
                .onMessage(SearchTimeout.class, this::onSearchTimeout)
                .build();
    }

    private Behavior<Fact> onStartTest(StartTest message) {

        testerId = message.testerId();
        timeout = message.timeoutSeconds();

        automaton.reset();
        automaton.step("start", null);

        //Если таймаут не задан выполняется базовый алгоритм без таймера
        if (timeout <= 0) {

            automaton.step("search", null);

            String currentStateName = automaton.getCurrentStateName();

            if (currentStateName.equals("qf2")) {
                monitoringActor.tell(new TestResult(timeout, testerId, false, currentStateName, "Could not find button"));
                return Behaviors.stopped();
            }

            automaton.step("click", null);

            finish();
            return Behaviors.stopped();
        }

        //Каждые 100мс - попытка найти кнопку
        timers.startTimerAtFixedRate(SearchAttempt.class, new SearchAttempt(), Duration.ofMillis(100));

        //Общий таймер с заданным таймаутом
        timers.startSingleTimer(SearchTimeout.class, new SearchTimeout(), Duration.ofSeconds(message.timeoutSeconds()));

        return Behaviors.same();
    }

    //Попытка найти кнопку
    private Behavior<Fact> onSearchAttempt(SearchAttempt message) {

        if (searchCompleted) return Behaviors.same();

        State previousState = automaton.getCurrentState();

        automaton.step("search", null);
        String currentStateName = automaton.getCurrentStateName();

        if (currentStateName.equals("qf2")) {
            automaton.resetTo(previousState);
            return Behaviors.same();
        }

        searchCompleted = true;
        timers.cancelAll();

        //Если нужно добавить таймер для кликов

        /*timers.cancel(SearchAttempt.class);
        timers.startTimerAtFixedRate(ClickAttempt.class, new ClickAttempt(), Duration.ofMillis(100));
        return Behaviors.same();*/

        automaton.step("click", null);
        clickCompleted = true;

        finish();

        return Behaviors.stopped();
    }

    /* Можно сделать отдельный таймер для кликов,
       чтобы делать повторные попытки нажатий на кнопку */


//    private Behavior<Fact> onClickAttempt(ClickAttempt message) {
//        if (clickCompleted) return Behaviors.same();
//
//        State previousState = automaton.getCurrentState();
//
//        automaton.step("click", null);
//        String currentStateName = automaton.getCurrentStateName();
//
//        if (currentStateName.equals("qf2")) {
//            automaton.resetTo(previousState);
//            return Behaviors.same();
//        }
//
//        clickCompleted = true;
//
//        timers.cancelAll();
//        finish();
//
//        return Behaviors.stopped();
//    }

    /*Если заданное время вышло и нажатия не было,
    отправляем результат в актор мониторинга
     */

    private Behavior<Fact> onSearchTimeout(SearchTimeout message) {
        if (!clickCompleted) {
            timers.cancelAll();
            String currentStateName = automaton.getCurrentStateName();

            monitoringActor.tell(new TestResult(
                    timeout,
                    testerId,
                    false,
                    currentStateName,
                    !searchCompleted ? "Could not find button in time" : "Found but did not click in time"));

        }
        return Behaviors.stopped();
    }

    private void finish() {

        String finalStateName = automaton.getCurrentStateName();
        boolean success = finalStateName.equals("qf1");

        monitoringActor.tell(new TestResult(
                timeout,
                testerId,
                success,
                finalStateName,
                success ? "Test passed" : "Click missed"
        ));
    }
}
