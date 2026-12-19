package com.example.persistence;

import com.example.domain.internship.InternshipPosition;
import com.example.domain.internship.InternshipRound;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.Collection;
import java.util.List;

/// Repository of internship rounds and their positions.
public interface InternshipManagementDB extends JpaRepository<InternshipRound, Long> {

    /// Positions of a round whose title or host organization contains `keyword`, case-insensitive.
    @Query("""
            select p from InternshipPosition p
            where p.round.id = :roundId
              and (lower(p.title) like lower(concat('%', :keyword, '%'))
                   or lower(p.hostOrganization) like lower(concat('%', :keyword, '%')))
            order by p.id""")
    List<InternshipPosition> searchPositions(Long roundId, String keyword);

    @Query("select p from InternshipPosition p where p.round.id = :roundId and p.id in :positionIds")
    List<InternshipPosition> findPositions(Long roundId, Collection<Long> positionIds);
}
