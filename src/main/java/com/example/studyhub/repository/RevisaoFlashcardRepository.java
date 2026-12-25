package com.example.studyhub.repository;

import com.example.studyhub.model.RevisaoFlashcard;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.time.LocalDate;
import java.util.List;

public interface RevisaoFlashcardRepository extends MongoRepository<RevisaoFlashcard, String> {
    List<RevisaoFlashcard> findByUsuarioId(String usuarioId);

    long countByUsuarioIdAndUltimaRevisao(String usuarioId, LocalDate dia);

    void deleteByFlashcardId(String flashcardId);
}
