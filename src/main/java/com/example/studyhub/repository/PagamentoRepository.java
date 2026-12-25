package com.example.studyhub.repository;

import com.example.studyhub.model.Pagamento;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface PagamentoRepository extends MongoRepository<Pagamento, String> {
    boolean existsByMercadoPagoId(String mercadoPagoId);
}
