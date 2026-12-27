package com.example.studyhub.repository;

import java.util.Optional;

import org.springframework.data.mongodb.repository.MongoRepository;

import com.example.studyhub.model.Questao;

public interface QuestaoRepository extends MongoRepository<Questao, String> {
    Optional<Questao> findFirstBySlug(String slug);
}
