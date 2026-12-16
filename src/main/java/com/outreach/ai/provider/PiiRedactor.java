package com.outreach.ai.provider;

import java.util.regex.Pattern;

/**
 * Best-effort PII redaction for text sent to external resume-analysis providers.
 * It deliberately leaves skills, education, projects and experience text unchanged.
 */
public final class PiiRedactor {

    private static final Pattern EMAIL = Pattern.compile(
            "(?i)\\b[A-Z0-9._%+-]+@[A-Z0-9.-]+\\.[A-Z]{2,}\\b");
    private static final Pattern INDIAN_PHONE = Pattern.compile(
            "(?<!\\d)(?:\\+91[-\\s]?|91[-\\s]?|0)?[6-9]\\d{9}(?!\\d)");
    private static final Pattern INTERNATIONAL_PHONE = Pattern.compile(
            "(?<!\\w)\\+(?:[1-9]\\d{0,2})(?:[-().\\s]?\\d){6,14}\\b");
    private static final Pattern PERSONAL_URL = Pattern.compile(
            "(?i)https?://(?:www\\.)?(?:linkedin\\.com/in|github\\.com)/[^\\s,)]+");
    private static final Pattern AADHAAR = Pattern.compile(
            "(?<!\\d)(?:\\d{4}[-\\s]?){2}\\d{4}(?!\\d)");
    private static final Pattern PAN = Pattern.compile(
            "(?i)\\b[A-Z]{5}\\d{4}[A-Z]\\b");
    private static final Pattern DOB = Pattern.compile(
            "(?i)\\b(?:date\\s+of\\s+birth|dob|birth\\s*date)\\s*[:=]?\\s*" +
            "(?:\\d{1,2}[/-]\\d{1,2}[/-]\\d{2,4}|\\d{4}[/-]\\d{1,2}[/-]\\d{1,2})\\b");
    private static final Pattern ADDRESS = Pattern.compile(
            "(?im)\\b(?:address|address:|residence|residing at)\\s*[:=-]?\\s*" +
            "[^\\n]{0,180}", Pattern.CASE_INSENSITIVE);
    private static final Pattern STREET_ADDRESS = Pattern.compile(
            "(?im)\\b(?:flat|house|h\\.?\\s*no\\.?|plot|sector|road|street|lane|nagar|colony|society)\\b[^\\n]{0,160}",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern PINCODE = Pattern.compile(
            "(?<!\\d)\\b(?:[1-9]\\d{5})\\b(?!\\d)");

    private PiiRedactor() {}

    public static String redact(String text) {
        if (text == null || text.isBlank()) {
            return "";
        }

        String result = text;
        result = EMAIL.matcher(result).replaceAll("[EMAIL]");
        result = INTERNATIONAL_PHONE.matcher(result).replaceAll("[PHONE]");
        result = INDIAN_PHONE.matcher(result).replaceAll("[PHONE]");
        result = PERSONAL_URL.matcher(result).replaceAll("[URL]");
        result = AADHAAR.matcher(result).replaceAll("[AADHAAR]");
        result = PAN.matcher(result).replaceAll("[PAN]");
        result = DOB.matcher(result).replaceAll("[DOB]");
        result = ADDRESS.matcher(result).replaceAll("[ADDRESS]");
        result = STREET_ADDRESS.matcher(result).replaceAll("[ADDRESS]");
        result = PINCODE.matcher(result).replaceAll("[PIN]");
        return result;
    }

}
