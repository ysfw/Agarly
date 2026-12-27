package com.agarly.backend.listeners;

import com.agarly.backend.models.SSE;
import com.agarly.backend.services.EventService;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class ShutdownListener {

    private final EventService eventService;

    @PostConstruct
    public void init() {
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            log.info("JVM shutdown hook triggered; notifying connected clients");
            sendShutdownEvent();
        }));
    }

    @PreDestroy
    public void onShutdown() {
        log.info("Application shutting down; notifying connected clients");
        sendShutdownEvent();
    }

    private void sendShutdownEvent() {
        try {
            eventService.publishEvent(new SSE("ShutDown", List.of("*")));
            Thread.sleep(500);
        } catch (Exception e) {
            log.warn("Error sending shutdown event: {}", e.getMessage());
        }
    }
}
