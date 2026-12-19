package com.example.persistence;

import com.example.domain.registration.InternshipApplication;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;

/// Repository of internship applications and their preferences.
public interface RegistrationDB extends JpaRepository<InternshipApplication, Long> {

    @Query("select a from InternshipApplication a where a.student.id = :studentId and a.round.id = :roundId")
    Optional<InternshipApplication> findByStudentAndRound(Long studentId, Long roundId);
}
