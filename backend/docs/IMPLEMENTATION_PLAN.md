# PassportSahayak AI Implementation Plan

## 1. Architecture
- **Backend:** Spring Boot 3.x with Java 21+ using a clean layered architecture.
- **RAG/AI Pipeline:** Dedicated separated domain (`com.passportsahayak.rag`) integrating with Azure OpenAI (gpt-4+) and text-embedding-3-small via Spring AI. Priority focus on correctness and testability.
- **Frontend:** Angular 16.x with compatible TypeScript and Angular Material. Professional, modern design avoiding excessive flair.
- **Database:** MariaDB 11.8+ with Vector similarity search extension.

## 2. Modules
- `com.passportsahayak.config`: Configuration classes.
- `com.passportsahayak.controller`: Standard APIs.
- `com.passportsahayak.dto`: Data transfer objects.
- `com.passportsahayak.entity`: JPA Entities.
- `com.passportsahayak.repository`: Spring Data JPA repositories.
- `com.passportsahayak.service`: Business logic interfaces.
- `com.passportsahayak.security`: JWT and RBAC.
- `com.passportsahayak.exception`: Global exception handling.
- `com.passportsahayak.audit`: Audit logging.
- `com.passportsahayak.pii`: PII Redaction Service.
- **RAG Architecture (`com.passportsahayak.rag`)**:
  - `.ingestion`: Document extraction, chunking, and persistence.
  - `.retrieval`: MariaDB vector search and filtering.
  - `.embedding`: Embedding generation.
  - `.prompt`: Prompt building and context construction.
  - `.citation`: Source metadata tracking.
  - `.chat`: Chat orchestration and LLM invocation.
  - `.evaluation`: RAG testing and validation.

## 3. Database Design
- **Users**: User credentials, Roles (`APPLICANT`, `OFFICIAL`, `ADMIN`).
- **Applications**: `id`, `arn`, `userId`, `category`, `status`, `createdAt`, `updatedAt`.
- **Appointments**: `id`, `applicationId`, `pskCenterId`, `slotId`, `status`.
- **PskCenter**: `id`, `name`, `location`, `capacity`.
- **Slot**: `id`, `centerId`, `date`, `time`, `isBooked`, `type` (NORMAL/TATKAL).
- **PoliceVerification**: `id`, `applicationId`, `status`, `assignedStation`.
- **Grievance**: `id`, `applicationId`, `userId`, `description`, `status`.
- **Escalation**: `id`, `category`, `reason`, `applicationId`, `createdBy`, `assignedTo`, `status`.
- **ChatSession**: `id` (UUID), `userId`, `startedAt`.
- **ChatMessage**: `id`, `sessionId`, `role`, `content`, `citations`, `timestamp`.
- **KbDocument**: `id`, `code`, `title`, `version`, `status`, `audience`, `createdAt`.
- **KbChunk**: Vector store representation with required metadata.

## 4. Entity Relationships
- `User` 1:N `Application`
- `Application` 1:N `Appointment` (Only one active/booked at a time)
- `Application` 1:1 `PoliceVerification`
- `PskCenter` 1:N `Slot`
- `Slot` 1:1 `Appointment`
- `User` 1:N `ChatSession`
- `ChatSession` 1:N `ChatMessage`
- `KbDocument` 1:N `KbChunk`

## 5. RAG Pipeline
User Query -> PII Redaction -> Query Transformation -> Embedding -> MariaDB Vector Search -> Similarity filtering (>= 0.5) -> Audience/role filtering -> Context Builder -> Prompt Builder -> Azure OpenAI -> Grounded Answer -> Citation Builder.

## 6. Implementation Phases (RAG-First Strategy)
- PHASE 1: Project/backend foundation
- PHASE 2: MariaDB database foundation
- PHASE 3: KB document model and ingestion
- PHASE 4: Document extraction and chunking
- PHASE 5: Embedding generation
- PHASE 6: MariaDB vector storage/retrieval
- PHASE 7: PII redaction
- PHASE 8: Query transformation
- PHASE 9: Context builder
- PHASE 10: Prompt builder
- PHASE 11: Azure OpenAI chat integration
- PHASE 12: Grounded response + citations
- PHASE 13: RAG evaluation and automated tests
- PHASE 14: JWT/RBAC/security
- PHASE 15: Application/status APIs
- PHASE 16: Appointment APIs
- PHASE 17: Official operational APIs
- PHASE 18: Angular application shell
- PHASE 19: Applicant UI
- PHASE 20: Official UI
- PHASE 21: Admin KB UI
- PHASE 22: Final integration/testing/documentation
