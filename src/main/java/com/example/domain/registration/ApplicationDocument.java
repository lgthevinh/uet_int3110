package com.example.domain.registration;

import jakarta.persistence.Embeddable;

/// Metadata of a stored file attached to an application.
@Embeddable
public record ApplicationDocument(String storageKey, String originalName, String contentType, long size) {
}
