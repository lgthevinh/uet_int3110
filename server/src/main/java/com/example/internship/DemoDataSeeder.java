package com.example.internship;

import com.example.internship.entity.Account;
import com.example.internship.entity.Company;
import com.example.internship.entity.HostOrganization;
import com.example.internship.entity.InternshipApplication;
import com.example.internship.entity.InternshipCoordinator;
import com.example.internship.entity.InternshipPlan;
import com.example.internship.entity.InternshipPosition;
import com.example.internship.entity.InternshipRound;
import com.example.internship.entity.Student;
import com.example.internship.entity.enums.AccountRole;
import com.example.internship.entity.enums.AccountStatus;
import com.example.internship.entity.enums.OrgType;
import com.example.internship.entity.enums.RegistrationMode;
import com.example.internship.entity.enums.RoundStatus;
import com.example.internship.repository.InternshipRecordDB;
import com.example.internship.repository.RegistrationDB;
import com.example.internship.repository.UserDB;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;

/// Fills an empty database with demo accounts, an open round, a closed round and an application to supplement.
@Component
@RequiredArgsConstructor
class DemoDataSeeder implements CommandLineRunner {

    private static final String DEMO_PASSWORD = "password123";

    private final UserDB userDB;
    private final RegistrationDB registrationDB;
    private final InternshipRecordDB internshipRecordDB;
    private final EntityManager entityManager;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional
    public void run(String... args) {
        if (!userDB.findAll().isEmpty()) {
            return;
        }
        String hash = passwordEncoder.encode(DEMO_PASSWORD);
        student(hash, "24020001", "Nguyen Van A", "K69", AccountStatus.ACTIVE);
        Student registered = student(hash, "24020002", "Tran Thi B", "K69", AccountStatus.ACTIVE);
        student(hash, "22020003", "Le Van C", "K67", AccountStatus.ACTIVE);
        student(hash, "24020004", "Do Thi F", "K69", AccountStatus.LOCKED);
        account(hash, "supervisor1", AccountRole.ACADEMIC_SUPERVISOR, AccountStatus.ACTIVE);
        var coordinator = persist(
            new InternshipCoordinator(
                account(hash, "coordinator1", AccountRole.INTERNSHIP_COORDINATOR, AccountStatus.ACTIVE),
                "CB001",
                "Vu Thi G",
                "Faculty of Information Technology",
                null
            )
        );

        HostOrganization alpha = persist(
            new Company("ORG-ALPHA", "Alpha Software JSC", "Ha Noi", "hr@alpha.example", true, "0100000001")
        );
        HostOrganization beta = persist(
            new Company("ORG-BETA", "Beta Data Co., Ltd", "Ha Noi", "hr@beta.example", true, "0100000002")
        );
        HostOrganization lab = persist(
            new HostOrganization(
                "ORG-LAB",
                "University Software Lab",
                OrgType.UNIVERSITY_UNIT,
                "Ha Noi",
                "lab@university.example",
                true
            )
        );

        Instant now = Instant.now();
        LocalDate today = LocalDate.now();
        InternshipRound open = round(
            "TTCN-HK2-2026",
            "Internship round 2 - 2026/2027",
            "Semester 2",
            today.plusDays(45),
            RoundStatus.REGISTRATION_OPEN,
            coordinator
        );
        plan(open, now.minus(days(7)), now.plus(days(30)));
        InternshipPosition backend = position(
            open,
            alpha,
            "POS-001",
            "Backend Developer Intern",
            "Java and Spring Boot services",
            5,
            true
        );
        position(open, alpha, "POS-002", "QA Intern", "Manual and automated testing", 3, true);
        position(open, beta, "POS-003", "Data Engineer Intern", "ETL pipelines with Python", 2, true);
        position(open, lab, "POS-004", "Frontend Developer Intern", "React web applications", null, true);
        position(open, lab, "POS-005", "Mobile Developer Intern", "Android applications", 2, false);

        InternshipRound closed = round(
            "TTCN-HK1-2026",
            "Internship round 1 - 2026/2027",
            "Semester 1",
            today.minusDays(20),
            RoundStatus.IN_PROGRESS,
            coordinator
        );
        plan(closed, now.minus(days(60)), now.minus(days(30)));
        position(closed, alpha, "POS-006", "Backend Developer Intern", "Java and Spring Boot services", 5, true);

        applicationToSupplement(registered, open, backend, coordinator, now);
    }

    private void applicationToSupplement(
        Student student,
        InternshipRound round,
        InternshipPosition position,
        InternshipCoordinator coordinator,
        Instant now
    ) {
        var application = new InternshipApplication(student, round, RegistrationMode.PREFERENCE, null, null);
        application.addPreference(position, 1);
        application.submit(now.minus(days(2)));
        String request = "Please attach your transcript.";
        application.requestSupplement(request, coordinator, now);
        registrationDB.save(application);
        internshipRecordDB.ensureRecord(application.getId());

        entityManager
            .createNativeQuery(
                """
                with notification as (
                    insert into internship_notification (round_id, application_id, batch_key, notification_code,
                        title, content, notification_type, target_scope, created_by, published_at)
                    values (:round, :application, 'DEMO', 'NTF-DEMO', 'Supplement required', :content,
                        'SUPPLEMENT_REQUEST', 'INDIVIDUAL', :sender, :now)
                    returning id, batch_key)
                insert into notification_recipient (notification_id, account_id, batch_key)
                select id, :recipient, batch_key from notification"""
            )
            .setParameter("round", round.getId())
            .setParameter("application", application.getId())
            .setParameter("content", request)
            .setParameter("sender", coordinator.getAccount().getId())
            .setParameter("now", now)
            .setParameter("recipient", student.getAccount().getId())
            .executeUpdate();
    }

    private Student student(String hash, String code, String fullName, String cohort, AccountStatus status) {
        return persist(
            new Student(
                account(hash, code, AccountRole.STUDENT, status),
                code,
                fullName,
                cohort,
                "Information Technology",
                null
            )
        );
    }

    private Account account(String hash, String username, AccountRole role, AccountStatus status) {
        return persist(new Account(username, hash, username + "@university.example", role, status));
    }

    private InternshipRound round(
        String code,
        String name,
        String semester,
        LocalDate start,
        RoundStatus status,
        InternshipCoordinator coordinator
    ) {
        var round = new InternshipRound(code, status, coordinator);
        round.configure(name, "INT3508", "2026-2027", semester, start, start.plusDays(56), 3, "K68,K69", true);
        return persist(round);
    }

    private void plan(InternshipRound round, Instant openAt, Instant deadline) {
        var plan = new InternshipPlan(round, "PLN-" + round.getRoundCode());
        plan.configure(
            "Plan of " + round.getRoundName(),
            "Register by the deadline; the internship lasts 8 weeks and ends with a final report.",
            8,
            openAt,
            deadline,
            deadline.plus(days(7)),
            deadline.plus(days(90)),
            deadline.plus(days(104))
        );
        plan.publish(openAt);
        persist(plan);
    }

    private InternshipPosition position(
        InternshipRound round,
        HostOrganization organization,
        String code,
        String title,
        String description,
        Integer capacity,
        boolean published
    ) {
        var position = new InternshipPosition(round, organization, code, capacity);
        position.describe(title, "Software", "Ha Noi", description, null, organization.getContactInfo());
        if (published) {
            position.publish();
        }
        return persist(position);
    }

    private <T> T persist(T entity) {
        entityManager.persist(entity);
        return entity;
    }

    private static Duration days(long days) {
        return Duration.ofDays(days);
    }
}
