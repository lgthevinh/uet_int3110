package com.example.application.authentication;

import com.example.domain.user.Account;

import java.io.Serializable;

/// Identity of the authenticated account, kept in the HTTP session.
public record AccountPrincipal(Long id, String login, String fullName, Account.Role role) implements Serializable {
}
