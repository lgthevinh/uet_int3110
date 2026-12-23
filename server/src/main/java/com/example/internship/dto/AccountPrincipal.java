package com.example.internship.dto;

import com.example.internship.entity.enums.AccountRole;

import java.io.Serializable;

/// Identity of the authenticated account, kept in the HTTP session.
public record AccountPrincipal(Long accountId, String username, AccountRole role) implements Serializable {
}
