# Phase 8: PII Redaction Service

## 1. Purpose
The `PIIRedactionService` is a basic deterministic utility designed to redact Personally Identifiable Information (PII) from user queries or unstructured text before processing. Phase 8 implements PII redaction only. Integration with the RAG retrieval/query pipeline will occur in a later phase.

## 2. Supported PII Types
The component identifies and redacts the following 8 PII categories:
1. **ARN** (Application Reference Number)
2. **Passport Number**
3. **Aadhaar**
4. **PAN**
5. **Phone Number**
6. **Email Address**
7. **Address**
8. **Date of Birth**

## 3. Replacement Tokens
When PII is detected, the value is replaced with one of the following deterministic tokens:
- `[ARN-REDACTED]`
- `[PASSPORT-REDACTED]`
- `[AADHAAR-REDACTED]`
- `[PAN-REDACTED]`
- `[PHONE-REDACTED]`
- `[EMAIL-REDACTED]`
- `[ADDRESS-REDACTED]`
- `[DOB-REDACTED]`

## 4. Basic Detection Approach
Detection uses straightforward regular expressions applied in a deterministic order to ensure consistent handling of overlaps. 
- Complex NLP/NER or machine learning models are explicitly avoided in this phase.
- Multiple occurrences of the same or different PII types within a single text block are fully supported.
- Pre-existing redacted tokens are preserved without being double-redacted.

## 5. Address Limitation
Because of the variance in free-form addresses, the service relies on explicit labels like `Address:`, `ADDRESS:`, or `address:`.
The associated address value up to the end of the line (or next major break) is redacted.
Advanced semantic address recognition is out-of-scope for this deterministic implementation phase.

## 6. Idempotency
The redaction process is idempotent. Calling the `redact()` method on already redacted text will yield the same text without incrementing the redaction count or detecting false positives.

## 7. Security Behavior
- **No Logging**: The original user queries and matched PII values are never logged by the service.
- **In-Memory**: All detection and string replacement occurs locally in-memory.
- **Data Protection**: The original PII is not included in the returned `PIIRedactionResult` payload.
- **No External Calls**: The service functions entirely without relying on external APIs, LLMs, or databases.

## 8. Testing
The service is verified by `PIIRedactionServiceTest` which validates:
- Standard formats for all 8 PII categories.
- Overlap handling and multiple occurrences.
- Empty or null inputs.
- False positive resistance.
- Complete idempotency of text mutation.
