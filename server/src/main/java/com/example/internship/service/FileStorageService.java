package com.example.internship.service;

import com.example.internship.dto.FileData;
import com.example.internship.dto.FileMetadata;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.UUID;

/// File storage in a private folder on the application server, using Java NIO.
@Service
public class FileStorageService implements IFileStorageService {

    private final Path storageRoot;

    public FileStorageService(@Value("${app.file-storage.root}") Path storageRoot) throws IOException {
        this.storageRoot = Files.createDirectories(storageRoot);
    }

    @Override
    public FileMetadata store(FileData file) throws IOException {
        if (file.content() == null || file.content().length == 0) {
            throw new IllegalArgumentException("Tệp '" + file.originalName() + "' không có nội dung");
        }
        String storageKey = UUID.randomUUID().toString();
        Path path = resolvePath(storageKey);
        try {
            Files.write(path, file.content(), StandardOpenOption.CREATE_NEW);
        } catch (IOException e) {
            // A failed write may leave a partial file under a key nobody will reference.
            try {
                Files.deleteIfExists(path);
            } catch (IOException cleanup) {
                e.addSuppressed(cleanup);
            }
            throw e;
        }
        return new FileMetadata(storageKey, file.originalName(), file.contentType(), file.content().length);
    }

    @Override
    public FileData read(String storageKey) throws IOException {
        // Name and content type live in the business record's metadata, not in the store.
        return new FileData(null, null, Files.readAllBytes(resolvePath(storageKey)));
    }

    @Override
    public void delete(String storageKey) throws IOException {
        Files.deleteIfExists(resolvePath(storageKey));
    }

    // Keys are UUIDs issued by store(); parsing rejects anything else, so a key cannot escape the root folder.
    private Path resolvePath(String storageKey) {
        return storageRoot.resolve(UUID.fromString(storageKey).toString());
    }
}
