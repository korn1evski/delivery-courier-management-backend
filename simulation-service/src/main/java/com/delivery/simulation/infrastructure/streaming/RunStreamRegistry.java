package com.delivery.simulation.infrastructure.streaming;

import com.delivery.simulation.api.dto.SimulationDtos.RunSnapshot;
import com.delivery.simulation.application.SimulationFacade;
import com.delivery.simulation.domain.engine.RunState;
import com.delivery.simulation.domain.engine.SimulationRun;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Pushes run snapshots to browsers with Server-Sent Events, so the dashboard updates every
 * virtual minute without polling.
 */
@Component
public class RunStreamRegistry {

    private static final long TIMEOUT_MS = 30 * 60 * 1000L;

    private final SimulationFacade facade;
    private final Map<String, List<SseEmitter>> emitters = new ConcurrentHashMap<>();

    public RunStreamRegistry(SimulationFacade facade) {
        this.facade = facade;
    }

    public SseEmitter subscribe(String runId) {
        SimulationRun run = facade.get(runId);
        SseEmitter emitter = new SseEmitter(TIMEOUT_MS);
        emitters.computeIfAbsent(runId, id -> new CopyOnWriteArrayList<>()).add(emitter);
        emitter.onCompletion(() -> remove(runId, emitter));
        emitter.onTimeout(() -> remove(runId, emitter));
        emitter.onError(e -> remove(runId, emitter));
        send(run, emitter);
        return emitter;
    }

    /** Sends the current snapshot of every run that has listeners. */
    public void broadcastAll() {
        emitters.keySet().forEach(this::broadcast);
    }

    public void broadcast(String runId) {
        List<SseEmitter> listeners = emitters.get(runId);
        if (listeners == null || listeners.isEmpty()) {
            return;
        }
        SimulationRun run = facade.get(runId);
        for (SseEmitter emitter : listeners) {
            send(run, emitter);
        }
    }

    private void send(SimulationRun run, SseEmitter emitter) {
        RunSnapshot snapshot;
        synchronized (run) {
            snapshot = RunSnapshot.of(run);
        }
        try {
            emitter.send(SseEmitter.event().name("snapshot").data(snapshot));
        } catch (IOException | IllegalStateException e) {
            remove(run.getId(), emitter);
        }
    }

    /** Called after a finished run's last snapshot: closes its streams. */
    public void completeFinished() {
        emitters.forEach((runId, listeners) -> {
            if (facade.get(runId).getState() == RunState.FINISHED) {
                listeners.forEach(SseEmitter::complete);
                emitters.remove(runId);
            }
        });
    }

    private void remove(String runId, SseEmitter emitter) {
        List<SseEmitter> listeners = emitters.get(runId);
        if (listeners != null) {
            listeners.remove(emitter);
        }
    }
}
