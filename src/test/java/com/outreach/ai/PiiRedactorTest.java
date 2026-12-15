package com.outreach.ai;

import com.outreach.ai.provider.PiiRedactor;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PiiRedactorTest {

    @Test
    void redactsPersonalIdentifiersButKeepsResumeContent() {
        String resume = """
                Jane Doe
                Email: jane.doe@example.com
                Phone: +91 98765 43210
                LinkedIn: https://linkedin.com/in/jane-doe
                Aadhar: 1234 5678 9012
                PAN: ABCDE1234F
                DOB: 12/08/2001
                Address: 42, 5th Main Road, Bengaluru
                Education: B.Tech Computer Science, CGPA 7.09
                Skills: Java, Spring Boot, PostgreSQL
                Projects: Built a 2026 admissions platform
                """;

        String redacted = PiiRedactor.redact(resume);

        assertFalse(redacted.contains("jane.doe@example.com"));
        assertFalse(redacted.contains("98765"));
        assertFalse(redacted.contains("linkedin.com/in/jane-doe"));
        assertFalse(redacted.contains("123456789012"));
        assertFalse(redacted.contains("ABCDE1234F"));
        assertTrue(redacted.contains("[EMAIL]"));
        assertTrue(redacted.contains("[PHONE]"));
        assertTrue(redacted.contains("[URL]"));
        assertTrue(redacted.contains("[AADHAAR]"));
        assertTrue(redacted.contains("[PAN]"));
        assertTrue(redacted.contains("[DOB]"));
        assertTrue(redacted.contains("[ADDRESS]"));
        assertTrue(redacted.contains("B.Tech Computer Science"));
        assertTrue(redacted.contains("Java, Spring Boot, PostgreSQL"));
        assertTrue(redacted.contains("2026"));
        assertTrue(redacted.contains("7.09"));
    }

    @Test
    void handlesInternationalAndIndianPhoneFormats() {
        String text = "+1-202-555-0143; +44 20 7946 0958; 9876543210";
        String redacted = PiiRedactor.redact(text);
        assertFalse(redacted.contains("202-555"));
        assertFalse(redacted.contains("9876543210"));
        assertTrue(redacted.contains("[PHONE]"));
    }

    @Test
    void doesNotRedactOrdinaryYearsOrCgpa() {
        String text = "Graduated in 2026 with a CGPA of 7.09.";
        assertTrue(PiiRedactor.redact(text).contains("2026"));
        assertTrue(PiiRedactor.redact(text).contains("7.09"));
    }

    @Test
    void redactsAddressesPinsAndPhoneVariants() {
        String text = """
                Address: 42 5th Main Road, Bengaluru 560001
                Mobile +91 98765 43210
                Landline 09876543210
                Alternate 98xxx xxxxx
                International +44 20 7946 0958
                Aadhaar 1234 5678 9012
                PAN ABCDE1234F
                DOB 12-08-2001
                DOB: August 12, 2001
                Footer jane@example.com
                """;
        String redacted = PiiRedactor.redact(text);
        assertFalse(redacted.contains("560001"));
        assertFalse(redacted.contains("98765"));
        assertFalse(redacted.contains("09876543210"));
        assertFalse(redacted.contains("jane@example.com"));
    }

    @Test
    void preservesNonPiiTechnicalValues() {
        String text = "CGPA 7.09, 2026, 85%, C++, Node.js 20, careers.google.com";
        String redacted = PiiRedactor.redact(text);
        assertTrue(redacted.contains("CGPA 7.09"));
        assertTrue(redacted.contains("2026"));
        assertTrue(redacted.contains("85%"));
        assertTrue(redacted.contains("C++"));
        assertTrue(redacted.contains("Node.js 20"));
        assertTrue(redacted.contains("careers.google.com"));
    }
}
