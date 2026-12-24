package com.example.internship.controller.registration;

import com.example.internship.dto.ApplicationDetails;
import com.example.internship.dto.ApplicationPreview;
import com.example.internship.dto.ApplicationResult;
import com.example.internship.dto.ApplicationSelection;
import com.example.internship.dto.FileData;
import com.example.internship.dto.NotificationView;
import com.example.internship.dto.PositionSummary;
import com.example.internship.dto.QuotaKey;
import com.example.internship.dto.RoundDetails;
import com.example.internship.dto.SupplementData;
import com.example.internship.entity.Account;
import com.example.internship.entity.ApplicationAttachment;
import com.example.internship.entity.InternshipApplication;
import com.example.internship.entity.InternshipPlan;
import com.example.internship.entity.InternshipPosition;
import com.example.internship.entity.InternshipRound;
import com.example.internship.entity.Student;
import com.example.internship.entity.enums.DeadlineOperation;
import com.example.internship.entity.enums.RegistrationMode;
import com.example.internship.exception.BusinessRuleException;
import com.example.internship.repository.InternshipManagementDB;
import com.example.internship.repository.InternshipRecordDB;
import com.example.internship.repository.RegistrationDB;
import com.example.internship.repository.UserDB;
import com.example.internship.security.AccessControl;
import com.example.internship.security.AccessControl.Action;
import com.example.internship.service.FileTransaction;
import com.example.internship.validation.BusinessRuleValidator;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;

/// Coordinates internship registration by students.
@Service
@RequiredArgsConstructor
public class InternshipRegistrationController {

    private final AccessControl accessControl;
    private final FileTransaction transaction;
    private final BusinessRuleValidator businessRuleValidator;
    private final UserDB userDB;
    private final InternshipManagementDB internshipManagementDB;
    private final RegistrationDB registrationDB;
    private final InternshipRecordDB internshipRecordDB;

    /// Published rounds, newest first.
    @Transactional(readOnly = true)
    public List<RoundDetails> listRounds(Long accountId) {
        Account account = userDB.findById(accountId).orElseThrow();
        return internshipManagementDB
            .listRounds()
            .stream()
            .filter(round -> accessControl.authorize(account, Action.VIEW_ROUND, round))
            .map(round -> detailsOf(round, accountId))
            .toList();
    }

    @Transactional(readOnly = true)
    public RoundDetails loadRound(Long accountId, Long roundId) {
        InternshipRound round = findRound(roundId);
        accessControl.require(accountId, Action.VIEW_ROUND, round);
        return detailsOf(round, accountId);
    }

    /// Published positions whose title, field or organization contains `criteria`.
    @Transactional(readOnly = true)
    public List<PositionSummary> searchPositions(Long accountId, Long roundId, String criteria) {
        accessControl.require(accountId, Action.VIEW_ROUND, findRound(roundId));
        return internshipManagementDB
            .listPositions(roundId, criteria)
            .stream()
            .filter(InternshipPosition::isPublished)
            .map(position ->
                PositionSummary.from(
                    position,
                    internshipManagementDB
                        .getRemainingCapacity(new QuotaKey(roundId, position.getHostOrg().getId(), position.getId()))
                        .orElse(null)
                )
            )
            .toList();
    }

    /// Checks a selection without saving anything.
    @Transactional(readOnly = true)
    public ApplicationPreview prepareApplication(Long accountId, Long roundId, ApplicationSelection selection) {
        if (!roundId.equals(selection.roundId())) {
            throw new IllegalArgumentException("Lựa chọn thuộc đợt thực tập khác");
        }
        try {
            buildApplication(accountId, selection);
            return new ApplicationPreview(selection, true, List.of());
        } catch (BusinessRuleException e) {
            return new ApplicationPreview(selection, false, List.of(e.getMessage()));
        }
    }

    public ApplicationResult submitApplication(Long accountId, ApplicationSelection application, List<FileData> files) {
        files.forEach(businessRuleValidator::validateAttachment);
        if (application.mode() == RegistrationMode.SELF_FOUND && files.isEmpty()) {
            throw new BusinessRuleException("Cần nộp minh chứng từ đơn vị tự liên hệ");
        }
        Runnable check = () -> buildApplication(accountId, application);
        return transaction.execute(check, files, stored -> {
            Instant now = Instant.now();
            InternshipApplication saved = buildApplication(accountId, application);
            stored.forEach(metadata -> saved.addAttachment(new ApplicationAttachment(metadata, now)));
            saved.submit(now);
            registrationDB.save(saved);
            Long recordId = internshipRecordDB.ensureRecord(saved.getId());
            return ApplicationResult.from(saved, recordId);
        });
    }

