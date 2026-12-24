package com.example.internship.dto;

import com.example.internship.entity.ApplicationAttachment;

/// File attached to an application.
public record AttachmentView(Long attachmentId, String originalFilename, String mimeType, long fileSize) {

    public static AttachmentView from(ApplicationAttachment attachment) {
        return new AttachmentView(
            attachment.getId(),
            attachment.getOriginalFilename(),
            attachment.getMimeType(),
            attachment.getFileSize()
        );
    }
}
