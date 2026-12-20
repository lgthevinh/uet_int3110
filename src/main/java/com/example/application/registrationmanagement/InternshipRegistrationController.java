package com.example.application.registrationmanagement;

import com.example.application.AccessControl;
import com.example.application.AccessControl.Action;
import com.example.application.BusinessRuleException;
import com.example.application.BusinessRuleValidator;
import com.example.domain.internship.InternshipPlan;
import com.example.domain.internship.InternshipPosition;
import com.example.domain.internship.InternshipRound;
import com.example.domain.registration.ApplicationAttachment;
import com.example.domain.registration.InternshipApplication;
import com.example.domain.user.Account;
import com.example.domain.user.Student;
import com.example.persistence.InternshipManagementDB;
import com.example.persistence.RegistrationDB;
import com.example.persistence.UserDB;
import com.example.service.filestorage.FileData;
import com.example.service.filestorage.FileMetadata;
import com.example.service.filestorage.IFileStorageService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.io.IOException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.function.Function;
import java.util.stream.Collectors;

/// Coordinates the internship registration use case: view a round, search positions,
/// preview and submit an application.
@Service
public class InternshipRegistrationController {

    private static final Logger log = LoggerFactory.getLogger(InternshipRegistrationController.class);

    private final UserDB userDB;
    private final InternshipManagementDB internshipManagementDB;
    private final RegistrationDB registrationDB;
    private final AccessControl accessControl;
    private final BusinessRuleValidator businessRuleValidator;
    private final IFileStorageService fileStorageService;

    public InternshipRegistrationController(UserDB userDB, InternshipManagementDB internshipManagementDB,
                                            RegistrationDB registrationDB, AccessControl accessControl,
                                            BusinessRuleValidator businessRuleValidator,
                                            IFileStorageService fileStorageService) {
        this.userDB = userDB;
        this.internshipManagementDB = internshipManagementDB;
        this.registrationDB = registrationDB;
        this.accessControl = accessControl;
        this.businessRuleValidator = businessRuleValidator;
        this.fileStorageService = fileStorageService;
    }

    @Transactional(readOnly = true)
    public RoundDetails loadRound(Long accountId, Long roundId) {
        InternshipRound round = findRound(roundId);
        authorize(accountId, Action.VIEW_ROUND, round);
        return RoundDetails.from(round, findCurrentPlan(roundId), Instant.now());
    }

    /// Published positions of the round matching `criteria` in title or host organization; never creates an application.
    @Transactional(readOnly = true)
    public List<PositionSummary> searchPositions(Long accountId, Long roundId, String criteria) {
        InternshipRound round = findRound(roundId);
        authorize(accountId, Action.VIEW_ROUND, round);
        String keyword = criteria == null ? "" : criteria.strip();
        return internshipManagementDB.searchPositions(roundId, keyword, true).stream()
                .map(PositionSummary::from)
                .toList();
    }

    /// Validates the selection and returns the application it would create, without saving anything.
    @Transactional(readOnly = true)
    public ApplicationResult prepareApplication(Long accountId, Long roundId, ApplicationSelection selection) {
        return ApplicationResult.from(buildValidApplication(accountId, roundId, selection, Instant.now()));
    }

    @Transactional(rollbackFor = IOException.class)
    public ApplicationResult submitApplication(Long accountId, Long roundId, ApplicationSelection selection,
                                               List<FileData> files) throws IOException {
        Instant now = Instant.now();
        // Checked again on confirmation: the round or the student's applications may have changed since the preview.
        InternshipApplication application = buildValidApplication(accountId, roundId, selection, now);

        List<String> storedKeys = new ArrayList<>();
        deleteFilesOnRollback(storedKeys);
        for (FileData file : files) {
            FileMetadata metadata = fileStorageService.store(file);
            storedKeys.add(metadata.storageKey());
            application.addAttachment(new ApplicationAttachment(metadata.storageKey(), metadata.originalName(),
                    metadata.contentType(), metadata.size(), now));
        }
        application.submit(now);
        return ApplicationResult.from(registrationDB.save(application));
    }

    private InternshipApplication buildValidApplication(Long accountId, Long roundId, ApplicationSelection selection,
                                                        Instant now) {
        InternshipRound round = findRound(roundId);
        authorize(accountId, Action.SUBMIT_APPLICATION, round);
        if (!findCurrentPlan(roundId).isRegistrationOpen(now)) {
            throw new BusinessRuleException("Registration for round '" + round.getRoundName() + "' is closed");
        }
        Student student = userDB.findStudentByAccount(accountId)
                .orElseThrow(() -> new AccessDeniedException("No student profile for this account"));
        if (registrationDB.findByStudentAndRound(student.getId(), roundId).isPresent()) {
            throw new BusinessRuleException("You have already registered for this round");
        }

        var application = new InternshipApplication(student, round, selection.selfFoundOrgName(),
                selection.selfFoundPosition(), selection.selfFoundAddress(), selection.selfFoundContact());
        List<Long> positionIds = selection.positionIdsOrEmpty();
        if (!positionIds.isEmpty()) {
            Map<Long, InternshipPosition> positions = internshipManagementDB.findPositions(roundId, positionIds)
                    .stream()
                    .collect(Collectors.toMap(InternshipPosition::getId, Function.identity()));
            for (int i = 0; i < positionIds.size(); i++) {
                InternshipPosition position = positions.get(positionIds.get(i));
                if (position == null) {
                    throw new BusinessRuleException("Position " + positionIds.get(i) + " does not belong to this round");
                }
                application.addPreference(position, i + 1);
            }
        }
        businessRuleValidator.validate(application);
        return application;
    }

    // Stored files are outside the database transaction, so new ones are removed when it does not commit.
    private void deleteFilesOnRollback(List<String> storageKeys) {
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int status) {
                if (status == STATUS_COMMITTED) {
                    return;
                }
                for (String key : storageKeys) {
                    try {
                        fileStorageService.delete(key);
                    } catch (IOException e) {
                        log.warn("Could not delete unreferenced file {}", key, e);
                    }
                }
            }
        });
    }

    private void authorize(Long accountId, Action action, InternshipRound round) {
        Account account = userDB.findById(accountId)
                .orElseThrow(() -> new AccessDeniedException("Account not found"));
        if (!accessControl.authorize(account, action, round)) {
            throw new AccessDeniedException("Not allowed: " + action);
        }
    }

    private InternshipRound findRound(Long roundId) {
        return internshipManagementDB.findById(roundId)
                .orElseThrow(() -> new NoSuchElementException("Round " + roundId + " not found"));
    }

    private InternshipPlan findCurrentPlan(Long roundId) {
        return internshipManagementDB.findCurrentPlan(roundId)
                .orElseThrow(() -> new NoSuchElementException("Round " + roundId + " has no published plan"));
    }
}
