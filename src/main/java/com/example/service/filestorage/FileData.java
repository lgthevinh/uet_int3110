package com.example.service.filestorage;

/// File content with its original name and content type.
public record FileData(String originalName, String contentType, byte[] content) {
}
