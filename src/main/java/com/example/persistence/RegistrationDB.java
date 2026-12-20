package com.example.persistence;

import com.example.domain.registration.InternshipApplication;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;

/// Repository of internship applications with their preferences and attachments.
public interface RegistrationDB extends DB<InternshipApplication, Long> {

    @Query("select a from InternshipApplication a where a.student.id = :studentId and a.round.id = :roundId")
    Optional<InternshipApplication> findByStudentAndRound(Long studentId, Long roundId);
}
