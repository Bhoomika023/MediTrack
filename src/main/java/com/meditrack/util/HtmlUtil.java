package com.meditrack.util;

/**
 * HtmlUtil provides safe text escaping to prevent Cross-Site Scripting (XSS).
 */
public class HtmlUtil {

    /**
     * Escapes standard HTML special characters.
     *
     * @param input Raw user string
     * @return Sanitized HTML-safe string, or default "Not provided" if null/empty
     */
    public static String escape(String input) {
        if (input == null || input.trim().isEmpty()) {
            return "Not provided";
        }
        return input.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#x27;");
    }

    /**
     * Escapes raw user text and preserves user line breaks by converting newlines to &lt;br&gt;.
     *
     * @param input Multiline user input
     * @return Sanitized HTML with preserved line breaks
     */
    public static String escapeWithLineBreaks(String input) {
        if (input == null || input.trim().isEmpty()) {
            return "<span class=\"text-muted\">None reported / Not provided</span>";
        }
        String sanitized = input.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#x27;");
        return sanitized.replace("\r\n", "<br>").replace("\n", "<br>");
    }

    /**
     * Helper to return value or empty string for HTML form value attributes.
     */
    public static String formValue(String input) {
        if (input == null) {
            return "";
        }
        return input.replace("&", "&amp;")
                .replace("\"", "&quot;")
                .replace("<", "&lt;")
                .replace(">", "&gt;");
    }
}
