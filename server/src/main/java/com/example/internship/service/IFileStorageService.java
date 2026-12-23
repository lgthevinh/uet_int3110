package com.example.internship.service;

import com.example.internship.dto.FileData;
import com.example.internship.dto.FileMetadata;

import java.io.IOException;

/// Stores, reads and deletes physical files by storage key.
public interface IFileStorageService {

    /// Stores the file under a new unique key; never overwrites an existing file.
    FileMetadata store(FileData file) throws IOException;

    FileData read(String storageKey) throws IOException;

    /// Deletes a file; used only for new files not yet referenced by any record.
    void delete(String storageKey) throws IOException;
}
