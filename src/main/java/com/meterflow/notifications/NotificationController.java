package com.meterflow.notifications;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    private final NotificationLogRepository notificationLogRepository;

    public NotificationController(NotificationLogRepository notificationLogRepository) {
        this.notificationLogRepository = notificationLogRepository;
    }

    @GetMapping
    public List<NotificationLog> listAll() {
        return notificationLogRepository.findAll();
    }

    @PostMapping
    public ResponseEntity<NotificationLog> send(@RequestBody NotificationLog log) {
        return ResponseEntity.status(HttpStatus.CREATED).body(notificationLogRepository.save(log));
    }
}