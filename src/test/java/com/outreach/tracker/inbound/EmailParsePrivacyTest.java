package com.outreach.tracker.inbound;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.outreach.ai.AiInteractionLogger;
import com.outreach.ai.provider.AiTextResponse;
import com.outreach.ai.provider.AiRouter;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class EmailParsePrivacyTest {

    @Test
    void noConsentNeverCallsExternalAi() {
        AiRouter aiRouter = mock(AiRouter.class);
        EmailParseService service = service(aiRouter);

        EmailParseResult result = service.parse(
                "Interview at Acme",
                "Contact jane@example.com",
                false);

        assertTrue("regex".equals(result.source()));
        verify(aiRouter, never()).analyzeEmailText(anyString(), anyBoolean());
    }

    @Test
    void consentPathSendsRedactedPrompt() {
        AiRouter aiRouter = mock(AiRouter.class);
        when(aiRouter.analyzeEmailText(anyString(), anyBoolean()))
                .thenReturn(new AiTextResponse(
                        "{\"company\":\"Acme\",\"role\":\"Engineer\",\"appliedDate\":\"2026-07-01\",\"confidence\":0.95}",
                        "gemini", "gemini-1.5-flash", 100, 25));
        EmailParseService service = service(aiRouter);

        EmailParseResult result = service.parse(
                "Interview at Acme",
                "Contact jane@example.com. Regards, John Doe.",
                true);

        assertTrue("ai".equals(result.source()));
        ArgumentCaptor<String> prompt = ArgumentCaptor.forClass(String.class);
        verify(aiRouter).analyzeEmailText(prompt.capture(), anyBoolean());
        assertFalse(prompt.getValue().contains("jane@example.com"));
        assertTrue(prompt.getValue().contains("[EMAIL]"));
    }

    @Test
    void providerFailureFallsBackToRules() {
        AiRouter aiRouter = mock(AiRouter.class);
        when(aiRouter.analyzeEmailText(anyString(), anyBoolean()))
                .thenThrow(new RuntimeException("provider unavailable"));
        EmailParseService service = service(aiRouter);

        EmailParseResult result = service.parse(
                "Software Engineer at Acme",
                "Thank you for applying",
                true);

        assertTrue("regex".equals(result.source()));
    }

    @Test
    void quoteAndSignatureAreNotIncludedInAiPrompt() {
        AiRouter aiRouter = mock(AiRouter.class);
        when(aiRouter.analyzeEmailText(anyString(), anyBoolean()))
                .thenReturn(new AiTextResponse(
                        "{\"company\":\"Acme\",\"role\":\"Engineer\",\"appliedDate\":null,\"confidence\":0.8}",
                        "gemini", "gemini-1.5-flash", 100, 25));
        EmailParseService service = service(aiRouter);

        service.parse("Application at Acme",
                "Thanks for applying.\nRegards,\nJane Candidate\nOn Monday, someone wrote:\nquoted old text",
                true);

        ArgumentCaptor<String> prompt = ArgumentCaptor.forClass(String.class);
        verify(aiRouter).analyzeEmailText(prompt.capture(), anyBoolean());
        assertFalse(prompt.getValue().contains("Jane Candidate"));
        assertFalse(prompt.getValue().contains("quoted old text"));
    }

    private static EmailParseService service(AiRouter aiRouter) {
        return new EmailParseService(aiRouter, mock(AiInteractionLogger.class), new ObjectMapper());
    }
}
