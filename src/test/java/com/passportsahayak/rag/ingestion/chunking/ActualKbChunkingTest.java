package com.passportsahayak.rag.ingestion.chunking;

import com.passportsahayak.rag.ingestion.DocumentMetadataExtractor;
import com.passportsahayak.rag.ingestion.IngestionResult;
import com.passportsahayak.rag.ingestion.ParsedDocument;
import com.passportsahayak.rag.ingestion.PdfDocumentParser;
import com.passportsahayak.rag.ingestion.DocxDocumentParser;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.ai.document.Document;
import org.springframework.mock.web.MockMultipartFile;

import java.io.File;
import java.nio.file.Files;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class ActualKbChunkingTest {

    private PdfDocumentParser pdfParser;
    private DocxDocumentParser docxParser;
    private DocumentMetadataExtractor metadataExtractor;
    private ChunkMetadataEnricher enricher;
    private TokenDocumentChunker chunker;

    @BeforeEach
    void setUp() {
        pdfParser = new PdfDocumentParser();
        docxParser = new DocxDocumentParser();
        metadataExtractor = new DocumentMetadataExtractor();
        enricher = new ChunkMetadataEnricher();

        ChunkingProperties properties = new ChunkingProperties();
        properties.setChunkSize(800);
        properties.setMinChunkSizeChars(350);
        properties.setMinChunkLengthToEmbed(10);
        properties.setMaxNumChunks(10000);
        properties.setKeepSeparator(true);

        chunker = new TokenDocumentChunker(properties);
    }

    @Test
    void testChunkingOnActualKbPdfs() throws Exception {
        File kbDir = new File("KnowledgeBase");
        if (!kbDir.exists() || !kbDir.isDirectory()) {
            System.out.println("KnowledgeBase directory not found, skipping actual KB tests.");
            return;
        }

        File[] files = kbDir.listFiles((dir, name) -> name.endsWith(".pdf") || name.endsWith(".docx"));
        if (files == null || files.length == 0) {
            System.out.println("No PDFs/DOCXs found in KnowledgeBase directory.");
            return;
        }

        for (File file : files) {
            System.out.println("============================================================");
            System.out.println("Processing file: " + file.getName());
            
            byte[] content = Files.readAllBytes(file.toPath());
            MockMultipartFile multipartFile = new MockMultipartFile("file", file.getName(), 
                    file.getName().endsWith(".pdf") ? "application/pdf" : "application/vnd.openxmlformats-officedocument.wordprocessingml.document", 
                    content);

            ParsedDocument parsedDoc;
            if (file.getName().endsWith(".pdf")) {
                parsedDoc = pdfParser.parse(multipartFile);
            } else {
                parsedDoc = docxParser.parse(multipartFile);
            }

            IngestionResult result = new IngestionResult();
            result.setFileName(file.getName());
            metadataExtractor.extractAndApplyMetadata(parsedDoc, result);

            List<Document> pageDocs = enricher.enrichAndCreateDocuments(parsedDoc, result);
            List<Document> splitChunks = chunker.chunk(pageDocs);
            List<Document> finalChunks = enricher.assignChunkIndices(splitChunks);

            System.out.println("documentCode: " + result.getDocumentCode());
            System.out.println("version: " + result.getVersion());
            System.out.println("pages: " + parsedDoc.getPages().size());
            System.out.println("original character count: " + parsedDoc.getRawText().length());
            System.out.println("chunks created: " + finalChunks.size());

            int minLen = Integer.MAX_VALUE;
            int maxLen = 0;
            for (Document chunk : finalChunks) {
                int len = chunk.getText().length();
                if (len < minLen) minLen = len;
                if (len > maxLen) maxLen = len;
                
                Map<String, Object> meta = chunk.getMetadata();
                assertThat(meta).containsKeys(
                        "documentCode", "title", "version", "docType", 
                        "audience", "classification", "effectiveDate", 
                        "page", "section", "chunkIndex"
                );
                
                assertThat(meta.get("chunkIndex")).isNotNull();
            }

            if (finalChunks.isEmpty()) {
                minLen = 0;
            }

            System.out.println("minimum chunk size: " + minLen);
            System.out.println("maximum chunk size: " + maxLen);
            System.out.println("metadata completeness: All 10 keys present");
            System.out.println("warnings: " + (result.getWarnings() != null ? result.getWarnings() : "None"));
            
            assertThat(finalChunks).isNotEmpty();
        }
    }
}
