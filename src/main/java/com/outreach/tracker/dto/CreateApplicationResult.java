package com.outreach.tracker.dto;

/**
 * Returned by POST /applications.
 * When possibleDuplicate=true, the application was NOT created;
 * existingMatch contains the fuzzy-matched application.
 * Re-POST with ?force=true to bypass the dedup check.
 */
public record CreateApplicationResult(
        @org.springframework.lang.Nullable ApplicationResponse application,
        boolean possibleDuplicate,
        @org.springframework.lang.Nullable ApplicationResponse existingMatch
) {}
