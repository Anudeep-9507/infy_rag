package com.passportsahayak.rag.ingestion;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MultipartFile;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;

public class RealDocumentParserTest {

    private PdfDocumentParser pdfParser;
    private DocxDocumentParser docxParser;
    private DocumentMetadataExtractor extractor;

    @BeforeEach
    public void setup() {
        pdfParser = new PdfDocumentParser();
        docxParser = new DocxDocumentParser();
        extractor = new DocumentMetadataExtractor();
    }

    @Test
    public void testParseActualKbFiles() throws Exception {
        Path kbDir = Paths.get("KnowledgeBase");
        if (!Files.exists(kbDir)) {
            // In some environments, the directory might be one level up or different. 
            // We just skip if it's not present to not fail CI without files.
            System.out.println("KnowledgeBase directory not found. Skipping real files test.");
            return;
        }

        List<String> expectedFiles = Arrays.asList(
            "KB_01_Passport_Types_Eligibility.pdf",
            "KB_02_Document_Checklist_Annexures.pdf",
            "KB_03_Police_Verification_Procedures.pdf",
            "KB_04_Appointments_Fees_PSK_Visit.pdf",
            "KB_05_Status_Grievance_Appeals.pdf",
            "KB_06_Official_Operations.pdf",
            "KB_07_Fraud_Misconduct_KB_Admin.pdf",
            "KB_06_Official_Operations.docx"
        );

        System.out.println("========================================================");
        System.out.println("REAL DOCUMENT PARSING STATISTICS");
        System.out.println("========================================================");

        for (String filename : expectedFiles) {
            Path file = kbDir.resolve(filename);
            if (!Files.exists(file)) {
                System.out.println("File not found: " + filename);
                continue;
            }

            byte[] content = Files.readAllBytes(file);
            MultipartFile multipartFile = new MockMultipartFile(filename, filename,
                    filename.endsWith(".pdf") ? "application/pdf" : "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                    content);

            DocumentParser parser = filename.endsWith(".pdf") ? pdfParser : docxParser;

            assertDoesNotThrow(() -> {
                ParsedDocument parsedDoc = parser.parse(multipartFile);
                
                assertThat(parsedDoc).isNotNull();
                assertThat(parsedDoc.getPages()).isNotEmpty();
                assertThat(parsedDoc.getRawText()).isNotBlank();
                
                IngestionResult result = new IngestionResult();
                extractor.extractAndApplyMetadata(parsedDoc, result);
                
                System.out.println("Filename: " + filename);
                System.out.println("  Pages: " + parsedDoc.getPages().size());
                System.out.println("  Characters: " + parsedDoc.getRawText().length());
                System.out.println("  Metadata Found:");
                System.out.println("    Code: " + result.getDocumentCode());
                System.out.println("    Title: " + result.getTitle());
                System.out.println("    Version: " + result.getVersion());
                System.out.println("  Warnings: " + (result.getWarnings() != null ? result.getWarnings().size() : 0));
                System.out.println("--------------------------------------------------------");
            });
        }
    }
}
