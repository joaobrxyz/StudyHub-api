package com.example.studyhub.repository;

import com.example.studyhub.model.Sessao;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.time.Instant;
import java.util.List;

public interface SessaoRepository extends MongoRepository<Sessao, String> {
    List<Sessao> findByUsuarioIdOrderByUltimoUsoAsc(String usuarioId);

    void deleteByUsuarioId(String usuarioId);

    void deleteByExpiraEmBefore(Instant agora);
}
