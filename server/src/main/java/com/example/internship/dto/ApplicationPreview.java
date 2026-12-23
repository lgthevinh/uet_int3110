package com.example.internship.dto;

import java.util.List;

/// Result of checking a selection before it is submitted.
public record ApplicationPreview(ApplicationSelection selection, boolean valid, List<String> issues) {
}
