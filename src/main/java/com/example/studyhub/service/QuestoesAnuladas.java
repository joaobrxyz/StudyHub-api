package com.example.studyhub.service;

import com.example.studyhub.model.Questao;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

/**
 * Ids das questões anuladas pela banca. São poucas e mudam raramente, então ficam na memória
 * para o Dashboard não ler o acervo a cada acesso.
 */
@Component
public class QuestoesAnuladas {

    @Autowired
    private MongoTemplate mongoTemplate;

    private volatile Set<String> ids;

    public Set<String> ids() {
        if (ids == null) recarregar();
        return ids;
    }

    @Scheduled(initialDelay = 5, fixedDelay = 3600, timeUnit = TimeUnit.SECONDS)
    public void recarregar() {
        Query query = new Query(Criteria.where("anulada").is(true));
        query.fields().include("id");
        ids = mongoTemplate.find(query, Questao.class).stream()
                .map(Questao::getId).collect(Collectors.toUnmodifiableSet());
    }
}
