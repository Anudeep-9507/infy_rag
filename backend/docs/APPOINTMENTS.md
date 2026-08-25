# Appointment Booking Subsystem (Phase 18)

This document describes the basic appointment slot retrieval and booking functionality (FR-009, FR-010, FR-011, FR-012).

## Scope & Limitations
- **Basic and Deterministic:** This is a minimal, determinist implementation without complex scheduling algorithms.
- **No Real Authentication:** The system relies on basic request parameters, skipping full Spring Security or JWT implementations for now.
- **No Payment Gateways:** Does not simulate external payment processing.
- **No External Integrations:** PSK integrations are mocked at the database level.
- **Capacity Only:** A slot is available simply if `bookedCount < maxCapacity`.
- **No Rescheduling/Cancellation:** Out of scope for this phase.

---

## Endpoints

### 1. Retrieve Available Appointment Slots (FR-009)
Retrieves available slots for a given Passport Seva Kendra (PSK) and Date. A slot is returned only if its `bookedCount` is strictly less than its `maxCapacity`.

- **URL:** `GET /appointments/slots?psk={psk}&date={date}`
- **Parameters:**
  - `psk` (String): The PSK Code (e.g., "PSK-HYD-01").
  - `date` (String): ISO date format (e.g., "2026-09-01").

**Example Response:**
```json
[
  {
    "id": "e0e37bc6-5d66-4122-b5e0-1c09477eb0c8",
    "pskCode": "PSK-HYD-01",
    "appointmentDate": "2026-09-01",
    "startTime": "10:00:00",
    "endTime": "10:30:00",
    "maxCapacity": 10,
    "bookedCount": 5
  }
]
```

### 2. Book Fresh Passport Appointment (FR-010)
Books an appointment slot for a "FRESH" passport application. Increments the `bookedCount` for the slot and generates an acknowledgement.

- **URL:** `POST /appointments/fresh/book`
- **Body:**
```json
{
  "slotId": "e0e37bc6-5d66-4122-b5e0-1c09477eb0c8",
  "arn": "ARN123456789"
}
```

**Example Response (FR-012 - Acknowledgement):**
```json
{
  "bookingId": "a1b2c3d4-e5f6-7a8b-9c0d-1e2f3a4b5c6d",
  "appointmentType": "FRESH",
  "pskCode": "PSK-HYD-01",
  "appointmentDate": "2026-09-01",
  "startTime": "10:00:00",
  "endTime": "10:30:00",
  "status": "BOOKED",
  "message": "Appointment booked successfully."
}
```

### 3. Book Renewal/Reissue Appointment (FR-011)
Books an appointment slot for a "RENEWAL" passport application. Functionally identical to Fresh booking.

- **URL:** `POST /appointments/renewal/book`
- **Body:**
```json
{
  "slotId": "e0e37bc6-5d66-4122-b5e0-1c09477eb0c8",
  "arn": "ARN987654321"
}
```

**Example Response (FR-012 - Acknowledgement):**
```json
{
  "bookingId": "f1e2d3c4-b5a6-9a8b-7c6d-5e4f3a2b1c0d",
  "appointmentType": "RENEWAL",
  "pskCode": "PSK-HYD-01",
  "appointmentDate": "2026-09-01",
  "startTime": "10:30:00",
  "endTime": "11:00:00",
  "status": "BOOKED",
  "message": "Appointment booked successfully."
}
```

---

## Audit Logging
Successful bookings are automatically audited. The action `APPOINTMENT_BOOKED` is recorded in the `audit_logs` table, along with the Booking ID as the Resource ID, and a detail string noting the PSK Code, date, and appointment type. Personally Identifiable Information (PII) is NOT logged.
