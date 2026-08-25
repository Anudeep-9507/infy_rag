package com.passportsahayak.repository;

import com.passportsahayak.entity.KbDocument;
import com.passportsahayak.entity.KbDocumentStatus;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.dao.DataIntegrityViolationException;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Disabled("No embedded database available in pom.xml to run DataJpaTest")
public class KbDocumentRepositoryTest {

    @Autowired
    private KbDocumentRepository kbDocumentRepository;

    @Test
    public void testSaveAndFindKbDocument() {
        KbDocument doc = new KbDocument();
        doc.setDocumentCode("KB-001");
        doc.setTitle("Test Doc");
        doc.setVersion("1.0");
        doc.setStatus(KbDocumentStatus.ACTIVE);

        KbDocument savedDoc = kbDocumentRepository.saveAndFlush(doc);
        
        assertThat(savedDoc.getId()).isNotNull();
        assertThat(savedDoc.getCreatedAt()).isNotNull();
        assertThat(savedDoc.getUpdatedAt()).isNotNull();

        Optional<KbDocument> foundDoc = kbDocumentRepository.findByDocumentCodeAndVersion("KB-001", "1.0");
        assertThat(foundDoc).isPresent();
        assertThat(foundDoc.get().getTitle()).isEqualTo("Test Doc");
    }

    @Test
    public void testUniqueConstraintOnCodeAndVersion() {
        KbDocument doc1 = new KbDocument();
        doc1.setDocumentCode("KB-UNIQUE");
        doc1.setTitle("Test Unique");
        doc1.setVersion("1.0");
        doc1.setStatus(KbDocumentStatus.ACTIVE);
        kbDocumentRepository.saveAndFlush(doc1);

        KbDocument doc2 = new KbDocument();
        doc2.setDocumentCode("KB-UNIQUE");
        doc2.setTitle("Test Unique Duplicate");
        doc2.setVersion("1.0");
        doc2.setStatus(KbDocumentStatus.ACTIVE);

        assertThrows(DataIntegrityViolationException.class, () -> {
            kbDocumentRepository.saveAndFlush(doc2);
        });
    }

    @Test
    public void testMultipleVersionsAllowed() {
        KbDocument doc1 = new KbDocument();
        doc1.setDocumentCode("KB-MULTIPLE");
        doc1.setTitle("Test Version 1");
        doc1.setVersion("1.0");
        doc1.setStatus(KbDocumentStatus.ARCHIVED);
        kbDocumentRepository.saveAndFlush(doc1);

        KbDocument doc2 = new KbDocument();
        doc2.setDocumentCode("KB-MULTIPLE");
        doc2.setTitle("Test Version 2");
        doc2.setVersion("2.0");
        doc2.setStatus(KbDocumentStatus.ACTIVE);
        kbDocumentRepository.saveAndFlush(doc2);

        assertThat(kbDocumentRepository.findByDocumentCode("KB-MULTIPLE")).hasSize(2);
    }
}
