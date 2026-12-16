package com.outreach.admin;

import jakarta.persistence.*;
import lombok.*;

import java.time.OffsetDateTime;

@Entity
@Table(name = "automation_settings")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class AutomationSettings {
    @Id
    private Short id;

    @Column(name = "outbound_enabled", nullable = false)
    private Boolean outboundEnabled;

    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;
}
