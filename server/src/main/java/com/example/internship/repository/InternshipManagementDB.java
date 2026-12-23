package com.example.internship.repository;

import com.example.internship.dto.QuotaKey;
import com.example.internship.entity.Account;
import com.example.internship.entity.InternshipNotification;
import com.example.internship.entity.InternshipPlan;
import com.example.internship.entity.InternshipPosition;
import com.example.internship.entity.InternshipRound;
import com.example.internship.entity.enums.DeadlineOperation;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

/// Rounds, plans, positions and notifications.
@Repository
@RequiredArgsConstructor
public class InternshipManagementDB {

    private final EntityManager entityManager;

    public Optional<InternshipRound> findRound(Long roundId) {
        return Optional.ofNullable(entityManager.find(InternshipRound.class, roundId));
    }

    /// All rounds, newest first.
    public List<InternshipRound> listRounds() {
        return entityManager
            .createQuery("select r from InternshipRound r order by r.startDate desc", InternshipRound.class)
            .getResultList();
    }

    public Optional<InternshipPlan> findPublishedPlan(Long roundId) {
        return entityManager
            .createQuery(
                "select p from InternshipPlan p where p.round.id = :roundId and p.published",
                InternshipPlan.class
            )
            .setParameter("roundId", roundId)
            .getResultStream()
            .findFirst();
    }

    public Optional<InternshipPosition> findPosition(Long positionId) {
        return Optional.ofNullable(entityManager.find(InternshipPosition.class, positionId));
    }

    /// Positions of a round whose title, field or organization name contains `criteria`.
    public List<InternshipPosition> listPositions(Long roundId, String criteria) {
        return entityManager
            .createQuery(
                """
                select p from InternshipPosition p join fetch p.hostOrg o
                where p.round.id = :roundId
                  and (p.title ilike concat('%', :criteria, '%')
                       or p.domainField ilike concat('%', :criteria, '%')
                       or o.orgName ilike concat('%', :criteria, '%'))
                order by p.id""",
                InternshipPosition.class
            )
            .setParameter("roundId", roundId)
            .setParameter("criteria", criteria)
            .getResultList();
    }

    /// Empty when neither the organization nor the position has a limit.
    public Optional<Long> getRemainingCapacity(QuotaKey key) {
        return Optional.ofNullable(
            (Long) entityManager
                .createNativeQuery(
                    "select fn_remaining_capacity(:roundId, :hostOrgId, cast(:positionId as bigint))",
                    Long.class
                )
                .setParameter("roundId", key.roundId())
                .setParameter("hostOrgId", key.hostOrgId())
                .setParameter("positionId", key.positionId())
                .getSingleResult()
        );
    }

    /// The student's deadline including extensions; empty when the operation is not open to the student.
    public Optional<Instant> findEffectiveDeadline(Long roundId, Long studentId, DeadlineOperation operation) {
        return Optional.ofNullable(
            (Instant) entityManager
                .createNativeQuery("select fn_effective_deadline(:roundId, :studentId, :operation)", Instant.class)
                .setParameter("roundId", roundId)
                .setParameter("studentId", studentId)
                .setParameter("operation", operation.name())
                .getSingleResult()
        );
    }

    /// Notifications of an account, newest first.
    public List<InternshipNotification> findByAccount(Account account) {
        return entityManager
            .createQuery(
                """
                select n from InternshipNotification n join fetch n.recipient r
                where r.account.id = :accountId
                order by n.publishedAt desc, n.id desc""",
                InternshipNotification.class
            )
            .setParameter("accountId", account.getId())
            .getResultList();
    }
}
