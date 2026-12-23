package com.example.internship.entity;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;

/// Internal notification for one recipient.
@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class InternshipNotification {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    private InternshipRound round;

    @ManyToOne(fetch = FetchType.LAZY)
    private InternshipApplication application;

    private String title;

    @Column(columnDefinition = "text")
    private String content;

    private Instant publishedAt;

    @OneToOne(mappedBy = "notification")
    private NotificationRecipient recipient;
}
