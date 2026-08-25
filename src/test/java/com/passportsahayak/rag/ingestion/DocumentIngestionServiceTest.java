package com.passportsahayak.rag.ingestion;

import com.passportsahayak.entity.KbDocument;
import com.passportsahayak.repository.KbDocumentRepository;
import com.passportsahayak.repository.AuditLogRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;

import com.passportsahayak.rag.ingestion.chunking.ChunkMetadataEnricher;
import com.passportsahayak.rag.ingestion.chunking.DocumentChunker;
import org.springframework.ai.document.Document;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class DocumentIngestionServiceTest {

    @Mock
    private PdfDocumentParser pdfDocumentParser;
    
    @Mock
    private DocxDocumentParser docxDocumentParser;
    
    @Mock
    private KbDocumentRepository kbDocumentRepository;
    
    @Mock
    private ChunkMetadataEnricher chunkMetadataEnricher;
    
    @Mock
    private DocumentChunker documentChunker;
    
    @Mock
    private VectorStoreService vectorStoreService;
    
    @Mock
    private AuditLogRepository auditLogRepository;
    
    private DocumentMetadataExtractor metadataExtractor;
    private DocumentIngestionService ingestionService;

    @BeforeEach
    public void setup() {
        metadataExtractor = new DocumentMetadataExtractor();
        ingestionService = new DocumentIngestionService(
            pdfDocumentParser, 
            docxDocumentParser, 
            metadataExtractor, 
            kbDocumentRepository,
            chunkMetadataEnricher,
            documentChunker,
            vectorStoreService,
            auditLogRepository
        );
    }

    @Test
    public void testMetadataExtraction() {
        String rawText = "Document Code: KB-PASS-001\n" +
                         "Version: v1.0\n" +
                         "Title: Passport Guidelines\n" +
                         "Document Type: POLICY\n" +
                         "Audience: APPLICANT\n" +
                         "Classification: PUBLIC\n" +
                         "Effective Date: 2024-01-01";
                         
        ParsedDocument parsedDoc = new ParsedDocument("test.pdf", "pdf", new HashMap<>(), rawText);
        IngestionResult result = new IngestionResult();
        
        metadataExtractor.extractAndApplyMetadata(parsedDoc, result);
        
        assertThat(result.getDocumentCode()).isEqualTo("KB-PASS-001");
        assertThat(result.getVersion()).isEqualTo("v1.0");
        assertThat(result.getTitle()).isEqualTo("Passport Guidelines");
        assertThat(result.getDocumentType()).isEqualTo("POLICY");
        assertThat(result.getAudience()).isEqualTo("APPLICANT");
        assertThat(result.getClassification()).isEqualTo("PUBLIC");
        assertThat(result.getEffectiveDate()).isEqualTo("2024-01-01");
    }

    @Test
    public void testSuccessfulIngestionWorkflow() {
        MockMultipartFile file = new MockMultipartFile("file", "test.pdf", "application/pdf", "dummy content".getBytes());
        
        String rawText = "Document Code: KB-PASS-002\nVersion: v2.0\nTitle: Doc 2";
        ParsedDocument parsedDoc = new ParsedDocument("test.pdf", "pdf", new HashMap<>(), rawText);
        
        when(pdfDocumentParser.parse(any())).thenReturn(parsedDoc);
        when(kbDocumentRepository.findByDocumentCodeAndVersion("KB-PASS-002", "v2.0")).thenReturn(Optional.empty());
        
        KbDocument savedDoc = new KbDocument();
        savedDoc.setId(UUID.randomUUID());
        savedDoc.setDocumentCode("KB-PASS-002");
        savedDoc.setVersion("v2.0");
        savedDoc.setFileName("test.pdf");
        savedDoc.setStatus(com.passportsahayak.entity.KbDocumentStatus.DRAFT);
        when(kbDocumentRepository.save(any(KbDocument.class))).thenReturn(savedDoc);
        
        List<Document> mockDocs = new ArrayList<>();
        mockDocs.add(new Document("test content"));
        when(chunkMetadataEnricher.enrichAndCreateDocuments(any(), any())).thenReturn(mockDocs);
        when(documentChunker.chunk(any())).thenReturn(mockDocs);
        when(chunkMetadataEnricher.assignChunkIndices(any())).thenReturn(mockDocs);
        when(vectorStoreService.persist(mockDocs)).thenReturn(1);
        
        IngestionResult result = ingestionService.ingestDocument(file);
        
        assertThat(result).isNotNull();
        assertThat(result.getDocumentCode()).isEqualTo("KB-PASS-002");
        assertThat(result.getDocumentId()).isEqualTo(savedDoc.getId());
        assertThat(result.getVectorsStored()).isEqualTo(1);
        assertThat(savedDoc.getStatus()).isEqualTo(com.passportsahayak.entity.KbDocumentStatus.ACTIVE);
        
        ArgumentCaptor<KbDocument> captor = ArgumentCaptor.forClass(KbDocument.class);
        verify(kbDocumentRepository, times(2)).save(captor.capture());
        
        // The last captured value should be the one with ACTIVE status
        KbDocument captured = captor.getValue();
        assertThat(captured.getDocumentCode()).isEqualTo("KB-PASS-002");
        assertThat(captured.getVersion()).isEqualTo("v2.0");
        assertThat(captured.getFileName()).isEqualTo("test.pdf");
    }

    @Test
    public void testDuplicateVersionRejection() {
        MockMultipartFile file = new MockMultipartFile("file", "test.pdf", "application/pdf", "dummy content".getBytes());
        String rawText = "Document Code: KB-PASS-003\nVersion: v1.0";
        ParsedDocument parsedDoc = new ParsedDocument("test.pdf", "pdf", new HashMap<>(), rawText);
        
        when(pdfDocumentParser.parse(any())).thenReturn(parsedDoc);
        when(kbDocumentRepository.findByDocumentCodeAndVersion("KB-PASS-003", "v1.0")).thenReturn(Optional.of(new KbDocument()));
        
        DocumentParsingException exception = assertThrows(DocumentParsingException.class, () -> {
            ingestionService.ingestDocument(file);
        });
        
        assertThat(exception.getMessage()).contains("already exists");
        verify(kbDocumentRepository, never()).save(any());
    }

    @Test
    public void testMissingRequiredMetadataRejection() {
        MockMultipartFile file = new MockMultipartFile("file", "test.pdf", "application/pdf", "dummy content".getBytes());
        String rawText = "Title: Doc with missing code";
        ParsedDocument parsedDoc = new ParsedDocument("test.pdf", "pdf", new HashMap<>(), rawText);
        
        when(pdfDocumentParser.parse(any())).thenReturn(parsedDoc);
        
        DocumentParsingException exception = assertThrows(DocumentParsingException.class, () -> {
            ingestionService.ingestDocument(file);
        });
        
        assertThat(exception.getMessage()).contains("Required metadata");
        verify(kbDocumentRepository, never()).save(any());
    }
    
    @Test
    public void testUnsupportedFileTypeRejection() {
        MockMultipartFile file = new MockMultipartFile("file", "test.txt", "text/plain", "dummy".getBytes());
        
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> {
            ingestionService.ingestDocument(file);
        });
        
        assertThat(exception.getMessage()).contains("Only PDF and DOCX files are supported");
    }

    @Test
    public void testVectorStoreFailureMarksDocumentAsFailed() {
        MockMultipartFile file = new MockMultipartFile("file", "test.pdf", "application/pdf", "dummy content".getBytes());
        
        String rawText = "Document Code: KB-PASS-004\nVersion: v1.0\nTitle: Doc 4";
        ParsedDocument parsedDoc = new ParsedDocument("test.pdf", "pdf", new HashMap<>(), rawText);
        
        when(pdfDocumentParser.parse(any())).thenReturn(parsedDoc);
        when(kbDocumentRepository.findByDocumentCodeAndVersion("KB-PASS-004", "v1.0")).thenReturn(Optional.empty());
        
        KbDocument savedDoc = new KbDocument();
        savedDoc.setId(UUID.randomUUID());
        savedDoc.setStatus(com.passportsahayak.entity.KbDocumentStatus.DRAFT);
        when(kbDocumentRepository.save(any(KbDocument.class))).thenReturn(savedDoc);
        
        List<Document> mockDocs = new ArrayList<>();
        mockDocs.add(new Document("test content"));
        when(chunkMetadataEnricher.enrichAndCreateDocuments(any(), any())).thenReturn(mockDocs);
        when(documentChunker.chunk(any())).thenReturn(mockDocs);
        when(chunkMetadataEnricher.assignChunkIndices(any())).thenReturn(mockDocs);
        
        when(vectorStoreService.persist(any())).thenThrow(new RuntimeException("Vector DB is down"));
        
        DocumentParsingException exception = assertThrows(DocumentParsingException.class, () -> {
            ingestionService.ingestDocument(file);
        });
        
        assertThat(exception.getMessage()).contains("Vector DB is down");
        assertThat(savedDoc.getStatus()).isEqualTo(com.passportsahayak.entity.KbDocumentStatus.FAILED);
        verify(kbDocumentRepository, times(2)).save(any(KbDocument.class));
    }
}
