package com.outreach.admin;

import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class AutomationStartupCatchUp {

    private final AutomationCatchUpService catchUpService;

    @Async
    @EventListener(ApplicationReadyEvent.class)
    public void onApplicationReady() {
        catchUpService.runStaleJobs();
    }
}
