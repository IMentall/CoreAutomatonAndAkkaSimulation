package org.example;


import automaton.builder.AlgorithmBuilder;
import automaton.state.State;
import org.example.actortest.TestSystem;

public class Main {
    public static void main(String[] args) {
        State q0 = new State("q0", false);
        State q1 = new State("q1", false);
        State q2 = new State("q2", false);
        State qf1 = new State("qf1", true);
        State qf2 = new State("qf2", true);

        q0.addAlgorithm("start", new AlgorithmBuilder("start")
                .addExistingState(q1, false, 1.0)
                .probabilisticTransition()
                .build());

        q1.addAlgorithm("search", new AlgorithmBuilder("search")
                .addExistingState(q2, false, 0.3)
                .addExistingState(qf2, true, 0.7)
                .probabilisticTransition()
                .build());

        q2.addAlgorithm("click", new AlgorithmBuilder("click")
                .addExistingState(qf1, true, 0.95)
                .addExistingState(qf2, true, 0.05)
                .probabilisticTransition()
                .build());

        TestSystem system = new TestSystem(200, q0);

        system.startTest(1);
    }
}