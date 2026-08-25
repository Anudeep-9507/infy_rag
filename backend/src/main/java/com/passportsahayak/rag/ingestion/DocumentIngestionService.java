package com.passportsahayak.rag.ingestion;

import com.passportsahayak.entity.KbDocument;
import com.passportsahayak.entity.KbDocumentStatus;
import com.passportsahayak.repository.KbDocumentRepository;
import com.passportsahayak.repository.AuditLogRepository;
import com.passportsahayak.entity.AuditLog;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import com.passportsahayak.rag.ingestion.chunking.ChunkMetadataEnricher;
import com.passportsahayak.rag.ingestion.chunking.DocumentChunker;
import org.springframework.ai.document.Document;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
public class DocumentIngestionService {

    private final PdfDocumentParser pdfDocumentParser;
    private final DocxDocumentParser docxDocumentParser;
    private final DocumentMetadataExtractor metadataExtractor;
    private final KbDocumentRepository kbDocumentRepository;
    private final ChunkMetadataEnricher chunkMetadataEnricher;
    private final DocumentChunker documentChunker;
    private final VectorStoreService vectorStoreService;
    private final AuditLogRepository auditLogRepository;

    @Autowired
    public DocumentIngestionService(PdfDocumentParser pdfDocumentParser, 
                                    DocxDocumentParser docxDocumentParser,
                                    DocumentMetadataExtractor metadataExtractor,
                                    KbDocumentRepository kbDocumentRepository,
                                    ChunkMetadataEnricher chunkMetadataEnricher,
                                    DocumentChunker documentChunker,
                                    VectorStoreService vectorStoreService,
                                    AuditLogRepository auditLogRepository) {
        this.pdfDocumentParser = pdfDocumentParser;
        this.docxDocumentParser = docxDocumentParser;
        this.metadataExtractor = metadataExtractor;
        this.kbDocumentRepository = kbDocumentRepository;
        this.chunkMetadataEnricher = chunkMetadataEnricher;
        this.documentChunker = documentChunker;
        this.vectorStoreService = vectorStoreService;
        this.auditLogRepository = auditLogRepository;
    }

    @Transactional
    public IngestionResult ingestDocument(MultipartFile file) {
        long startTime = System.currentTimeMillis();
        
        validateFile(file);
        
        IngestionResult result = new IngestionResult();
        result.setWarnings(new ArrayList<>());
        result.setFileName(file.getOriginalFilename());

        ParsedDocument parsedDocument;
        try {
            parsedDocument = getParser(file).parse(file);
        } catch (UnsupportedOperationException e) {
            throw new DocumentParsingException(e.getMessage());
        } catch (Exception e) {
            throw new DocumentParsingException("Failed to parse document: " + e.getMessage(), e);
        }

        result.setPagesExtracted(parsedDocument.getPages() != null ? parsedDocument.getPages().size() : 0);
        result.setCharactersExtracted(parsedDocument.getRawText() != null ? parsedDocument.getRawText().length() : 0);

        metadataExtractor.extractAndApplyMetadata(parsedDocument, result);
        
        validateMetadata(result);
        
        KbDocument savedDoc = registerOrUpdateDocument(result);
        
        // --- PHASE 4: Document Chunking and Metadata Enrichment ---
        // 1. Convert parsed pages to Spring AI Documents and enrich with base metadata
        List<Document> pageDocuments = chunkMetadataEnricher.enrichAndCreateDocuments(parsedDocument, result);
        
        // 2. Perform token-based chunking
        List<Document> splitChunks = documentChunker.chunk(pageDocuments);
        
        // 3. Assign deterministic 1-based chunkIndex to each final chunk
        List<Document> finalizedChunks = chunkMetadataEnricher.assignChunkIndices(splitChunks);
        
        result.setChunksCreated(finalizedChunks.size());
        
        // At this stage, finalizedChunks are kept in-memory. VectorStore persistence is Phase 5.
        // ------------------------------------------------------------
        
        // --- PHASE 6: Vector Persistence ---
        try {
            int vectorsStored = vectorStoreService.persist(finalizedChunks);
            result.setVectorsStored(vectorsStored);
            
            // Mark document as successfully ingested
            savedDoc.setStatus(KbDocumentStatus.ACTIVE);
            kbDocumentRepository.save(savedDoc);
            
        } catch (Exception e) {
            // If vector persistence fails, mark document as FAILED
            savedDoc.setStatus(KbDocumentStatus.FAILED);
            kbDocumentRepository.save(savedDoc);
            
            result.getWarnings().add("Vector persistence failed: " + e.getMessage());
            throw new DocumentParsingException("Ingestion failed during vector persistence: " + e.getMessage(), e);
        }
        
        result.setDocumentId(savedDoc.getId());
        result.setStatus(savedDoc.getStatus().name());
        result.setExtractionTimeMs(System.currentTimeMillis() - startTime);
        
        try {
            AuditLog auditLog = new AuditLog();
            auditLog.setAction("KB_INGEST");
            auditLog.setResource("KB_DOCUMENT");
            auditLog.setResourceId(savedDoc.getId().toString());
            auditLog.setDetails("documentCode=" + result.getDocumentCode() + ", version=" + result.getVersion());
            auditLogRepository.save(auditLog);
        } catch (Exception e) {
            result.getWarnings().add("Failed to write audit log: " + e.getMessage());
        }
        
        return result;
    }

    private void validateFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("File cannot be null or empty");
        }
        String fileName = file.getOriginalFilename();
        if (fileName == null || !(fileName.toLowerCase().endsWith(".pdf") || fileName.toLowerCase().endsWith(".docx"))) {
            throw new IllegalArgumentException("Only PDF and DOCX files are supported currently.");
        }
    }
    
    private DocumentParser getParser(MultipartFile file) {
        String fileName = file.getOriginalFilename();
        if (fileName != null) {
            if (fileName.toLowerCase().endsWith(".pdf")) {
                return pdfDocumentParser;
            } else if (fileName.toLowerCase().endsWith(".docx")) {
                return docxDocumentParser;
            }
        }
        throw new IllegalArgumentException("No parser available for file type.");
    }

    private void validateMetadata(IngestionResult result) {
        if (result.getDocumentCode() == null || result.getVersion() == null) {
            throw new DocumentParsingException("Required metadata (Document Code, Version) could not be extracted.");
        }
    }

    private KbDocument registerOrUpdateDocument(IngestionResult result) {
        Optional<KbDocument> existing = kbDocumentRepository.findByDocumentCodeAndVersion(result.getDocumentCode(), result.getVersion());
        
        if (existing.isPresent()) {
            throw new DocumentParsingException(
                String.format("Document with code '%s' and version '%s' already exists.", 
                result.getDocumentCode(), result.getVersion()));
        }

        KbDocument doc = new KbDocument();
        doc.setDocumentCode(result.getDocumentCode());
        doc.setTitle(result.getTitle() != null ? result.getTitle() : "Unknown Title");
        doc.setVersion(result.getVersion());
        doc.setDocumentType(result.getDocumentType());
        doc.setAudience(result.getAudience());
        doc.setClassification(result.getClassification());
        doc.setFileName(result.getFileName());
        doc.setStatus(KbDocumentStatus.DRAFT);
        
        try {
            if (result.getEffectiveDate() != null) {
                doc.setEffectiveDate(LocalDate.parse(result.getEffectiveDate()));
            }
        } catch (DateTimeParseException e) {
            result.getWarnings().add("Could not parse effective date: " + result.getEffectiveDate());
        }

        return kbDocumentRepository.save(doc);
    }
}
