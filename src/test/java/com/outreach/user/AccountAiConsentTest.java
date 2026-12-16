package com.outreach.user;

import com.outreach.admin.AuditEventService;
import com.outreach.billing.SubscriptionService;
import com.outreach.resume.ResumeRepository;
import com.outreach.resume.storage.FileStorage;
import com.outreach.user.dto.AiConsentResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AccountAiConsentTest {

    @Mock UserRepository userRepository;
    @Mock ResumeRepository resumeRepository;
    @Mock FileStorage fileStorage;
    @Mock SubscriptionService subscriptionService;
    @Mock AuditEventService auditEventService;

    @InjectMocks AccountService accountService;

    @Test
    void grantsAndWithdrawsConsent() {
        UUID userId = UUID.randomUUID();
        User user = new User();
        user.setAiProcessingConsentAt(null);
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));

        AiConsentResponse granted = accountService.updateAiConsent(userId, true);

        assertTrue(granted.consented());
        assertNotNull(granted.consentedAt());
        verify(auditEventService).record(eq(userId),
                eq(AuditEventService.AI_CONSENT_GRANTED),
                eq(Map.of("action", "granted")));

        AiConsentResponse withdrawn = accountService.updateAiConsent(userId, false);

        assertFalse(withdrawn.consented());
        assertTrue(withdrawn.consentedAt() == null);
        verify(auditEventService).record(eq(userId),
                eq(AuditEventService.AI_CONSENT_WITHDRAWN),
                eq(Map.of("action", "withdrawn")));
    }
}
