package com.example.studyhub.service;

import com.example.studyhub.service.TrilhaCatalogo.Trilha;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Cartões de estudo, lidos de resources/flashcards/{trilha}.json quando a API inicia.
 * Para corrigir ou incluir um cartão, basta editar o arquivo; o banco só guarda o progresso dos alunos.
 */
@Component
public class FlashcardCatalogo {

    public record Flashcard(String trilha, String disciplina, String tema, String frente, String verso, String fonte) {

        /** Depende da frente: mudar a pergunta faz o cartão contar como novo para todos. */
        public String id() {
            String chave = String.join("|", trilha, disciplina, tema, frente);
            return UUID.nameUUIDFromBytes(chave.getBytes(StandardCharsets.UTF_8)).toString();
        }
    }

    private final Map<String, Flashcard> porId;

    public FlashcardCatalogo() {
        ObjectMapper mapper = new ObjectMapper();
        // LinkedHashMap mantém a ordem dos arquivos
        porId = TrilhaCatalogo.todas().stream().flatMap(t -> ler(mapper, t).stream())
                .collect(Collectors.toMap(Flashcard::id, Function.identity(), (a, b) -> a, LinkedHashMap::new));
    }

    public Map<String, Flashcard> todos() {
        return porId;
    }

    private List<Flashcard> ler(ObjectMapper mapper, Trilha trilha) {
        try (InputStream arquivo = getClass().getResourceAsStream("/flashcards/" + trilha.slug() + ".json")) {
            return arquivo == null ? List.of() : Arrays.asList(mapper.readValue(arquivo, Flashcard[].class));
        } catch (IOException e) {
            throw new UncheckedIOException("Arquivo de flashcards inválido: " + trilha.slug(), e);
        }
    }
}
