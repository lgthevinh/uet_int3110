package com.example.internship.dto;

import com.example.internship.entity.InternshipNotification;

import java.time.Instant;

/// Notification shown to its recipient.
public record NotificationView(
    Long notificationId,
    String title,
    String content,
    Instant publishedAt,
    boolean read,
    Long applicationId
) {

    public static NotificationView from(InternshipNotification notification) {
        var application = notification.getApplication();
        return new NotificationView(
            notification.getId(),
            notification.getTitle(),
            notification.getContent(),
            notification.getPublishedAt(),
            notification.getRecipient().isRead(),
            application == null ? null : application.getId()
        );
    }
}
