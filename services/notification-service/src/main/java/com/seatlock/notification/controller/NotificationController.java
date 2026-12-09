package com.seatlock.notification.controller;

import com.seatlock.notification.dto.NotificationResponse;
import com.seatlock.notification.service.NotificationService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/notifications")
public class NotificationController {

    private final NotificationService notificationService;

    public NotificationController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @GetMapping
    public List<NotificationResponse> mine(@RequestHeader("X-User-Id") String userId) {
        return notificationService.latestFor(userId).stream()
                .map(NotificationResponse::from)
                .toList();
    }
}