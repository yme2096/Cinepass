package com.cinepass;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@SpringBootApplication
@RestController
public class CinePass {
    private volatile boolean ready;

    public static void main(String[] args) {
        SpringApplication.run(CinePass.class, args);
    }

    @EventListener(ApplicationReadyEvent.class)
    public void markReady() {
        ready = true;
    }

    @GetMapping("/health")
    public ResponseEntity<String> health() {
        return ready ? ResponseEntity.ok("UP") : ResponseEntity.status(503).body("STARTING");
    }
}
