package com.example.studyhub.repository;

import com.example.studyhub.model.Reporte;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface ReporteRepository extends MongoRepository<Reporte, String> {
    long countByQuestaoId(String questaoId);

    List<Reporte> findTop200ByOrderByCriadoEmDesc();
}
