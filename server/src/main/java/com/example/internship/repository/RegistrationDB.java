package com.example.internship.repository;

import com.example.internship.entity.ApplicationAttachment;
import com.example.internship.entity.InternshipApplication;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;

/// Applications with their preferences and attachments.
public interface RegistrationDB extends WritableDB<InternshipApplication, Long> {

    @Query("select a from InternshipApplication a where a.student.id = :studentId and a.round.id = :roundId")
    Optional<InternshipApplication> findByStudentAndRound(Long studentId, Long roundId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from InternshipApplication a where a.id = :applicationId")
    Optional<InternshipApplication> lockApplication(Long applicationId);

    @Query("select a from ApplicationAttachment a where a.storageKey = :key")
    Optional<ApplicationAttachment> findAttachmentByStorageKey(String key);
}