    public ApplicationResult submitSupplement(
        Long accountId,
        Long applicationId,
        SupplementData data,
        List<FileData> files
    ) {
        files.forEach(businessRuleValidator::validateAttachment);
        if (files.isEmpty() && data.changes() == null && (data.note() == null || data.note().isBlank())) {
            throw new BusinessRuleException("Chưa có nội dung bổ sung");
        }
        Runnable check = () -> checkSupplement(accountId, registrationDB.findById(applicationId), Instant.now());
        return transaction.execute(check, files, stored -> {
            Instant now = Instant.now();
            InternshipApplication application = checkSupplement(
                accountId,
                registrationDB.lockApplication(applicationId),
                now
            );
            application.submitSupplement(data, now);
            stored.forEach(metadata -> application.addAttachment(new ApplicationAttachment(metadata, now)));
            registrationDB.save(application);
            Long recordId = internshipRecordDB.ensureRecord(applicationId);
            return ApplicationResult.from(application, recordId);
        });
    }

    /// The student's application in a round; empty when the student has not registered.
    @Transactional(readOnly = true)
    public Optional<ApplicationDetails> loadApplication(Long accountId, Long roundId) {
        accessControl.require(accountId, Action.VIEW_ROUND, findRound(roundId));
        return registrationDB
            .findByStudentAndRound(findStudent(accountId).getId(), roundId)
            .map(ApplicationDetails::from);
    }

    /// The account's notifications of a round, newest first.
    @Transactional(readOnly = true)
    public List<NotificationView> listNotifications(Long accountId, Long roundId) {
        Account account = accessControl.require(accountId, Action.VIEW_NOTIFICATIONS, findRound(roundId));
        return internshipManagementDB
            .findByAccount(account)
            .stream()
            .filter(notification -> notification.getRound().getId().equals(roundId))
            .map(NotificationView::from)
            .toList();
    }

    private RoundDetails detailsOf(InternshipRound round, Long accountId) {
        Instant deadline = internshipManagementDB
            .findEffectiveDeadline(round.getId(), findStudent(accountId).getId(), DeadlineOperation.REGISTRATION)
            .orElse(null);
        return RoundDetails.from(round, findPlan(round.getId()), deadline);
    }

    private InternshipApplication buildApplication(Long accountId, ApplicationSelection selection) {
        InternshipRound round = findRound(selection.roundId());
        accessControl.require(accountId, Action.SUBMIT_APPLICATION, round);
        Student student = findStudent(accountId);
        Instant now = Instant.now();
        if (now.isBefore(findPlan(round.getId()).getRegistrationOpenAt())) {
            throw new BusinessRuleException("Chưa đến thời gian đăng ký");
        }
        businessRuleValidator.checkDeadline(
            internshipManagementDB.findEffectiveDeadline(
                round.getId(),
                student.getId(),
                DeadlineOperation.REGISTRATION
            ),
            now
        );
        if (registrationDB.findByStudentAndRound(student.getId(), round.getId()).isPresent()) {
            throw new BusinessRuleException("Bạn đã đăng ký đợt này");
        }

        if (selection.mode() == RegistrationMode.SELF_FOUND && selection.selfFound() == null) {
            throw new BusinessRuleException("Cần nhập thông tin đơn vị tự liên hệ");
        }
        var application = new InternshipApplication(
            student,
            round,
            selection.mode(),
            selection.mode() == RegistrationMode.SELF_FOUND ? selection.selfFound() : null,
            selection.note()
        );
        int priority = 1;
        for (Long positionId : selection.positionIds() == null ? List.<Long>of() : selection.positionIds()) {
            application.addPreference(
                internshipManagementDB
                    .findPosition(positionId)
                    .orElseThrow(() -> new BusinessRuleException("Vị trí " + positionId + " không tồn tại")),
                priority++
            );
        }
        businessRuleValidator.validate(application);
        return application;
    }

    private InternshipApplication checkSupplement(Long accountId, Optional<InternshipApplication> found, Instant now) {
        InternshipApplication application = found.orElseThrow(() ->
            new NoSuchElementException("Không tìm thấy hồ sơ đăng ký")
        );
        accessControl.require(accountId, Action.SUBMIT_SUPPLEMENT, application);
        businessRuleValidator.checkDeadline(
            internshipManagementDB.findEffectiveDeadline(
                application.getRound().getId(),
                application.getStudent().getId(),
                DeadlineOperation.APP_SUPPLEMENT
            ),
            now
        );
        return application;
    }

    private Student findStudent(Long accountId) {
        return userDB
            .findStudentByAccount(accountId)
            .orElseThrow(() -> new NoSuchElementException("Không tìm thấy hồ sơ sinh viên"));
    }

    private InternshipRound findRound(Long roundId) {
        return internshipManagementDB
            .findRound(roundId)
            .orElseThrow(() -> new NoSuchElementException("Không tìm thấy đợt thực tập"));
    }

    private InternshipPlan findPlan(Long roundId) {
        return internshipManagementDB
            .findPublishedPlan(roundId)
            .orElseThrow(() -> new NoSuchElementException("Đợt thực tập chưa có kế hoạch"));
    }
}
