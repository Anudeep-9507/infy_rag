# Appointment Management

Phase 19 introduces basic appointment management features conforming to FR-013, FR-014, and FR-024. These endpoints extend the original Phase 18 foundation.

## Reschedule Appointment (FR-013)

**Endpoint:** `PUT /appointments/{id}/reschedule`

Allows an applicant to change their appointment date/time. The service will verify that the new slot has capacity and that the appointment is in a valid state (e.g., `BOOKED`). It will atomicially decrement the capacity of the original slot and increment the capacity of the new slot.

**Request Body:**
```json
{
  "pskCode": "PSK-HYD-01",
  "appointmentDate": "2026-09-05",
  "startTime": "10:00",
  "endTime": "10:30"
}
```

**Response (200 OK):**
```json
{
  "message": "Appointment rescheduled successfully.",
  "status": "SUCCESS"
}
```

## Cancellation & Refund Policy (FR-014)

**Endpoint:** `DELETE /appointments/{id}`

Allows an applicant to cancel their appointment. If successful, the booked capacity of the appointment slot is restored.

**Response (200 OK):**
```json
{
  "bookingId": "c0a80121-7f8e-4a6f-b8c2-3e3c63e2a6f2",
  "status": "CANCELLED",
  "refundEligible": true,
  "refundPolicy": "Refund eligibility is subject to the applicable appointment cancellation policy.",
  "message": "Appointment cancelled successfully."
}
```

## Official Cancellation / No-Show (FR-024)

**Endpoint:** `PUT /appointments/{id}/status`

Intended for officials or admins to record a no-show or cancel an appointment administratively.

**Headers:**
`X-User-Role`: `OFFICIAL` or `ADMIN`

**Request Body:**
```json
{
  "status": "NO_SHOW"
}
```

**Response (200 OK):**
```json
{
  "message": "Appointment status updated successfully.",
  "status": "NO_SHOW"
}
```

## Slot Capacity Behavior
- Booking an appointment increases `bookedCount`.
- Cancelling an appointment decreases `bookedCount`.
- Rescheduling moves the capacity by decreasing the old slot's `bookedCount` and increasing the new slot's `bookedCount`.
- Marking as `NO_SHOW` currently does not restore the capacity, as the slot was technically consumed.

## Current Limitations
- Security is implemented via basic header checks (`X-User-Role`) as a demo. No JWT or robust RBAC is present.
- Refund and payment features are simulated with a static response payload; no actual payment gateway is integrated.
- Notifications (email/SMS) are not implemented.
