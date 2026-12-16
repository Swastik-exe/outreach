package com.outreach.admin;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;

@Service
@RequiredArgsConstructor
public class AutomationSettingsService {

    private final AutomationSettingsRepository repository;

    @Value("${app.automation.outbound-enabled:true}")
    private boolean envOutboundEnabled;

    @Transactional(readOnly = true)
    public boolean isOutboundEnabled() {
        if (!envOutboundEnabled) return false;
        return repository.findById((short) 1)
                .map(settings -> Boolean.TRUE.equals(settings.getOutboundEnabled()))
                .orElse(true);
    }

    @Transactional
    public boolean setOutboundEnabled(boolean enabled) {
        AutomationSettings settings = repository.findById((short) 1)
                .orElse(AutomationSettings.builder()
                        .id((short) 1)
                        .outboundEnabled(true)
                        .updatedAt(OffsetDateTime.now())
                        .build());
        settings.setOutboundEnabled(enabled);
        settings.setUpdatedAt(OffsetDateTime.now());
        repository.save(settings);
        return enabled;
    }
}
