package com.example.internship.repository;

import com.example.internship.entity.Account;
import com.example.internship.entity.Student;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;

/// Accounts and the role profiles linked to them.
public interface UserDB extends DB<Account, Long> {

    @Query("select a from Account a where a.username = :login")
    Optional<Account> findByLogin(String login);

    @Query("select s from Student s where s.account.id = :accountId")
    Optional<Student> findStudentByAccount(Long accountId);
}
