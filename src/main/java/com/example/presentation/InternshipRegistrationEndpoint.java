package com.example.presentation;

import com.example.application.authentication.AccountPrincipal;
import com.example.application.registrationmanagement.ApplicationResult;
import com.example.application.registrationmanagement.ApplicationSelection;
import com.example.application.registrationmanagement.InternshipRegistrationController;
import com.example.application.registrationmanagement.PositionSummary;
import com.example.application.registrationmanagement.RoundDetails;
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
import java.util.ArrayList;
import java.util.List;

/// REST endpoints of the internship registration use case.
@RestController
@RequestMapping("/api/rounds/{roundId}")
public class InternshipRegistrationEndpoint {

    private final InternshipRegistrationController registrationController;

    public InternshipRegistrationEndpoint(InternshipRegistrationController registrationController) {
        this.registrationController = registrationController;
    }

    @GetMapping
    public RoundDetails loadRound(@AuthenticationPrincipal AccountPrincipal principal, @PathVariable Long roundId) {
        return registrationController.loadRound(principal.accountId(), roundId);
    }

    @GetMapping("/positions")
    public List<PositionSummary> searchPositions(@AuthenticationPrincipal AccountPrincipal principal,
                                                 @PathVariable Long roundId,
                                                 @RequestParam(name = "keyword", required = false) String criteria) {
        return registrationController.searchPositions(principal.accountId(), roundId, criteria);
    }

    @PostMapping("/applications/prepare")
    public ApplicationResult prepareApplication(@AuthenticationPrincipal AccountPrincipal principal,
                                                @PathVariable Long roundId,
                                                @Valid @RequestBody ApplicationSelection selection) {
        return registrationController.prepareApplication(principal.accountId(), roundId, selection);
    }

    /// Multipart request: part `application` is the JSON selection, parts `files` are optional documents.
    @PostMapping(path = "/applications", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public ApplicationResult submitApplication(@AuthenticationPrincipal AccountPrincipal principal,
                                               @PathVariable Long roundId,
                                               @Valid @RequestPart("application") ApplicationSelection selection,
                                               @RequestPart(name = "files", required = false) List<MultipartFile> files)
            throws IOException {
        List<FileData> fileData = new ArrayList<>();
        for (MultipartFile file : files == null ? List.<MultipartFile>of() : files) {
            fileData.add(new FileData(file.getOriginalFilename(), file.getContentType(), file.getBytes()));
        }
        return registrationController.submitApplication(principal.accountId(), roundId, selection, fileData);
    }
}
