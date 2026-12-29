package com.example.studyhub.service;

import com.example.studyhub.dto.EstudoFlashcardsDTO;
import com.example.studyhub.dto.FlashcardDTO;
import com.example.studyhub.dto.ResumoFlashcardsDTO;
import com.example.studyhub.dto.ResumoFlashcardsDTO.Materia;
import com.example.studyhub.model.RevisaoFlashcard;
import com.example.studyhub.model.Usuario;
import com.example.studyhub.repository.RevisaoFlashcardRepository;
import com.example.studyhub.service.FlashcardCalendario.Agenda;
import com.example.studyhub.service.FlashcardCalendario.Avaliacao;
import com.example.studyhub.service.FlashcardCatalogo.Flashcard;
import com.example.studyhub.service.TrilhaCatalogo.Disciplina;
import com.example.studyhub.service.TrilhaCatalogo.Tema;
import com.example.studyhub.service.TrilhaCatalogo.Trilha;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Service
public class FlashcardService {

    static final int REVISOES_GRATIS_POR_DIA = 20;
    static final int CARTOES_POR_SESSAO = 30;

    @Autowired
    private FlashcardCatalogo catalogo;

    @Autowired
    private RevisaoFlashcardRepository revisaoRepository;

    @Autowired
    private MongoTemplate mongoTemplate;

    public ResumoFlashcardsDTO resumo(Usuario usuario) {
        LocalDate hoje = TrilhaCalendario.hoje();
        Map<String, RevisaoFlashcard> revisoes = revisoes(usuario);

        List<Materia> materias = new ArrayList<>();
        for (Trilha trilha : TrilhaCatalogo.todas()) {
            for (Disciplina disciplina : trilha.disciplinas()) {
                // Só os da própria trilha: os emprestados já são contados na outra
                List<Flashcard> cartoes = filtrar(trilha.slug(), disciplina.slug(), null).stream()
                        .filter(c -> c.trilha().equals(trilha.slug())).toList();
                if (cartoes.isEmpty()) continue;
                materias.add(new Materia(trilha.slug(), disciplina.slug(), disciplina.titulo(), cartoes.size(),
                        (int) cartoes.stream().filter(c -> pendente(revisoes.get(c.id()), hoje)).count(),
                        (int) cartoes.stream().filter(c -> !revisoes.containsKey(c.id())).count()));
            }
        }
        return new ResumoFlashcardsDTO(
                materias.stream().mapToInt(Materia::paraHoje).sum(), restantesHoje(usuario, hoje), materias);
    }

    /**
     * Cartões de uma sessão: primeiro os que já é hora de rever. Os que o aluno nunca viu só entram quando
     * ele escolhe uma disciplina; sem isso, a sessão é a revisão do dia.
     */
    public EstudoFlashcardsDTO estudar(String trilha, String disciplina, String tema, Usuario usuario) {
        LocalDate hoje = TrilhaCalendario.hoje();
        Map<String, RevisaoFlashcard> revisoes = revisoes(usuario);
        List<Flashcard> cartoes = filtrar(trilha, disciplina, tema);

        Stream<Flashcard> pendentes = cartoes.stream().filter(c -> pendente(revisoes.get(c.id()), hoje))
                .sorted(Comparator.comparing(c -> revisoes.get(c.id()).getProximaRevisao()));
        Stream<Flashcard> novos = disciplina == null ? Stream.empty()
                : cartoes.stream().filter(c -> !revisoes.containsKey(c.id()));

        LocalDate proxima = cartoes.stream().map(c -> revisoes.get(c.id())).filter(Objects::nonNull)
                .map(RevisaoFlashcard::getProximaRevisao).filter(d -> d.isAfter(hoje))
                .min(Comparator.naturalOrder()).orElse(null);

        return new EstudoFlashcardsDTO(
                Stream.concat(pendentes, novos).limit(CARTOES_POR_SESSAO).map(this::converter).toList(),
                restantesHoje(usuario, hoje), proxima);
    }

