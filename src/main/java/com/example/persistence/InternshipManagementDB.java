package com.example.persistence;

import com.example.domain.internship.InternshipPlan;
import com.example.domain.internship.InternshipPosition;
import com.example.domain.internship.InternshipRound;
import org.springframework.data.jpa.repository.Query;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

/// Repository of internship rounds with their plans, host organizations and positions.
public interface InternshipManagementDB extends DB<InternshipRound, Long> {

    /// The most recently published plan of a round.
    @Query("""
            select p from InternshipPlan p
            where p.round.id = :roundId and p.published = true
            order by p.publishedAt desc
            limit 1""")
    Optional<InternshipPlan> findCurrentPlan(Long roundId);

    /// Positions of a round whose title or host organization name contains `keyword`, case-insensitive.
    @Query("""
            select p from InternshipPosition p join fetch p.hostOrganization o
            where p.round.id = :roundId
              and (:publishedOnly = false or p.publishStatus = com.example.domain.internship.PublishStatus.PUBLISHED)
              and (lower(p.title) like lower(concat('%', :keyword, '%'))
                   or lower(o.orgName) like lower(concat('%', :keyword, '%')))
            order by p.id""")
    List<InternshipPosition> searchPositions(Long roundId, String keyword, boolean publishedOnly);

    @Query("""
            select p from InternshipPosition p join fetch p.hostOrganization
            where p.round.id = :roundId and p.id in :positionIds""")
    List<InternshipPosition> findPositions(Long roundId, Collection<Long> positionIds);
}
