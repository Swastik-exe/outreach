package com.outreach.feedback;

import com.outreach.user.User;
import jakarta.persistence.*;
import lombok.*;

import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "feedback")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Feedback {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @org.springframework.lang.Nullable
    private UUID id;

    /** ON DELETE SET NULL — feedback outlives anonymous/deleted users for product learning. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id")
    @org.springframework.lang.Nullable
    private User user;

    @Column(name = "message", nullable = false, columnDefinition = "text")
    private String message;

    @Column(name = "screen", length = 120)
    @org.springframework.lang.Nullable
    private String screen;

    /** bug | feature */
    @Column(name = "type", length = 20)
    @org.springframework.lang.Nullable
    private String type;

    @Column(name = "created_at")
    @org.springframework.lang.Nullable
    private OffsetDateTime createdAt;
}
