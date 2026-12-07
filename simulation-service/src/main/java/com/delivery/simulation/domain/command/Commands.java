package com.delivery.simulation.domain.command;

import com.delivery.simulation.domain.engine.SimulationRun;

/** Concrete commands and a small factory that maps API input to a command object. */
public final class Commands {

    private Commands() {}

    public enum Type { START, PAUSE, RESUME, STEP, STOP }

    public static SimulationCommand of(Type type, Integer minutes) {
        return switch (type) {
            case START -> new StartCommand();
            case PAUSE -> new PauseCommand();
            case RESUME -> new ResumeCommand();
            case STEP -> new StepCommand(minutes == null ? 1 : minutes);
            case STOP -> new StopCommand();
        };
    }

    public static final class StartCommand implements SimulationCommand {
        @Override public void execute(SimulationRun run) { run.start(); }
        @Override public String describe() { return "START"; }
    }

    public static final class PauseCommand implements SimulationCommand {
        @Override public void execute(SimulationRun run) { run.pause(); }
        @Override public String describe() { return "PAUSE"; }
    }

    public static final class ResumeCommand implements SimulationCommand {
        @Override public void execute(SimulationRun run) { run.resume(); }
        @Override public String describe() { return "RESUME"; }
    }

    public static final class StepCommand implements SimulationCommand {
        private final int minutes;

        public StepCommand(int minutes) {
            if (minutes < 1 || minutes > 1000) {
                throw new IllegalArgumentException("Step must be between 1 and 1000 minutes");
            }
            this.minutes = minutes;
        }

        @Override public void execute(SimulationRun run) { run.step(minutes); }
        @Override public String describe() { return "STEP " + minutes; }
    }

    public static final class StopCommand implements SimulationCommand {
        @Override public void execute(SimulationRun run) { run.stop(); }
        @Override public String describe() { return "STOP"; }
    }
}