    /** Grava a avaliação e devolve quando o cartão volta. */
    public LocalDate responder(String id, Avaliacao avaliacao, Usuario usuario) {
        if (avaliacao == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Informe se você lembrou do cartão.");
        }
        if (!catalogo.todos().containsKey(id)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Cartão não encontrado.");
        }

        LocalDate hoje = TrilhaCalendario.hoje();
        RevisaoFlashcard revisao = revisaoRepository.findById(RevisaoFlashcard.chave(usuario.getId(), id))
                .orElseGet(() -> new RevisaoFlashcard(usuario.getId(), id));

        // Rever no mesmo dia um cartão que não lembrou não gasta o limite de novo
        Integer restantes = restantesHoje(usuario, hoje);
        if (restantes != null && restantes == 0 && !hoje.equals(revisao.getUltimaRevisao())) {
            throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,
                    "Você já revisou os " + REVISOES_GRATIS_POR_DIA + " cartões gratuitos de hoje.");
        }

        Agenda agenda = FlashcardCalendario.agendar(revisao.getEtapa(), avaliacao, hoje);
        revisao.setEtapa(agenda.etapa());
        revisao.setProximaRevisao(agenda.proximaRevisao());
        revisao.setUltimaRevisao(hoje);
        revisaoRepository.save(revisao);

        if (usuario.registrarEstudo(hoje)) mongoTemplate.save(usuario);
        return agenda.proximaRevisao();
    }

    /** Quantos cartões o aluno tem para rever hoje, por trilha. */
    Map<String, Integer> paraHojePorTrilha(Usuario usuario) {
        LocalDate hoje = TrilhaCalendario.hoje();
        List<Flashcard> pendentes = revisoes(usuario).values().stream().filter(r -> pendente(r, hoje))
                .map(r -> catalogo.todos().get(r.getFlashcardId()))
                .filter(Objects::nonNull) // Cartão retirado do catálogo
                .toList();
        return TrilhaCatalogo.todas().stream().collect(Collectors.toMap(Trilha::slug,
                t -> (int) pendentes.stream().filter(c -> t.usaCartao(c.trilha(), c.disciplina())).count()));
    }

    /** Primeiro cartão de cada disciplina, na ordem dada; se faltar, completa com os seguintes. */
    List<FlashcardDTO> amostra(String trilha, List<Disciplina> disciplinas, int quantidade) {
        return Stream.concat(
                        disciplinas.stream().flatMap(d -> filtrar(trilha, d.slug(), null).stream().limit(1)),
                        filtrar(trilha, null, null).stream())
                .distinct().limit(quantidade).map(this::converter).toList();
    }

    int contar(String trilha, String disciplina, String tema) {
        return filtrar(trilha, disciplina, tema).size();
    }

    private List<Flashcard> filtrar(String slug, String disciplina, String tema) {
        Optional<Trilha> trilha = TrilhaCatalogo.buscar(slug);
        return catalogo.todos().values().stream()
                .filter(c -> slug == null || trilha.isPresent() && trilha.get().usaCartao(c.trilha(), c.disciplina()))
                .filter(c -> disciplina == null || disciplina.equals(c.disciplina()))
                .filter(c -> tema == null || tema.equals(c.tema()))
                .toList();
    }

    private Map<String, RevisaoFlashcard> revisoes(Usuario usuario) {
        return revisaoRepository.findByUsuarioId(usuario.getId()).stream()
                .collect(Collectors.toMap(RevisaoFlashcard::getFlashcardId, r -> r, (a, b) -> a));
    }

    private boolean pendente(RevisaoFlashcard revisao, LocalDate hoje) {
        return revisao != null && !revisao.getProximaRevisao().isAfter(hoje);
    }

    private Integer restantesHoje(Usuario usuario, LocalDate hoje) {
        if (usuario.isPremium()) return null;
        long feitas = revisaoRepository.countByUsuarioIdAndUltimaRevisao(usuario.getId(), hoje);
        return (int) Math.max(0, REVISOES_GRATIS_POR_DIA - feitas);
    }

    private FlashcardDTO converter(Flashcard c) {
        Optional<Disciplina> disciplina = TrilhaCatalogo.buscar(c.trilha()).flatMap(t -> t.disciplina(c.disciplina()));
        return new FlashcardDTO(c.id(), c.trilha(),
                disciplina.map(Disciplina::titulo).orElse(""),
                disciplina.flatMap(d -> d.tema(c.tema())).map(Tema::titulo).orElse(""),
                c.frente(), c.verso(), c.fonte());
    }
}
