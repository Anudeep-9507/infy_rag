# KB Document Ingestion

This document describes the Phase 3 ingestion process for Knowledge Base documents.

## Supported File Types
- **PDF**: Supported via Spring AI's `PagePdfDocumentReader`.
- **DOCX**: Supported via Spring AI's `TikaDocumentReader`.

## Parser Architecture
- **DocumentParser**: Interface defining the entry point for parsing.
- **PdfDocumentParser**: Standard parser for PDFs using `PagePdfDocumentReader`. Extracts text while preserving page boundaries.
- **DocxDocumentParser**: Parser for DOCX using `TikaDocumentReader`.
- **ParsedDocument**: DTO holding the raw text and pages representation of the file.

## Metadata Extraction
The `DocumentMetadataExtractor` uses regex to locate standardized metadata headers embedded within the first 2000 characters of the document.
Expected format in documents:
- `Document Code: KB-PASS-XXX`
- `Version: vX.X`
- `Title: ...`
- `Document Type: POLICY`
- `Audience: APPLICANT|OFFICIAL|ADMIN`
- `Classification: PUBLIC|INTERNAL`
- `Effective Date: YYYY-MM-DD`

*Note*: The extractor gracefully handles missing optional metadata by logging warnings in the `IngestionResult` without failing the ingestion process. `Document Code` and `Version` are mandatory.

## Document Ingestion Pipeline
The document ingestion process follows these steps:
1. **Parser**: Extracts raw text and page-wise text.
2. **Metadata**: Extracts document-level metadata (Code, Version, Title, etc.).
3. **Registration**: Registers the `KbDocument` in MariaDB with status `DRAFT`.
4. **Chunking**: Splits the document into chunks preserving page metadata and enriching with standard metadata keys.

*Note on Phase 4*: Vector embeddings and insertion into the Vector Store are deferred to Phase 5. Phase 4 concludes by generating in-memory chunks.

## API Endpoint
`POST /kb/ingest`
- **Content-Type**: `multipart/form-data`
- **Parameter**: `file` (the PDF or DOCX file)
- **Response (Success)**: `HTTP 201 Created`
  ```json
  {
    "documentId": "UUID",
    "chunks_created": 123,
    "ingestion_time_ms": 456,
    "metadata": {
      "documentCode": "KB-PASS-001",
      "title": "Passport Types, Categories & Eligibility",
      "version": "v1.0",
      "documentType": "POLICY",
      "audience": "APPLICANT",
      "classification": "PUBLIC",
      "effectiveDate": "2024-01-01"
    }
  }
  ```
- **Response (Error)**: `HTTP 400 Bad Request` or `HTTP 422 Unprocessable Entity` with error JSON.
- **Audit Logging**: A successful ingestion will create an `AuditLog` entry with action `KB_INGEST` and resource `KB_DOCUMENT` without persisting raw PII.

## Limitations
- **No Vectorization**: This phase purely handles the relational `KbDocument` representation and text extraction. **Chunking, Embeddings, and Vector Store insertions are completely excluded and will be implemented in Phase 4 & 5.**
