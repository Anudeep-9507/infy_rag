# RAG Chat API

This document describes the API endpoints exposed by the PassportSahayak RAG Chat system.

## Endpoints

### 1. Synchronous Chat
*   **Path**: `POST /ai/passport/chat/sync`
*   **Description**: Sends a query to the AI and blocks until the full response is generated and returned.
*   **Headers**:
    *   `X-User-Role` (Required): Defines the user's role for document access control (`APPLICANT`, `OFFICIAL`, `ADMIN`).
*   **Request Body** (`application/json`):
    ```json
    {
      "query": "What are the fees for a fresh passport?",
      "sessionId": "123e4567-e89b-12d3-a456-426614174000" // Optional, for conversational memory
    }
    ```
*   **Response Body** (`application/json`):
    ```json
    {
      "answer": "The fee for a fresh 36-page normal passport is Rs.1500/-.",
      "citations": [
        {
          "documentCode": "KB_03_Fees",
          "title": "Passport Fee Structure",
          "similarityScore": 0.89
        }
      ],
      "escalated": false,
      "sessionId": "123e4567-e89b-12d3-a456-426614174000"
    }
    ```

### 2. Asynchronous / Streaming Chat
*   **Path**: `POST /ai/passport/chat/async`
*   **Description**: Sends a query and returns a Server-Sent Events (SSE) stream, emitting the response word-by-word as it is generated.
*   **Headers**:
    *   `X-User-Role` (Required): `APPLICANT`, `OFFICIAL`, `ADMIN`.
*   **Request Body** (`application/json`): Same as Synchronous Chat.
*   **Response Headers**: `Content-Type: text/event-stream`
*   **Response Stream (SSE)**:
    ```text
    event: token
    data: The

    event: token
    data:  fee

    event: token
    data:  for...

    event: citations
    data: {"answer": "The fee...", "citations": [...], "escalated": false, "sessionId": "..."}

    event: complete
    data: 
    ```

## Authentication & Authorization

*   Authentication is out-of-scope for this project phase.
*   Authorization (Role-Based Access Control) is simulated via the `X-User-Role` HTTP header.
*   Only documents explicitly authorized for the specified role will be retrieved from the Vector Store.

## Error Handling

*   Empty queries return `400 Bad Request`.
*   Invalid `X-User-Role` headers return `400 Bad Request`.
*   System errors or LLM failures return standard fallback messages to the user ("An error occurred...") and mark the response as `escalated: true`.
