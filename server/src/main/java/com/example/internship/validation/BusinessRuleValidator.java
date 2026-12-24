package com.example.internship.validation;

import com.example.internship.dto.FileData;
import com.example.internship.entity.InternshipApplication;
import com.example.internship.entity.InternshipPosition;
import com.example.internship.entity.InternshipPreference;
import com.example.internship.entity.InternshipRound;
import com.example.internship.exception.BusinessRuleException;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.Optional;
import java.util.Set;

/// Checks the business rules of registration.
@Component
public class BusinessRuleValidator {

    private static final Set<String> ATTACHMENT_TYPES = Set.of(
        "application/pdf",
        "image/png",
        "image/jpeg",
        "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
    );

    /// Registration rules: open round, target cohort, registration mode and preferences.
    public void validate(InternshipApplication application) {
        InternshipRound round = application.getRound();
        check(round.isOpen(), "Đợt thực tập chưa mở đăng ký");
        check(
            round.allowsCohort(application.getStudent().getCohort()),
            "Khóa của bạn không thuộc đối tượng của đợt này"
        );

        var preferences = application.getPreferences();
        if (application.isSelfFound()) {
            check(round.isAllowSelfFound(), "Đợt này không nhận đơn vị tự liên hệ");
            check(preferences.isEmpty(), "Chỉ chọn nguyện vọng hoặc đơn vị tự liên hệ");
            return;
        }
        check(!preferences.isEmpty(), "Cần chọn ít nhất một nguyện vọng");
        check(
            round.getMaxPreferences() == null || preferences.size() <= round.getMaxPreferences(),
            "Chỉ được chọn tối đa " + round.getMaxPreferences() + " nguyện vọng"
        );
        check(
            preferences.stream().map(InternshipPreference::getPosition).distinct().count() == preferences.size(),
            "Mỗi vị trí chỉ được chọn một lần"
        );
        for (InternshipPreference preference : preferences) {
            InternshipPosition position = preference.getPosition();
            check(
                position.isPublished() && position.getRound().getId().equals(round.getId()),
                "Vị trí " + position.getId() + " không thuộc đợt này"
            );
        }
    }

    public void validateAttachment(FileData file) {
        check(file.content().length > 0, "Tệp '" + file.originalName() + "' không có nội dung");
        check(ATTACHMENT_TYPES.contains(file.contentType()), "Chỉ nhận tệp PDF, DOCX, PNG hoặc JPEG");
    }

    /// Rejects an operation without a deadline or after it.
    public void checkDeadline(Optional<Instant> deadline, Instant now) {
        check(deadline.isPresent(), "Bạn chưa thể thực hiện thao tác này");
        check(!now.isAfter(deadline.get()), "Đã quá hạn");
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new BusinessRuleException(message);
        }
    }
}
