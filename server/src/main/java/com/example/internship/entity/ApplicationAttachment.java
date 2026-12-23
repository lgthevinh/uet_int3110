package com.example.internship.entity;

import com.example.internship.dto.FileMetadata;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;

/// Metadata of a file attached to an application.
@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ApplicationAttachment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    private InternshipApplication application;

    private String storageKey;
    private String originalFilename;
    private String mimeType;
    private long fileSize;
    private Instant uploadedAt;

    public ApplicationAttachment(FileMetadata metadata, Instant uploadedAt) {
        this.storageKey = metadata.storageKey();
        this.originalFilename = metadata.originalName();
        this.mimeType = metadata.contentType();
        this.fileSize = metadata.size();
        this.uploadedAt = uploadedAt;
    }

    void setApplication(InternshipApplication application) {
        this.application = application;
    }
}
