package com.example.application.authentication;

import com.example.domain.user.AccountRole;

import java.io.Serializable;

/// Identity of the authenticated account, kept in the HTTP session.
public record AccountPrincipal(Long accountId, String username, AccountRole role) implements Serializable {
}
