package com.agarly.backend.services;

import com.agarly.backend.models.SSE;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Sinks;

@Slf4j
@Service
public class EventService {
    private final Sinks.Many<SSE> eventSink = Sinks.many().multicast().onBackpressureBuffer();

    public Flux<SSE> getEventStream() {
        return eventSink.asFlux();
    }

    public void publishEvent(SSE event) {
        Sinks.EmitResult result = eventSink.tryEmitNext(event);
        if (result.isFailure()) {
            log.warn("Failed to publish SSE event {}: {}", event.getType(), result);
        } else {
            log.debug("Published SSE event {}", event.getType());
        }
    }
}
