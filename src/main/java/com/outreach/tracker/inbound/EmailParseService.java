package com.outreach.tracker.inbound;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.outreach.ai.AiInteractionLogger;
import com.outreach.ai.provider.AiTextResponse;
import com.outreach.ai.provider.AiRouter;
import com.outreach.ai.provider.PiiRedactor;
import com.outreach.ai.provider.PromptSanitizer;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Extracts application fields (company, role, date) from inbound email content.
 *
 * Strategy: try Gemini/Groq through the consent-gated AiRouter, then regex.
 *
 * Confidence < 0.6 → draft is still created but flagged for manual review.
 */
@Slf4j
@Service
public class EmailParseService {

    // Regex patterns for fallback parsing
    private static final Pattern SUBJECT_AT  = Pattern.compile(
            "(?i)(?:re:|fwd:|fw:)?\\s*(?:application|applied|apply)\\s+(?:for\\s+)?(.+?)\\s+(?:at|@|\\bat\\b)\\s+(.+?)(?:\\s*[-–|]|$)");
    private static final Pattern SUBJECT_DASH = Pattern.compile(
            "(?i)(?:re:|fwd:|fw:)?\\s*(.+?)\\s+[-–|]\\s+(.+?)(?:\\s*[-–|]|$)");
    private static final Pattern DATE_ISO    = Pattern.compile(
            "\\b(\\d{4}-\\d{2}-\\d{2})\\b");
    private static final Pattern DATE_WORDS  = Pattern.compile(
            "(?i)\\b(\\d{1,2})\\s+(January|February|March|April|May|June|July|August|September|October|November|December)\\s+(\\d{4})\\b");

    private static final String PARSE_PROMPT = """
            You are an email parser extracting job application information.
            Given the email subject and body below, extract:
            - company: the company/organization name the user applied to
            - role: the job title/role applied for
            - appliedDate: the date the application was submitted (YYYY-MM-DD), or null if unknown
            - confidence: a float 0.0-1.0 indicating how confident you are in the extraction
            
            Respond ONLY with valid JSON in this exact format:
            {"company":"CompanyName","role":"Job Title","appliedDate":"YYYY-MM-DD","confidence":0.85}
            
            If you cannot determine a field, use null for strings and 0.3 for confidence.
            
            EMAIL SUBJECT: %s
            EMAIL BODY (first 1000 chars): %s
            """;

    private final AiRouter aiRouter;
    private final AiInteractionLogger interactionLogger;
    private final ObjectMapper mapper;

    public EmailParseService(AiRouter aiRouter, AiInteractionLogger interactionLogger,
                             ObjectMapper mapper) {
        this.aiRouter = aiRouter;
        this.interactionLogger = interactionLogger;
        this.mapper = mapper;
    }

    public EmailParseResult parse(String subject, String bodyText) {
        return parse(subject, bodyText, false, null);
    }

    public EmailParseResult parse(String subject, String bodyText, boolean externalAiAllowed) {
        return parse(subject, bodyText, externalAiAllowed, null);
    }

    public EmailParseResult parse(String subject, String bodyText, boolean externalAiAllowed,
                                  UUID userId) {
        // Sanitize inputs
        String safeSubject = sanitize(subject, 200);
        String safeBody    = sanitize(bodyText, 2000);
        safeBody = stripQuotedReplies(safeBody);
        safeSubject = PiiRedactor.redact(PromptSanitizer.sanitize(safeSubject));
        safeBody = PiiRedactor.redact(PromptSanitizer.sanitize(safeBody));

        if (externalAiAllowed) {
            String prompt = PARSE_PROMPT.formatted(safeSubject,
                    safeBody.substring(0, Math.min(safeBody.length(), 1000)));
            long start = System.currentTimeMillis();
            AiTextResponse response = null;
            boolean success = false;
            try {
                response = aiRouter.analyzeEmailText(prompt, true);
                if (response != null) {
                    EmailParseResult result = parseAiJson(response.text(), "ai");
                    success = true;
                    return result;
                }
            } catch (Exception e) {
                log.warn("External email parse failed: {}", e.getMessage());
            } finally {
                if (response != null) {
                    interactionLogger.logText(userId, "inbound_email_parse", response,
                            System.currentTimeMillis() - start, success);
                }
            }
        }
        return parseWithRegex(safeSubject, safeBody);
    }

