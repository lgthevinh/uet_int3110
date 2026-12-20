package com.example;

import com.example.domain.internship.HostOrganization;
import com.example.domain.internship.InternshipPlan;
import com.example.domain.internship.InternshipPosition;
import com.example.domain.internship.InternshipRound;
import com.example.domain.internship.OrgType;
import com.example.domain.internship.RoundStatus;
import com.example.domain.user.Account;
import com.example.domain.user.AccountRole;
import com.example.domain.user.AccountStatus;
import com.example.domain.user.Student;
import com.example.persistence.InternshipManagementDB;
import com.example.persistence.UserDB;
import jakarta.persistence.EntityManager;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;

/// Seeds demo accounts, one open round, one closed round, their plans, host organizations and positions at startup.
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
        student(hash, "24020001", "Nguyen Van A", "K69", AccountStatus.ACTIVE);
        student(hash, "24020002", "Tran Thi B", "K69", AccountStatus.ACTIVE);
        student(hash, "22020003", "Le Van C", "K67", AccountStatus.ACTIVE);
        student(hash, "24020004", "Do Thi F", "K69", AccountStatus.LOCKED);
        userDB.save(new Account("supervisor1", hash, "supervisor1@vnu.edu.vn", AccountRole.ACADEMIC_SUPERVISOR,
                AccountStatus.ACTIVE));
        userDB.save(new Account("coordinator1", hash, "coordinator1@vnu.edu.vn", AccountRole.INTERNSHIP_COORDINATOR,
                AccountStatus.ACTIVE));

        Instant now = Instant.now();
        LocalDate today = LocalDate.now();
        var openRound = internshipManagementDB.save(new InternshipRound("TTCN-HK2-2026",
                "Internship round 2 - 2026/2027", "INT3508", "2026-2027", "Semester 2",
                today.plusDays(45), today.plusDays(101), 3, "K68,K69", true, RoundStatus.REGISTRATION_OPEN));
        var closedRound = internshipManagementDB.save(new InternshipRound("TTCN-HK1-2026",
                "Internship round 1 - 2026/2027", "INT3508", "2026-2027", "Semester 1",
                today.minusDays(20), today.plusDays(36), 3, "K68,K69", true, RoundStatus.IN_PROGRESS));
        plan(openRound, "KH-HK2-2026", now.minus(days(7)), now.plus(days(30)));
        plan(closedRound, "KH-HK1-2026", now.minus(days(60)), now.minus(days(30)));

        var alpha = organization("ORG-ALPHA", "Alpha Software JSC");
        var beta = organization("ORG-BETA", "Beta Data Co., Ltd");
        var gamma = organization("ORG-GAMMA", "Gamma Tech");
        position(openRound, alpha, "POS-001", "Backend Developer Intern", "Java and Spring Boot services", 5, true);
        position(openRound, alpha, "POS-002", "QA Intern", "Manual and automated testing", 3, true);
        position(openRound, beta, "POS-003", "Data Engineer Intern", "ETL pipelines with Python", 2, true);
        position(openRound, gamma, "POS-004", "Frontend Developer Intern", "React web applications", null, true);
        position(openRound, gamma, "POS-005", "Mobile Developer Intern", "Not yet published", 2, false);
        position(closedRound, alpha, "POS-006", "Backend Developer Intern", "Java and Spring Boot services", 5, true);
    }

    private void student(String hash, String code, String fullName, String cohort, AccountStatus status) {
        var account = userDB.save(new Account(code, hash, code + "@vnu.edu.vn", AccountRole.STUDENT, status));
        entityManager.persist(new Student(account, code, fullName, cohort, "Information Technology", null));
    }

    private void plan(InternshipRound round, String code, Instant openAt, Instant deadline) {
        var plan = new InternshipPlan(round, code, "Plan of " + round.getRoundName(),
                "Register by the deadline; the internship lasts 8 weeks and ends with a final report.", 8,
                openAt, deadline, deadline.plus(days(7)), deadline.plus(days(90)), deadline.plus(days(104)));
        plan.publish(openAt);
        entityManager.persist(plan);
    }

    private HostOrganization organization(String code, String name) {
        var organization = new HostOrganization(code, name, OrgType.COMPANY, "Ha Noi", "hr@" + code.toLowerCase()
                + ".example", true);
        entityManager.persist(organization);
        return organization;
    }

    private void position(InternshipRound round, HostOrganization organization, String code, String title,
                          String jobDescription, Integer capacity, boolean published) {
        var position = new InternshipPosition(round, organization, code, title, null, "Ha Noi", jobDescription,
                null, null, capacity);
        if (published) {
            position.publish();
        }
        entityManager.persist(position);
    }

    private static Duration days(long days) {
        return Duration.ofDays(days);
    }
}
