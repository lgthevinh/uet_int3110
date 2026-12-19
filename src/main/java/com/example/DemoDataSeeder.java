package com.example;

import com.example.domain.internship.InternshipPosition;
import com.example.domain.internship.InternshipRound;
import com.example.domain.user.Account;
import com.example.domain.user.Account.Role;
import com.example.domain.user.Account.Status;
import com.example.persistence.InternshipManagementDB;
import com.example.persistence.UserDB;
import jakarta.persistence.EntityManager;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

/// Seeds demo accounts, one open round, one closed round and their positions at startup.
@Component
public class DemoDataSeeder implements CommandLineRunner {

    private static final String DEMO_PASSWORD = "password123";

    private final UserDB userDB;
    private final InternshipManagementDB internshipManagementDB;
    private final EntityManager entityManager;
    private final PasswordEncoder passwordEncoder;

    public DemoDataSeeder(UserDB userDB, InternshipManagementDB internshipManagementDB,
                          EntityManager entityManager, PasswordEncoder passwordEncoder) {
        this.userDB = userDB;
        this.internshipManagementDB = internshipManagementDB;
        this.entityManager = entityManager;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(String... args) {
        String hash = passwordEncoder.encode(DEMO_PASSWORD);
        userDB.saveAll(List.of(
                new Account("student1@vnu.edu.vn", hash, "Nguyen Van A", Role.STUDENT, Status.ACTIVE),
                new Account("student2@vnu.edu.vn", hash, "Tran Thi B", Role.STUDENT, Status.ACTIVE),
                new Account("restricted@vnu.edu.vn", hash, "Le Van C", Role.STUDENT, Status.RESTRICTED),
                new Account("supervisor1@vnu.edu.vn", hash, "Pham Van D", Role.SUPERVISOR, Status.ACTIVE),
                new Account("coordinator1@vnu.edu.vn", hash, "Hoang Thi E", Role.COORDINATOR, Status.ACTIVE)));

        LocalDate today = LocalDate.now();
        var openRound = internshipManagementDB.save(new InternshipRound(
                "Internship round 2 - 2026/2027",
                "Register by the deadline; the internship lasts 8 weeks and ends with a final report.",
                "Third-year Information Technology students",
                today.minusDays(7), today.plusDays(30), 3));
        var closedRound = internshipManagementDB.save(new InternshipRound(
                "Internship round 1 - 2026/2027",
                "Previous round, registration closed.",
                "Third-year Information Technology students",
                today.minusDays(60), today.minusDays(30), 3));

        // Positions have no repository of their own; they are managed through InternshipManagementDB queries.
        List.of(
                new InternshipPosition(openRound, "Alpha Software JSC", "Backend Developer Intern",
                        "Java and Spring Boot services", 5),
                new InternshipPosition(openRound, "Alpha Software JSC", "QA Intern",
                        "Manual and automated testing", 3),
                new InternshipPosition(openRound, "Beta Data Co., Ltd", "Data Engineer Intern",
                        "ETL pipelines with Python", 2),
                new InternshipPosition(openRound, "Gamma Tech", "Frontend Developer Intern",
                        "React web applications", 4),
                new InternshipPosition(closedRound, "Alpha Software JSC", "Backend Developer Intern",
                        "Java and Spring Boot services", 5)
        ).forEach(entityManager::persist);
    }
}
