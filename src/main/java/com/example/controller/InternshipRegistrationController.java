package com.example.controller;

import com.example.application.authentication.AccountPrincipal;
import com.example.application.registration.ApplicationResult;
import com.example.application.registration.ApplicationSelection;
import com.example.application.registration.InternshipRegistrationService;
import com.example.application.registration.PositionSummary;
import com.example.application.registration.RoundDetails;
import com.example.service.filestorage.FileData;
import jakarta.validation.Valid;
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
import java.io.UncheckedIOException;
import java.util.List;

/// REST endpoints of the internship registration use case.
@RestController
@RequestMapping("/api/rounds/{roundId}")
public class InternshipRegistrationController {

    private final InternshipRegistrationService registrationService;

    public InternshipRegistrationController(InternshipRegistrationService registrationService) {
        this.registrationService = registrationService;
    }

    @GetMapping
    public RoundDetails loadRound(@AuthenticationPrincipal AccountPrincipal principal, @PathVariable Long roundId) {
        return registrationService.loadRound(principal.id(), roundId);
    }

    @GetMapping("/positions")
    public List<PositionSummary> searchPositions(@AuthenticationPrincipal AccountPrincipal principal,
                                                 @PathVariable Long roundId,
                                                 @RequestParam(required = false) String keyword) {
        return registrationService.searchPositions(principal.id(), roundId, keyword);
    }

    @PostMapping("/applications/prepare")
    public ApplicationResult prepareApplication(@AuthenticationPrincipal AccountPrincipal principal,
                                                @PathVariable Long roundId,
                                                @Valid @RequestBody ApplicationSelection selection) {
        return registrationService.prepareApplication(principal.id(), roundId, selection);
    }

    /// Multipart request: part `application` is the JSON selection, parts `files` are optional documents.
    @PostMapping(path = "/applications", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public ApplicationResult submitApplication(@AuthenticationPrincipal AccountPrincipal principal,
                                               @PathVariable Long roundId,
                                               @Valid @RequestPart("application") ApplicationSelection selection,
                                               @RequestPart(name = "files", required = false) List<MultipartFile> files) {
        List<FileData> fileData = files == null ? List.of() : files.stream().map(this::toFileData).toList();
        return registrationService.submitApplication(principal.id(), roundId, selection, fileData);
    }

    private FileData toFileData(MultipartFile file) {
        try {
            return new FileData(file.getOriginalFilename(), file.getContentType(), file.getBytes());
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
