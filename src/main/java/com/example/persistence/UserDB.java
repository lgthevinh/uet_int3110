package com.example.persistence;

import com.example.domain.user.Account;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

/// Repository of accounts.
public interface UserDB extends JpaRepository<Account, Long> {

    Optional<Account> findByLogin(String login);
}
