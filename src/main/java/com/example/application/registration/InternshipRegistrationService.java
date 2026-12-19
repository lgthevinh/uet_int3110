package com.example.application.registration;

import com.example.application.AccessControl;
import com.example.application.AccessControl.Action;
import com.example.application.BusinessRuleException;
import com.example.application.BusinessRuleValidator;
import com.example.domain.internship.InternshipPosition;
import com.example.domain.internship.InternshipRound;
import com.example.domain.registration.ApplicationDocument;
import com.example.domain.registration.InternshipApplication;
import com.example.domain.user.Account;
import com.example.persistence.InternshipManagementDB;
import com.example.persistence.RegistrationDB;
import com.example.persistence.UserDB;
import com.example.service.filestorage.FileData;
import com.example.service.filestorage.FileMetadata;
import com.example.service.filestorage.IFileStorageService;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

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
public class InternshipRegistrationService {

    private final UserDB userDB;
    private final InternshipManagementDB internshipManagementDB;
    private final RegistrationDB registrationDB;
    private final AccessControl accessControl;
    private final BusinessRuleValidator businessRuleValidator;
    private final IFileStorageService fileStorageService;

    public InternshipRegistrationService(UserDB userDB, InternshipManagementDB internshipManagementDB,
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
        authorize(accountId, Action.VIEW_ROUND);
        return RoundDetails.from(findRound(roundId));
    }

    /// Positions of the round matching `criteria` in title or host organization; never creates an application.
    @Transactional(readOnly = true)
    public List<PositionSummary> searchPositions(Long accountId, Long roundId, String criteria) {
        authorize(accountId, Action.VIEW_ROUND);
        findRound(roundId);
        String keyword = criteria == null ? "" : criteria.strip();
        return internshipManagementDB.searchPositions(roundId, keyword).stream()
                .map(PositionSummary::from)
                .toList();
    }

    /// Validates the selection and returns the application it would create, without saving anything.
    @Transactional(readOnly = true)
    public ApplicationResult prepareApplication(Long accountId, Long roundId, ApplicationSelection selection) {
        Account student = authorize(accountId, Action.SUBMIT_APPLICATION);
        return ApplicationResult.from(buildValidApplication(student, roundId, selection));
    }

    @Transactional
    public ApplicationResult submitApplication(Long accountId, Long roundId, ApplicationSelection selection,
                                               List<FileData> files) {
        Account student = authorize(accountId, Action.SUBMIT_APPLICATION);
        // Checked again on confirmation: the round or the student's applications may have changed since the preview.
        InternshipApplication application = buildValidApplication(student, roundId, selection);

        List<String> storedKeys = new ArrayList<>();
        try {
            for (FileData file : files) {
                FileMetadata metadata = fileStorageService.store(file);
                storedKeys.add(metadata.storageKey());
                application.addDocument(new ApplicationDocument(metadata.storageKey(), metadata.originalName(),
                        metadata.contentType(), metadata.size()));
            }
            application.submit(Instant.now());
            // Flush inside the try so constraint violations surface here and the new, unreferenced files are removed.
            registrationDB.saveAndFlush(application);
        } catch (RuntimeException e) {
            storedKeys.forEach(fileStorageService::delete);
            throw e;
        }
        return ApplicationResult.from(application);
    }

    private InternshipApplication buildValidApplication(Account student, Long roundId, ApplicationSelection selection) {
        InternshipRound round = findRound(roundId);
        if (registrationDB.findByStudentAndRound(student.getId(), roundId).isPresent()) {
            throw new BusinessRuleException("You have already registered for this round");
        }

        var application = new InternshipApplication(student, round,
                selection.selfContactOrganization(), selection.selfContactDescription());
        List<Long> positionIds = selection.positionIdsOrEmpty();
        if (!positionIds.isEmpty()) {
            Map<Long, InternshipPosition> positions = internshipManagementDB.findPositions(roundId, positionIds)
                    .stream()
                    .collect(Collectors.toMap(InternshipPosition::getId, Function.identity()));
            for (int i = 0; i < positionIds.size(); i++) {
                InternshipPosition position = positions.get(positionIds.get(i));
                if (position == null) {
                    throw new BusinessRuleException("Position " + positionIds.get(i) + " is not published in this round");
                }
                application.addPreference(position, i + 1);
            }
        }
        businessRuleValidator.validate(application);
        return application;
    }

    private Account authorize(Long accountId, Action action) {
        Account account = userDB.findById(accountId)
                .orElseThrow(() -> new AccessDeniedException("Account not found"));
        if (!accessControl.authorize(account, action)) {
            throw new AccessDeniedException("Not allowed: " + action);
        }
        return account;
    }

    private InternshipRound findRound(Long roundId) {
        return internshipManagementDB.findById(roundId)
                .orElseThrow(() -> new NoSuchElementException("Round " + roundId + " not found"));
    }
}
