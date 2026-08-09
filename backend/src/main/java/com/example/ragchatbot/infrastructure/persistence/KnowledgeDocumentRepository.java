package com.example.ragchatbot.infrastructure.persistence;

import com.example.ragchatbot.domain.entity.KnowledgeDocument;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface KnowledgeDocumentRepository extends JpaRepository<KnowledgeDocument, UUID> {

    Optional<KnowledgeDocument> findByUserIdAndFilenameAndDomainAndCategory(
            Long userId, String filename, String domain, String category);

    List<KnowledgeDocument> findByUserId(Long userId);

    List<KnowledgeDocument> findByUserIdAndDomain(Long userId, String domain);
}
