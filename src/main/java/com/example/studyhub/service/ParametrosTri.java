package com.example.studyhub.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Parâmetros das questões do ENEM, dos microdados do Inep, em resources/tri/enem.json. A chave é o número
 * na prova azul, com "i" ou "e" nas de língua estrangeira. A questão que o Inep tirou do cálculo não aparece.
 */
@Component
class ParametrosTri {

    record Questao(NotaTri.Area area, NotaTri.Item item) {}

    private static final Pattern EDICAO = Pattern.compile("^enem/(\\d{4})/");

    private final Map<Integer, Map<String, Questao>> anos = new TreeMap<>();
    private final Map<Integer, List<List<String>>> cores = new TreeMap<>();

    ParametrosTri() {
        try (InputStream arquivo = getClass().getResourceAsStream("/tri/enem.json")) {
            JsonNode raiz = new ObjectMapper().readTree(arquivo);
            raiz.fields().forEachRemaining(ano -> {
                Map<String, Questao> questoes = new HashMap<>();
                ano.getValue().get("questoes").fields().forEachRemaining(q -> {
                    JsonNode v = q.getValue();
                    questoes.put(q.getKey(), new Questao(NotaTri.Area.valueOf(v.get(0).asText()),
                            new NotaTri.Item(v.get(1).asDouble(), v.get(2).asDouble(), v.get(3).asDouble())));
                });
                anos.put(Integer.valueOf(ano.getKey()), questoes);
                List<List<String>> porDia = new ArrayList<>();
                ano.getValue().get("cores").forEach(dia -> {
                    List<String> nomes = new ArrayList<>();
                    dia.forEach(cor -> nomes.add(cor.asText()));
                    porDia.add(nomes);
                });
                cores.put(Integer.valueOf(ano.getKey()), porDia);
            });
        } catch (IOException e) {
            throw new UncheckedIOException("Arquivo de parâmetros da TRI inválido", e);
        }
    }

    /** As cores do 1º e do 2º dia de cada ano, do mais antigo para o mais recente. */
    Map<Integer, List<List<String>>> cores() {
        return cores;
    }

    /** Vazio nas questões que não são do ENEM, nas edições sem parâmetros e nas que o Inep tirou do cálculo. */
    Optional<Questao> daQuestao(com.example.studyhub.model.Questao questao) {
        Matcher endereco = questao.getSlug() == null ? null : EDICAO.matcher(questao.getSlug());
        if (endereco == null || !endereco.find() || questao.getNumeros() == null) return Optional.empty();
        String lingua = questao.getSlug().contains("-ingles-") ? "i" : questao.getSlug().contains("-espanhol-") ? "e" : "";
        return Optional.ofNullable(doAno(Integer.parseInt(endereco.group(1))).get(questao.getNumeros().get("azul") + lingua));
    }

    Map<String, Questao> doAno(int ano) {
        return anos.getOrDefault(ano, Map.of());
    }
}
