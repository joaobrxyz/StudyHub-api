package com.example.studyhub.repository;

import com.example.studyhub.model.CalculoTri;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface CalculoTriRepository extends MongoRepository<CalculoTri, String> {
    List<CalculoTri> findByUsuarioIdOrderByDataDesc(String usuarioId);
}
