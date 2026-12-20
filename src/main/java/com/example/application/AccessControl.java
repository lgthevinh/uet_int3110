package com.example.application;

import com.example.domain.internship.InternshipRound;
import com.example.domain.user.Account;
import com.example.domain.user.AccountRole;
import org.springframework.stereotype.Component;

/// Decides whether an account may perform an action on a resource.
@Component
public class AccessControl {

    public enum Action { VIEW_ROUND, SUBMIT_APPLICATION }

    public boolean authorize(Account account, Action action, Object resource) {
        if (!account.isActive()) {
            return false;
        }
        return switch (action) {
            case VIEW_ROUND, SUBMIT_APPLICATION -> account.getRole() == AccountRole.STUDENT
                    && resource instanceof InternshipRound round && round.isPublished();
        };
    }
}
