package com.outreach.admin;

import com.outreach.user.User;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "user_events")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class UserEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @org.springframework.lang.Nullable
    private UUID id;

    /** ON DELETE SET NULL — analytics events preserved for aggregate analysis after deletion. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id")
    @org.springframework.lang.Nullable
    private User user;

    @Column(name = "event_name", nullable = false, length = 100)
    private String eventName;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "properties", columnDefinition = "jsonb")
    @org.springframework.lang.Nullable
    private String properties;

    @Column(name = "created_at")
    @org.springframework.lang.Nullable
    private OffsetDateTime createdAt;
}
