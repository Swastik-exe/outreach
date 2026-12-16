package com.outreach.score;

import com.outreach.user.User;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "career_health_scores")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class CareerHealthScore {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @org.springframework.lang.Nullable
    private UUID id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", unique = true)
    @org.springframework.lang.Nullable
    private User user;

    @Column(name = "overall_score")
    @org.springframework.lang.Nullable
    private Integer overallScore;

    @Column(name = "resume_score")
    @org.springframework.lang.Nullable
    private Integer resumeScore;

    @Column(name = "applications_score")
    @org.springframework.lang.Nullable
    private Integer applicationsScore;

    @Column(name = "skills_score")
    @org.springframework.lang.Nullable
    private Integer skillsScore;

    @Column(name = "profile_score")
    @org.springframework.lang.Nullable
    private Integer profileScore;

    @Column(name = "github_score")
    @org.springframework.lang.Nullable
    private Integer githubScore;

    /** CGPA is a component within the 1000 ceiling, not additive (D4). */
    @Column(name = "cgpa_component")
    @org.springframework.lang.Nullable
    private Integer cgpaComponent;

    @Column(name = "github_weight_redistributed")
    @org.springframework.lang.Nullable
    private Boolean githubWeightRedistributed;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "breakdown", columnDefinition = "jsonb")
    @org.springframework.lang.Nullable
    private String breakdown;

    @Column(name = "next_action", columnDefinition = "text")
    @org.springframework.lang.Nullable
    private String nextAction;

    @Column(name = "band", length = 30)
    @org.springframework.lang.Nullable
    private String band;

    @Column(name = "weekly_delta")
    @org.springframework.lang.Nullable
    private Integer weeklyDelta;

    /** Optimistic lock counter — service layer catches OptimisticLockException and retries (D10). */
    @Version
    @Column(name = "version")
    @org.springframework.lang.Nullable
    private Integer version;

    /** Dirty flag: set TRUE on any score-relevant data change; cleared by daily scoring job (D7). */
    @Column(name = "is_stale")
    @org.springframework.lang.Nullable
    private Boolean isStale;

    @Column(name = "stale_at")
    @org.springframework.lang.Nullable
    private OffsetDateTime staleAt;

    @Column(name = "last_computed_at")
    @org.springframework.lang.Nullable
    private OffsetDateTime lastComputedAt;
}
