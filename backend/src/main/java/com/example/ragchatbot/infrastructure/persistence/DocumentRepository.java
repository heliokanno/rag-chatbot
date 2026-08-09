package com.example.ragchatbot.infrastructure.persistence;

import com.example.ragchatbot.domain.entity.Document;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface DocumentRepository extends JpaRepository<Document, UUID> {

    boolean existsByUserIdAndFilename(Long userId, String filename);
}