    // ── Parse AI JSON response ────────────────────────────────────────────────

    private EmailParseResult parseAiJson(String text, String source) throws Exception {
        // Extract the JSON object from the text (might have surrounding prose)
        int start = text.indexOf('{');
        int end   = text.lastIndexOf('}');
        if (start < 0 || end < 0) throw new IllegalArgumentException("No JSON found in AI response");

        JsonNode json = mapper.readTree(text.substring(start, end + 1));
        String company   = json.path("company").isNull()     ? null : json.path("company").asText(null);
        String role      = json.path("role").isNull()        ? null : json.path("role").asText(null);
        String dateStr   = json.path("appliedDate").isNull() ? null : json.path("appliedDate").asText(null);
        double confidence = json.path("confidence").asDouble(0.3);

        LocalDate date = parseDate(dateStr);

        return new EmailParseResult(
                company, role, date != null ? date : LocalDate.now(),
                BigDecimal.valueOf(confidence).min(BigDecimal.ONE).max(BigDecimal.ZERO),
                source
        );
    }

    // ── Regex fallback ────────────────────────────────────────────────────────

    private EmailParseResult parseWithRegex(String subject, String body) {
        String company = null;
        String role    = null;

        // Try "Role at Company" pattern in subject
        Matcher m1 = SUBJECT_AT.matcher(subject);
        if (m1.find()) {
            role    = m1.group(1).trim();
            company = m1.group(2).trim();
        }

        // Try "Role - Company" pattern in subject
        if (company == null) {
            Matcher m2 = SUBJECT_DASH.matcher(subject);
            if (m2.find()) {
                role    = m2.group(1).trim();
                company = m2.group(2).trim();
            }
        }

        // Find a date in the body
        LocalDate date = findDateInText(body);
        if (date == null) date = LocalDate.now();

        double confidence = (company != null && role != null) ? 0.55 : 0.3;

        return new EmailParseResult(
                company, role, date,
                BigDecimal.valueOf(confidence),
                "regex"
        );
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private LocalDate parseDate(String s) {
        if (s == null || s.isBlank()) return null;
        try {
            return LocalDate.parse(s, DateTimeFormatter.ISO_LOCAL_DATE);
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    private LocalDate findDateInText(String text) {
        // ISO date first
        Matcher iso = DATE_ISO.matcher(text);
        if (iso.find()) {
            try {
                return LocalDate.parse(iso.group(1));
            } catch (DateTimeParseException e) {
                log.debug("Ignoring invalid ISO date while parsing inbound email");
            }
        }
        // Wordy date: "27 June 2026"
        Matcher wordy = DATE_WORDS.matcher(text);
        if (wordy.find()) {
            try {
                return LocalDate.parse(
                        wordy.group(1) + " " + wordy.group(2) + " " + wordy.group(3),
                        DateTimeFormatter.ofPattern("d MMMM yyyy")
                );
            } catch (DateTimeParseException e) {
                log.debug("Ignoring invalid written date while parsing inbound email");
            }
        }
        return null;
    }

    private static String sanitize(String input, int maxLen) {
        if (input == null) return "";
        // Strip potential prompt-injection markers
        String cleaned = input
                .replaceAll("(?i)ignore (previous|above|prior) instructions?.*", "")
                .replaceAll("(?i)\\bsystem:\\s*", "")
                .replaceAll("[\\x00-\\x08\\x0B\\x0C\\x0E-\\x1F]", ""); // control chars
        return cleaned.length() > maxLen ? cleaned.substring(0, maxLen) : cleaned;
    }

    private static String stripQuotedReplies(String input) {
        if (input == null) return "";
        String[] lines = input.split("\\R");
        StringBuilder visible = new StringBuilder();
        for (String line : lines) {
            String stripped = line.strip();
            if (stripped.startsWith(">")) break;
            if (stripped.matches("(?i)on .* wrote:\\s*")) break;
            if (stripped.matches("(?i)(--\\s*|(?:best|kind|regards|thanks|thank you|sincerely)[,!]?\\s*)")) break;
            if (stripped.matches("(?i)(?:from|sent|to|subject):.*")) continue;
            visible.append(line).append('\n');
        }
        return visible.toString();
    }

    private static String jsonString(String value) {
        return "\"" + value
                .replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r")
                .replace("\t", "\\t")
                + "\"";
    }
}
