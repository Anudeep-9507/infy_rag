# SRS Discrepancies and Notes

## Functional Requirements Count
The SRS introductory text in section 3 states:
> "The system exposes exactly 32 functional requirements..."

However, the numbered requirements in the document run from FR-001 through FR-030.
Upon analysis, requirements FR-016 through FR-019 are repeated verbatim:
- FR-016 (End-to-end passport processing workflow guidance) is listed twice.
- FR-017 (Category-wise document and annexure verification support) is listed twice.
- FR-018 (PV classification guidance) is listed twice.
- FR-019 (CCTNS dispatch and tracking workflow guidance) is listed twice.

There is also a jump from FR-028 to FR-016 (the repeated block), followed by FR-029 and FR-030.

**Resolution:**
As explicitly instructed by the project objective, I will NOT invent FR-031 or FR-032. I will implement the unique explicitly defined FR-001 through FR-030 requirements. The count of "32" in the SRS text is a typo resulting from the four duplicate entries.

## Database Relationships Correction
The initial assumption of a 1:1 relationship between `Application` and `Appointment` has been corrected to `1:N`.
This is required because an applicant may have an appointment history (including rescheduled or cancelled appointments). The system will enforce a business rule that only one appointment can be ACTIVE or BOOKED for a given application at any one time.
