package com.example.service.filestorage;

/// Stores, reads and deletes physical files by storage key.
public interface IFileStorageService {

    /// Stores the file under a new unique key; never overwrites an existing file.
    FileMetadata store(FileData file);

    FileData read(String storageKey);

    /// Deletes a file; used only for new files not yet referenced by any record.
    void delete(String storageKey);
}
