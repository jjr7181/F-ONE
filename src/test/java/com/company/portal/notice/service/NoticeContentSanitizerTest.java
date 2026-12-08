package com.company.portal.notice.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class NoticeContentSanitizerTest {

    private final NoticeContentSanitizer sanitizer = new NoticeContentSanitizer();

    @Test
    void stripsScriptTagsAndEventHandlers() {
        String malicious = "<p onclick=\"alert(1)\">hello</p><script>alert('xss')</script>";

        String sanitized = sanitizer.sanitize(malicious);

        assertFalse(sanitized.contains("<script"));
        assertFalse(sanitized.contains("onclick"));
        assertTrue(sanitized.contains("hello"));
    }

    @Test
    void stripsJavascriptUrls() {
        String malicious = "<a href=\"javascript:alert(1)\">click</a>";

        String sanitized = sanitizer.sanitize(malicious);

        assertFalse(sanitized.contains("javascript:"));
    }

    @Test
    void keepsAllowedFormattingAndTableMarkup() {
        String html = "<p><strong>bold</strong> <span style=\"color:#ff0000;font-size:18px\">red</span></p>"
                + "<table><tbody><tr><td>cell</td></tr></tbody></table>";

        String sanitized = sanitizer.sanitize(html);

        assertTrue(sanitized.contains("<strong>bold</strong>"));
        assertTrue(sanitized.contains("color:#ff0000"));
        assertTrue(sanitized.contains("font-size:18px"));
        assertTrue(sanitized.contains("<table>"));
        assertTrue(sanitized.contains("<td>cell</td>"));
    }

    @Test
    void handlesNullInput() {
        assertEquals(null, sanitizer.sanitize(null));
    }

    @Test
    void keepsEmptyParagraphsUsedAsBlankLines() {
        String sanitized = sanitizer.sanitize("<p>a</p><p></p><p>b</p>");

        assertTrue(sanitized.contains("<p></p>"));
    }
}
