package com.example.service.filestorage;

/// Description of a stored file, including the key used to read or delete it.
public record FileMetadata(String storageKey, String originalName, String contentType, long size) {
}
