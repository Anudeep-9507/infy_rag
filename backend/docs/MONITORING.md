# Monitoring & SLA Documentation (Phase 20)

This document provides details on the basic official monitoring and SLA endpoints implemented for PassportSahayak.

## Endpoints

All monitoring endpoints require the demo-role convention to be accessed. Valid roles are `OFFICIAL` and `ADMIN`. If accessed with `APPLICANT` or without a valid role, the system will return `HTTP 403 Forbidden`.

### 1. PV SLA Monitoring (FR-020)

**Endpoint:** `GET /monitoring/slas/pv`

Returns a simple deterministic SLA information based on existing Application records for Police Verification.

- **Calculation Rules:**
  - Considers all applications with status `POLICE_VERIFICATION_PENDING`.
  - Configured SLA threshold is **7 days**.
  - Elapsed time is calculated from the `submittedAt` timestamp to the current time.
  - If elapsed time > 7 days, it is counted as breached, otherwise it is within SLA.

**Example Request:**
```http
GET /monitoring/slas/pv
X-User-Role: OFFICIAL
```

**Example Response:**
```json
{
  "slaDays": 7,
  "totalApplications": 10,
  "withinSla": 7,
  "breached": 3
}
```

### 2. Appointment Slot Utilization (FR-022)

**Endpoint:** `GET /monitoring/capacity`
**Endpoint (Filtered):** `GET /monitoring/capacity?psk={pskCode}`

Calculates basic utilization of appointment slots.

- **Calculation Rules:**
  - Utilization is calculated as `(bookedCount / maxCapacity) * 100`.
  - Zero capacity is handled safely without division-by-zero errors (returns `0.0`).
  - Fetches all `AppointmentSlot` records or filters by `pskCode` if provided.

**Example Request:**
```http
GET /monitoring/capacity?psk=PSK-HYD-01
X-User-Role: ADMIN
```

**Example Response:**
```json
{
  "totalCapacity": 100,
  "booked": 72,
  "available": 28,
  "utilizationPercentage": 72.0
}
```

### 3. Queue Monitoring / Load (FR-023)

**Endpoint:** `GET /monitoring/queue`

Provides a simple current queue/load view grouped by PSK.

- **Calculation Rules:**
  - Queued appointments are defined as appointments with status `BOOKED` whose appointment date is greater than or equal to the current date (`appointmentDate >= LocalDate.now()`).

**Example Request:**
```http
GET /monitoring/queue
X-User-Role: OFFICIAL
```

**Example Response:**
```json
{
  "totalQueued": 12,
  "psks": [
    {
      "pskCode": "PSK-HYD-01",
      "queueCount": 7
    },
    {
      "pskCode": "PSK-HYD-02",
      "queueCount": 5
    }
  ]
}
```

### 4. Citizens Charter SLA (FR-025)

**Endpoint:** `GET /monitoring/slas/citizens-charter`

Returns basic SLA status for overall applications based on the Citizens Charter.

- **Calculation Rules:**
  - Considers all existing applications.
  - Configured SLA threshold is **30 days**.
  - Elapsed time is calculated from the `submittedAt` timestamp to the current time.

**Example Request:**
```http
GET /monitoring/slas/citizens-charter
X-User-Role: ADMIN
```

**Example Response:**
```json
{
  "slaDays": 30,
  "totalApplications": 20,
  "withinSla": 17,
  "breached": 3
}
```

## Security & Audit Behavior

- **Demo-Role Limitation:** This implementation uses a demo role validation via the `X-User-Role` HTTP header. It DOES NOT use JWT, Spring Security, or real authentication. This is for demonstration purposes only.
- **Audit Logging:** Every successful access to the monitoring endpoints creates a simple `AuditLog` entry (e.g., `VIEW_PV_SLA`, `VIEW_CAPACITY`, etc.) reusing the existing auditing infrastructure without logging unnecessary PII.

## Limitations

- This is a basic implementation suited for a capstone/demo environment.
- Does not include background monitoring workers, scheduled jobs, webSockets/SSE, predictive load balancing, complex analytics, or external real-time integrations.
