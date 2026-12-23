package com.example.internship.repository;

import com.example.internship.entity.InternshipRecord;
import org.springframework.data.jpa.repository.NativeQuery;

/// Internship records.
public interface InternshipRecordDB extends WritableDB<InternshipRecord, Long> {

    /// Creates the record of an application if needed and returns its id.
    @NativeQuery("select fn_ensure_record(:applicationId)")
    Long ensureRecord(Long applicationId);
}
