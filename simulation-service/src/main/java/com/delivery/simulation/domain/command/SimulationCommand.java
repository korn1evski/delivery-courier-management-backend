package com.delivery.simulation.domain.command;

import com.delivery.simulation.domain.engine.SimulationRun;

/**
 * COMMAND pattern.
 *
 * <p>Problem: the UI sends start, pause, resume, step and stop requests. Handling each with its own
 * controller method and if/else on the run state spreads control logic around, and there is no
 * record of what the user did.
 *
 * <p>Solution: each request becomes an object with {@link #execute}. The facade executes any
 * command the same way and records it in the run's command history. New controls (e.g. "speed up")
 * only need a new command class.
 */
public interface SimulationCommand {

    void execute(SimulationRun run);

    String describe();
}
