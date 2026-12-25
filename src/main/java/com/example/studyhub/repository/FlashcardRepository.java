package com.example.studyhub.repository;

import com.example.studyhub.model.Flashcard;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface FlashcardRepository extends MongoRepository<Flashcard, String> {
    // Cartões prontos são os que não têm dono
    List<Flashcard> findByUsuarioIdIsNullAndPublicado(boolean publicado);

    List<Flashcard> findByUsuarioId(String usuarioId);

    long countByUsuarioId(String usuarioId);
}
