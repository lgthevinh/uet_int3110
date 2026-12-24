package com.example.internship.service;

import com.example.internship.dto.FileData;
import com.example.internship.dto.FileMetadata;
import com.example.internship.repository.RegistrationDB;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

/// Runs a write operation in one transaction together with the files it stores.
@Slf4j
@Component
public class FileTransaction {

    private final TransactionTemplate transaction;
    private final IFileStorageService fileStorageService;
    private final RegistrationDB registrationDB;

    public FileTransaction(
        PlatformTransactionManager transactionManager,
        IFileStorageService fileStorageService,
        RegistrationDB registrationDB
    ) {
        this.transaction = new TransactionTemplate(transactionManager);
        this.fileStorageService = fileStorageService;
        this.registrationDB = registrationDB;
    }

    /// Runs the check, stores the files, then runs the work; the files are removed again if it does not commit.
    public <T> T execute(Runnable check, List<FileData> files, Function<List<FileMetadata>, T> work) {
        transaction.executeWithoutResult(status -> check.run());
        List<FileMetadata> stored = new ArrayList<>();
        try {
            for (FileData file : files) {
                stored.add(fileStorageService.store(file));
            }
            return transaction.execute(status -> work.apply(stored));
        } catch (IOException e) {
            stored.forEach(this::deleteIfUnreferenced);
            throw new UncheckedIOException(e);
        } catch (RuntimeException e) {
            stored.forEach(this::deleteIfUnreferenced);
            throw e;
        }
    }

    // A file is kept when the lookup fails, because the commit may have gone through.
    private void deleteIfUnreferenced(FileMetadata file) {
        String key = file.storageKey();
        try {
            if (registrationDB.findAttachmentByStorageKey(key).isEmpty()) {
                fileStorageService.delete(key);
            }
        } catch (IOException | RuntimeException e) {
            log.warn("File {} was kept and needs to be checked", key, e);
        }
    }
}
