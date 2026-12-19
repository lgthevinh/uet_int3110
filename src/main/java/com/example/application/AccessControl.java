package com.example.application;

import com.example.domain.user.Account;
import org.springframework.stereotype.Component;

/// Decides whether an account may perform an action.
@Component
public class AccessControl {

    public enum Action { VIEW_ROUND, SUBMIT_APPLICATION }

    public boolean authorize(Account account, Action action) {
        return switch (action) {
            case VIEW_ROUND, SUBMIT_APPLICATION ->
                    account.getRole() == Account.Role.STUDENT && account.getStatus() == Account.Status.ACTIVE;
        };
    }
}
