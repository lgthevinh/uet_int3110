package com.example.internship.entity;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/// Recipient and read state of a notification.
@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class NotificationRecipient {

    @Id
    private Long notificationId;

    @MapsId
    @OneToOne(fetch = FetchType.LAZY)
    private InternshipNotification notification;

    @ManyToOne(fetch = FetchType.LAZY)
    private Account account;

    @Column(name = "is_read")
    private boolean read;
}
