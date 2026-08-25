package com.passportsahayak.pii;

import org.junit.jupiter.api.Test;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

public class PIIRedactionServiceTest {

    private final PIIRedactionService service = new PIIRedactionService();

    @Test
    public void testArnDetection() {
        String input = "My ARN is 22-1004567890 and another is FILE12345678901";
        PIIRedactionResult result = service.redact(input);
        assertEquals("My ARN is [ARN-REDACTED] and another is [ARN-REDACTED]", result.getRedactedText());
        assertTrue(result.getDetectedTypes().contains(PIIType.ARN));
        assertEquals(2, result.getRedactionCount());
        assertFalse(result.getRedactedText().contains("22-1004567890"));
    }

    @Test
    public void testPassportDetection() {
        String input = "Passport number A1234567 is valid.";
        PIIRedactionResult result = service.redact(input);
        assertEquals("Passport number [PASSPORT-REDACTED] is valid.", result.getRedactedText());
        assertTrue(result.getDetectedTypes().contains(PIIType.PASSPORT));
    }

    @Test
    public void testAadhaarDetection() {
        String input = "Aadhaar: 1234 5678 9012 or 987654321098";
        PIIRedactionResult result = service.redact(input);
        assertEquals("Aadhaar: [AADHAAR-REDACTED] or [AADHAAR-REDACTED]", result.getRedactedText());
        assertTrue(result.getDetectedTypes().contains(PIIType.AADHAAR));
    }

    @Test
    public void testPanDetection() {
        String input = "My PAN is ABCDE1234F.";
        PIIRedactionResult result = service.redact(input);
        assertEquals("My PAN is [PAN-REDACTED].", result.getRedactedText());
        assertTrue(result.getDetectedTypes().contains(PIIType.PAN));
    }

    @Test
    public void testPhoneDetection() {
        String input = "Call 9876543210 or +919123456780";
        PIIRedactionResult result = service.redact(input);
        assertEquals("Call [PHONE-REDACTED] or [PHONE-REDACTED]", result.getRedactedText());
        assertTrue(result.getDetectedTypes().contains(PIIType.PHONE));
    }

    @Test
    public void testEmailDetection() {
        String input = "Email me at test@example.com.";
        PIIRedactionResult result = service.redact(input);
        assertEquals("Email me at [EMAIL-REDACTED].", result.getRedactedText());
        assertTrue(result.getDetectedTypes().contains(PIIType.EMAIL));
    }

    @Test
    public void testDobDetection() {
        String input = "DOB: 15/08/1947 or 26-01-1950";
        PIIRedactionResult result = service.redact(input);
        assertEquals("DOB: [DOB-REDACTED] or [DOB-REDACTED]", result.getRedactedText());
        assertTrue(result.getDetectedTypes().contains(PIIType.DOB));
    }

    @Test
    public void testAddressDetection() {
        String input = "Address: 123 Main St, New Delhi, 110001\nNext line.";
        PIIRedactionResult result = service.redact(input);
        assertEquals("Address: [ADDRESS-REDACTED]\nNext line.", result.getRedactedText());
        assertTrue(result.getDetectedTypes().contains(PIIType.ADDRESS));
    }
    
    @Test
    public void testAddressEmptyOrMissing() {
        String input = "Address: \nAnother line";
        PIIRedactionResult result = service.redact(input);
        assertEquals("Address: \nAnother line", result.getRedactedText());
        assertFalse(result.getDetectedTypes().contains(PIIType.ADDRESS));
    }

    @Test
    public void testMultipleOccurrencesAndTypes() {
        String input = "Application ARN 22-1234567890, PAN ABCDE1234F, email user@example.com, phone 9876543210";
        PIIRedactionResult result = service.redact(input);
        
        assertEquals("Application ARN [ARN-REDACTED], PAN [PAN-REDACTED], email [EMAIL-REDACTED], phone [PHONE-REDACTED]", result.getRedactedText());
        
        Set<PIIType> types = result.getDetectedTypes();
        assertTrue(types.contains(PIIType.ARN));
        assertTrue(types.contains(PIIType.PAN));
        assertTrue(types.contains(PIIType.EMAIL));
        assertTrue(types.contains(PIIType.PHONE));
        assertEquals(4, result.getRedactionCount());
    }

    @Test
    public void testEmptyAndNullInput() {
        PIIRedactionResult nullResult = service.redact(null);
        assertEquals("", nullResult.getRedactedText());
        assertTrue(nullResult.getDetectedTypes().isEmpty());

        PIIRedactionResult emptyResult = service.redact("   ");
        assertEquals("   ", emptyResult.getRedactedText());
        assertTrue(emptyResult.getDetectedTypes().isEmpty());
    }

    @Test
    public void testIdempotency() {
        String input = "Email test@example.com, Phone 9876543210, Address: 123 Main St";
        PIIRedactionResult firstPass = service.redact(input);
        
        assertEquals("Email [EMAIL-REDACTED], Phone [PHONE-REDACTED], Address: [ADDRESS-REDACTED]", firstPass.getRedactedText());
        
        PIIRedactionResult secondPass = service.redact(firstPass.getRedactedText());
        assertEquals(firstPass.getRedactedText(), secondPass.getRedactedText());
        // Second pass should not detect any new PII
        assertTrue(secondPass.getDetectedTypes().isEmpty());
        assertEquals(0, secondPass.getRedactionCount());
    }

    @Test
    public void testFalsePositives() {
        // Just some numbers that shouldn't be redacted as phone or aadhaar
        String input = "Order 123, price 500, version 1.0.0, year 2025";
        PIIRedactionResult result = service.redact(input);
        assertEquals(input, result.getRedactedText());
        assertTrue(result.getDetectedTypes().isEmpty());
    }
}
