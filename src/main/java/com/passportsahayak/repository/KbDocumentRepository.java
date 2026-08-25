package com.passportsahayak.repository;

import com.passportsahayak.entity.KbDocument;
import com.passportsahayak.entity.KbDocumentStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface KbDocumentRepository extends JpaRepository<KbDocument, UUID> {
    
    List<KbDocument> findByDocumentCode(String documentCode);
    
    Optional<KbDocument> findByDocumentCodeAndVersion(String documentCode, String version);
    
    List<KbDocument> findByDocumentCodeAndStatus(String documentCode, KbDocumentStatus status);
}
