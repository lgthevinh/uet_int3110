package com.example.internship.security;

import com.example.internship.entity.Account;
import com.example.internship.entity.InternshipApplication;
import com.example.internship.entity.InternshipRound;
import com.example.internship.entity.enums.AccountRole;
import com.example.internship.repository.UserDB;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Component;

/// Decides whether an account may perform an action on a resource.
@Component
@RequiredArgsConstructor
public class AccessControl {

    public enum Action {
        VIEW_ROUND,
        VIEW_NOTIFICATIONS,
        SUBMIT_APPLICATION,
        SUBMIT_SUPPLEMENT
    }

    private final UserDB userDB;

    /// Returns the account if it may perform the action; otherwise throws [AccessDeniedException].
    public Account require(Long accountId, Action action, Object resource) {
        Account account = userDB.findById(accountId).orElseThrow(() -> new AccessDeniedException("Account not found"));
        if (!authorize(account, action, resource)) {
            throw new AccessDeniedException("Not allowed: " + action);
        }
        return account;
    }

    public boolean authorize(Account account, Action action, Object resource) {
        if (!account.isActive() || account.getRole() != AccountRole.STUDENT) {
            return false;
        }
        return switch (action) {
            case VIEW_ROUND, VIEW_NOTIFICATIONS, SUBMIT_APPLICATION -> ((InternshipRound) resource).isPublished();
            case SUBMIT_SUPPLEMENT -> ((InternshipApplication) resource).getStudent().isOwnedBy(account);
        };
    }
}
