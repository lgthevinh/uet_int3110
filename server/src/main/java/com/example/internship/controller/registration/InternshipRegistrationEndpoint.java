package com.example.internship.controller.registration;

import com.example.internship.dto.AccountPrincipal;
import com.example.internship.dto.ApplicationDetails;
import com.example.internship.dto.ApplicationPreview;
import com.example.internship.dto.ApplicationResult;
import com.example.internship.dto.ApplicationSelection;
import com.example.internship.dto.NotificationView;
import com.example.internship.dto.PositionSummary;
import com.example.internship.dto.RoundDetails;
import com.example.internship.dto.SupplementData;
import com.example.internship.validation.InputValidator;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.Optional;

/// REST endpoints for internship registration.
@RestController
@RequestMapping("/api/student")
@RequiredArgsConstructor
class InternshipRegistrationEndpoint {

    private final InternshipRegistrationController controller;
    private final InputValidator inputValidator;

    @GetMapping("/rounds")
    List<RoundDetails> listRounds(@AuthenticationPrincipal AccountPrincipal principal) {
        return controller.listRounds(principal.accountId());
    }

    @GetMapping("/rounds/{roundId}")
    RoundDetails loadRound(@AuthenticationPrincipal AccountPrincipal principal, @PathVariable Long roundId) {
        return controller.loadRound(principal.accountId(), roundId);
    }

    @GetMapping("/rounds/{roundId}/positions")
    List<PositionSummary> searchPositions(
        @AuthenticationPrincipal AccountPrincipal principal,
        @PathVariable Long roundId,
        @RequestParam(defaultValue = "") String criteria
    ) {
        return controller.searchPositions(principal.accountId(), roundId, criteria);
    }

    @GetMapping("/rounds/{roundId}/application")
    Optional<ApplicationDetails> loadApplication(
        @AuthenticationPrincipal AccountPrincipal principal,
        @PathVariable Long roundId
    ) {
        return controller.loadApplication(principal.accountId(), roundId);
    }

    @GetMapping("/rounds/{roundId}/notifications")
    List<NotificationView> listNotifications(
        @AuthenticationPrincipal AccountPrincipal principal,
        @PathVariable Long roundId
    ) {
        return controller.listNotifications(principal.accountId(), roundId);
    }

    @PostMapping("/rounds/{roundId}/applications/preview")
    ApplicationPreview prepareApplication(
        @AuthenticationPrincipal AccountPrincipal principal,
        @PathVariable Long roundId,
        @Valid @RequestBody ApplicationSelection selection
    ) {
        return controller.prepareApplication(principal.accountId(), roundId, selection);
    }

    @PostMapping(path = "/applications", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    ApplicationResult submitApplication(
        @AuthenticationPrincipal AccountPrincipal principal,
        @Valid @RequestPart ApplicationSelection application,
        @RequestPart(required = false) List<MultipartFile> files
    ) throws IOException {
        return controller.submitApplication(principal.accountId(), application, inputValidator.toFileData(files));
    }

    @PostMapping(path = "/applications/{applicationId}/supplement", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    ApplicationResult submitSupplement(
        @AuthenticationPrincipal AccountPrincipal principal,
        @PathVariable Long applicationId,
        @Valid @RequestPart SupplementData data,
        @RequestPart(required = false) List<MultipartFile> files
    ) throws IOException {
        return controller.submitSupplement(
            principal.accountId(),
            applicationId,
            data,
            inputValidator.toFileData(files)
        );
    }
}
