package com.outreach.profile;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.time.OffsetDateTime;

@Repository
public interface UserProfileRepository extends JpaRepository<UserProfile, UUID> {
    Optional<UserProfile> findByUserId(UUID userId);
    List<UserProfile> findByCohortKey(String cohortKey);

    @Query("""
            SELECT p FROM UserProfile p
            WHERE p.githubConnected = true
              AND p.githubUsername IS NOT NULL
              AND (p.githubLastFetched IS NULL OR p.githubLastFetched < :cutoff)
            ORDER BY p.githubLastFetched ASC NULLS FIRST
            """)
    List<UserProfile> findStaleGithubProfiles(
            @Param("cutoff") OffsetDateTime cutoff,
            Pageable pageable);
}
