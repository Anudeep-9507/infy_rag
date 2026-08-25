package com.passportsahayak.pii;

import org.springframework.stereotype.Service;

import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class PIIRedactionService {

    private static final Map<PIIType, Pattern> PII_PATTERNS = new LinkedHashMap<>();

    static {
        // Order of patterns matters for deterministic overlap handling.
        
        // Email: standard format
        PII_PATTERNS.put(PIIType.EMAIL, Pattern.compile("\\b[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}\\b"));
        
        // Aadhaar: 12 digits optionally separated by space or hyphen, not preceded by +
        PII_PATTERNS.put(PIIType.AADHAAR, Pattern.compile("(?<!\\+)\\b\\d{4}[\\s-]?\\d{4}[\\s-]?\\d{4}\\b"));
        
        // PAN: 5 letters, 4 digits, 1 letter
        PII_PATTERNS.put(PIIType.PAN, Pattern.compile("\\b[A-Z]{5}[0-9]{4}[A-Z]\\b", Pattern.CASE_INSENSITIVE));
        
        // ARN: Usually 12-15 characters. File number format [A-Z]{2,4}[0-9]{9,11} or ARN DD-DDDDDDDDDD
        PII_PATTERNS.put(PIIType.ARN, Pattern.compile("\\b([A-Z]{2,4}[0-9]{9,11}|\\d{2}-\\d{10})\\b", Pattern.CASE_INSENSITIVE));
        
        // Passport Number: 1 letter, followed by 7 digits
        PII_PATTERNS.put(PIIType.PASSPORT, Pattern.compile("\\b[A-Z][0-9]{7}\\b", Pattern.CASE_INSENSITIVE));
        
        // Phone: 10 digits optionally prefixed with +91 or 91
        PII_PATTERNS.put(PIIType.PHONE, Pattern.compile("(?<!\\d)(?:\\+91[-.\\s]?|91[-.\\s]?)?[6-9]\\d{9}\\b"));
        
        // DOB: DD/MM/YYYY, DD-MM-YYYY, DD.MM.YYYY
        PII_PATTERNS.put(PIIType.DOB, Pattern.compile("\\b\\d{2}[/.-]\\d{2}[/.-]\\d{4}\\b"));
        
        // Address: Basic deterministic address matching after labels.
        // It matches up to the end of the line, but avoids matching already redacted labels.
        PII_PATTERNS.put(PIIType.ADDRESS, Pattern.compile("(?i)\\b(address[ \\t]*:[ \\t]*)(?!\\[)([^\\[\\]\\n]+)"));
    }

    public PIIRedactionResult redact(String input) {
        if (input == null || input.trim().isEmpty()) {
            return new PIIRedactionResult(input == null ? "" : input, EnumSet.noneOf(PIIType.class), 0);
        }

        String redactedText = input;
        Set<PIIType> detectedTypes = EnumSet.noneOf(PIIType.class);
        int redactionCount = 0;

        for (Map.Entry<PIIType, Pattern> entry : PII_PATTERNS.entrySet()) {
            PIIType type = entry.getKey();
            Pattern pattern = entry.getValue();
            Matcher matcher = pattern.matcher(redactedText);

            StringBuffer sb = new StringBuffer();
            
            while (matcher.find()) {
                if (type == PIIType.ADDRESS) {
                    String addressValue = matcher.group(2);
                    if (addressValue == null || addressValue.trim().isEmpty()) {
                        matcher.appendReplacement(sb, Matcher.quoteReplacement(matcher.group()));
                        continue;
                    }
                    String replacement = matcher.group(1) + "[" + type.name() + "-REDACTED]";
                    matcher.appendReplacement(sb, Matcher.quoteReplacement(replacement));
                } else {
                    String replacement = "[" + type.name() + "-REDACTED]";
                    matcher.appendReplacement(sb, Matcher.quoteReplacement(replacement));
                }
                detectedTypes.add(type);
                redactionCount++;
            }
            matcher.appendTail(sb);
            redactedText = sb.toString();
        }

        return new PIIRedactionResult(redactedText, detectedTypes, redactionCount);
    }
}
