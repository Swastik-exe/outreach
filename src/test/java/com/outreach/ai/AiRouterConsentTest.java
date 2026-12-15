package com.outreach.ai;

import com.outreach.ai.provider.AiRequest;
import com.outreach.ai.provider.AiResponse;
import com.outreach.ai.provider.AiRouter;
import com.outreach.ai.provider.GeminiProvider;
import com.outreach.ai.provider.GroqProvider;
import com.outreach.ai.provider.RuleBasedEngine;
import com.outreach.ai.TokenBudgetService;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AiRouterConsentTest {

    @Test
    void noConsentCallsNoExternalProviderAndReturnsRuleBasedResult() {
        GeminiProvider gemini = mock(GeminiProvider.class);
        GroqProvider groq = mock(GroqProvider.class);
        RuleBasedEngine ruleBased = mock(RuleBasedEngine.class);
        TokenBudgetService budget = mock(TokenBudgetService.class);
        CircuitBreakerRegistry registry = mock(CircuitBreakerRegistry.class);
        CircuitBreaker cb = mock(CircuitBreaker.class);
        when(registry.circuitBreaker("gemini")).thenReturn(cb);
        when(registry.circuitBreaker("groq")).thenReturn(cb);
        AiResponse expected = new AiResponse(
                70, 70, 70, 70, java.util.List.of(), java.util.List.of(),
                "rule_based", "1", 0, 0);
        when(ruleBased.analyze(any(AiRequest.class))).thenReturn(expected);

        AiRouter router = new AiRouter(gemini, groq, ruleBased, budget, registry);
        AiResponse result = router.analyze(
                new AiRequest("resume text", "Java Developer", "resume_analysis"),
                false);

        assertEquals("rule_based", result.provider());
        verify(gemini, never()).analyze(any(AiRequest.class));
        verify(groq, never()).analyze(any(AiRequest.class));
        verify(ruleBased).analyze(any(AiRequest.class));
    }

    @Test
    void withConsentCallsExternalProviderWithRedactedText() {
        GeminiProvider gemini = mock(GeminiProvider.class);
        GroqProvider groq = mock(GroqProvider.class);
        RuleBasedEngine ruleBased = mock(RuleBasedEngine.class);
        TokenBudgetService budget = mock(TokenBudgetService.class);
        CircuitBreakerRegistry registry = mock(CircuitBreakerRegistry.class);
        CircuitBreaker cb = mock(CircuitBreaker.class);
        when(registry.circuitBreaker("gemini")).thenReturn(cb);
        when(registry.circuitBreaker("groq")).thenReturn(cb);
        when(gemini.isEnabled()).thenReturn(true);
        when(groq.isEnabled()).thenReturn(false);
        when(budget.isExhausted("gemini")).thenReturn(false);
        AiResponse expected = new AiResponse(
                80, 80, 80, 80, java.util.List.of(), java.util.List.of(),
                "gemini", "gemini-test", 10, 10);
        when(gemini.analyze(any(AiRequest.class))).thenReturn(expected);
        when(cb.executeSupplier(any(Supplier.class))).thenAnswer(invocation ->
                invocation.<Supplier<AiResponse>>getArgument(0).get());

        AiRouter router = new AiRouter(gemini, groq, ruleBased, budget, registry);
        AiResponse result = router.analyze(
                new AiRequest(
                        "Skills: Java. Email: jane@example.com. Phone: 9876543210.",
                        "Java Developer",
                        "resume_analysis"),
                true);

        assertEquals("gemini", result.provider());
        ArgumentCaptor<AiRequest> requestCaptor = ArgumentCaptor.forClass(AiRequest.class);
        verify(gemini).analyze(requestCaptor.capture());
        assertEquals(
                "Skills: Java. Email: [EMAIL]. Phone: [PHONE].",
                requestCaptor.getValue().resumeText());
    }
}
