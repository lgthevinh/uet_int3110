package com.example.internship.validation;

import com.example.internship.dto.FileData;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Validator;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/// Checks request data and converts uploaded files.
@Component
@RequiredArgsConstructor
public class InputValidator {

    private final Validator validator;

    public <T> T validate(T input) {
        var violations = validator.validate(input);
        if (!violations.isEmpty()) {
            throw new ConstraintViolationException(violations);
        }
        return input;
    }

    public FileData toFileData(MultipartFile file) throws IOException {
        String name = file.getOriginalFilename();
        if (name == null || name.isBlank() || name.length() > 255) {
            throw new IllegalArgumentException("The file name is missing or too long");
        }
        return new FileData(name, file.getContentType(), file.getBytes());
    }

    public List<FileData> toFileData(List<MultipartFile> files) throws IOException {
        List<FileData> result = new ArrayList<>();
        for (MultipartFile file : files == null ? List.<MultipartFile>of() : files) {
            result.add(toFileData(file));
        }
        return result;
    }
}
