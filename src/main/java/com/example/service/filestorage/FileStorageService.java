package com.example.service.filestorage;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.UUID;

/// File storage in a private folder on the application server, using Java NIO.
@Service
public class FileStorageService implements IFileStorageService {

    private final Path root;

    public FileStorageService(@Value("${app.file-storage.root}") Path root) throws IOException {
        this.root = Files.createDirectories(root);
    }

    @Override
    public FileMetadata store(FileData file) {
        if (file.content() == null || file.content().length == 0) {
            throw new IllegalArgumentException("File '" + file.originalName() + "' is empty");
        }
        String storageKey = UUID.randomUUID().toString();
        try {
            Files.write(resolve(storageKey), file.content(), StandardOpenOption.CREATE_NEW);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return new FileMetadata(storageKey, file.originalName(), file.contentType(), file.content().length);
    }

    @Override
    public FileData read(String storageKey) {
        try {
            // Name and content type live in the business record's metadata, not in the store.
            return new FileData(null, null, Files.readAllBytes(resolve(storageKey)));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    @Override
    public void delete(String storageKey) {
        try {
            Files.deleteIfExists(resolve(storageKey));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    // Keys are UUIDs issued by store(); parsing rejects anything else, so a key cannot escape the root folder.
    private Path resolve(String storageKey) {
        return root.resolve(UUID.fromString(storageKey).toString());
    }
}
