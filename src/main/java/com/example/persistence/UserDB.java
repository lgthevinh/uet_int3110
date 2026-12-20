package com.example.persistence;

import com.example.domain.user.Account;
import com.example.domain.user.Student;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;

/// Repository of accounts and the user profiles linked to them.
public interface UserDB extends DB<Account, Long> {

    Optional<Account> findByUsername(String username);

    @Query("select s from Student s where s.account.id = :accountId")
    Optional<Student> findStudentByAccount(Long accountId);
}
