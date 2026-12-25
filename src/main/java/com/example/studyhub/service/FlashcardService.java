package com.example.studyhub.service;

import com.example.studyhub.dto.EstudoFlashcardsDTO;
import com.example.studyhub.dto.FlashcardDTO;
import com.example.studyhub.dto.ResumoFlashcardsDTO;
import com.example.studyhub.dto.ResumoFlashcardsDTO.Materia;
import com.example.studyhub.dto.SalvarFlashcardDTO;
import com.example.studyhub.model.Flashcard;
import com.example.studyhub.model.RevisaoFlashcard;
import com.example.studyhub.model.Usuario;
import com.example.studyhub.repository.FlashcardRepository;
import com.example.studyhub.repository.RevisaoFlashcardRepository;
import com.example.studyhub.service.FlashcardCalendario.Agenda;
import com.example.studyhub.service.FlashcardCalendario.Avaliacao;
import com.example.studyhub.service.TrilhaCatalogo.Disciplina;
import com.example.studyhub.service.TrilhaCatalogo.Tema;
import com.example.studyhub.service.TrilhaCatalogo.Trilha;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Service
public class FlashcardService {

    static final int REVISOES_GRATIS_POR_DIA = 20;
    static final int CARTOES_PROPRIOS_GRATIS = 30;
    static final int CARTOES_POR_SESSAO = 30;
    private static final int TAMANHO_FRENTE = 400;
    private static final int TAMANHO_VERSO = 1000;
    private static final int TAMANHO_FONTE = 200;

    @Autowired
    private FlashcardRepository repository;

    @Autowired
    private RevisaoFlashcardRepository revisaoRepository;

    @Autowired
    private MongoTemplate mongoTemplate;

    public ResumoFlashcardsDTO resumo(Usuario usuario) {
        LocalDate hoje = TrilhaCalendario.hoje();
        List<Flashcard> visiveis = visiveis(usuario);
        Map<String, RevisaoFlashcard> revisoes = revisoes(usuario);

        List<Materia> materias = new ArrayList<>();
        for (Trilha trilha : TrilhaCatalogo.todas()) {
            for (Disciplina disciplina : trilha.disciplinas()) {
                List<Flashcard> cartoes = visiveis.stream()
                        .filter(c -> pertence(c, trilha.slug(), disciplina.slug(), null)).toList();
                if (cartoes.isEmpty()) continue;
                materias.add(new Materia(trilha.slug(), disciplina.slug(), disciplina.titulo(), cartoes.size(),
                        (int) cartoes.stream().filter(c -> pendente(revisoes.get(c.getId()), hoje)).count(),
                        (int) cartoes.stream().filter(c -> !revisoes.containsKey(c.getId())).count()));
            }
        }
        return new ResumoFlashcardsDTO(
                materias.stream().mapToInt(Materia::paraHoje).sum(), restantesHoje(usuario, hoje),
                (int) visiveis.stream().filter(c -> usuario.getId().equals(c.getUsuarioId())).count(),
                usuario.isPremium() ? null : CARTOES_PROPRIOS_GRATIS, materias);
    }

    /**
     * Cartões de uma sessão: primeiro os que já é hora de rever. Os que o aluno nunca viu só entram quando
     * ele escolhe uma disciplina; sem isso, a sessão é a revisão do dia.
     */
    public EstudoFlashcardsDTO estudar(String trilha, String disciplina, String tema, Usuario usuario) {
        LocalDate hoje = TrilhaCalendario.hoje();
        Map<String, RevisaoFlashcard> revisoes = revisoes(usuario);
        List<Flashcard> cartoes = visiveis(usuario).stream().filter(c -> pertence(c, trilha, disciplina, tema)).toList();

        Stream<Flashcard> pendentes = cartoes.stream().filter(c -> pendente(revisoes.get(c.getId()), hoje))
                .sorted(Comparator.comparing(c -> revisoes.get(c.getId()).getProximaRevisao()));
        Stream<Flashcard> novos = disciplina == null ? Stream.empty()
                : cartoes.stream().filter(c -> !revisoes.containsKey(c.getId()));

        LocalDate proxima = cartoes.stream().map(c -> revisoes.get(c.getId())).filter(Objects::nonNull)
                .map(RevisaoFlashcard::getProximaRevisao).filter(d -> d.isAfter(hoje))
                .min(Comparator.naturalOrder()).orElse(null);

        return new EstudoFlashcardsDTO(
                Stream.concat(pendentes, novos).limit(CARTOES_POR_SESSAO)
                        .map(c -> converter(c, revisoes.get(c.getId()), usuario)).toList(),
                restantesHoje(usuario, hoje), proxima);
    }

    /** Grava a avaliação e devolve quando o cartão volta. */
    public LocalDate responder(String id, Avaliacao avaliacao, Usuario usuario) {
        if (avaliacao == null) throw erro(HttpStatus.BAD_REQUEST, "Informe se você lembrou do cartão.");
        Flashcard cartao = repository.findById(id).filter(c -> visivel(c, usuario))
                .orElseThrow(() -> erro(HttpStatus.NOT_FOUND, "Cartão não encontrado."));

        LocalDate hoje = TrilhaCalendario.hoje();
        RevisaoFlashcard revisao = revisaoRepository.findById(RevisaoFlashcard.chave(usuario.getId(), cartao.getId()))
                .orElseGet(() -> new RevisaoFlashcard(usuario.getId(), cartao.getId()));

        // Rever no mesmo dia um cartão que não lembrou não gasta o limite de novo
        Integer restantes = restantesHoje(usuario, hoje);
        if (restantes != null && restantes == 0 && !hoje.equals(revisao.getUltimaRevisao())) {
            throw erro(HttpStatus.TOO_MANY_REQUESTS,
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

    public List<FlashcardDTO> listarProprios(Usuario usuario) {
        Map<String, RevisaoFlashcard> revisoes = revisoes(usuario);
        return repository.findByUsuarioId(usuario.getId()).stream()
                .map(c -> converter(c, revisoes.get(c.getId()), usuario)).toList();
    }

    public FlashcardDTO criar(SalvarFlashcardDTO dto, Usuario usuario) {
        if (!usuario.isPremium() && repository.countByUsuarioId(usuario.getId()) >= CARTOES_PROPRIOS_GRATIS) {
            throw erro(HttpStatus.TOO_MANY_REQUESTS,
                    "Você já criou os " + CARTOES_PROPRIOS_GRATIS + " cartões do plano gratuito.");
        }
        Flashcard cartao = preencher(new Flashcard(), dto);
        cartao.setUsuarioId(usuario.getId());
        cartao.setPublicado(true);
        return converter(repository.save(cartao), null, usuario);
    }

    public FlashcardDTO editar(String id, SalvarFlashcardDTO dto, Usuario usuario) {
        return converter(repository.save(preencher(buscarEditavel(id, usuario), dto)), null, usuario);
    }

    public void excluir(String id, Usuario usuario) {
        repository.deleteById(buscarEditavel(id, usuario).getId());
        revisaoRepository.deleteByFlashcardId(id);
    }

    /** Cartões prontos esperando a revisão do administrador. */
    public List<FlashcardDTO> listarNaoPublicados(Usuario admin) {
        return repository.findByUsuarioIdIsNullAndPublicado(false).stream()
                .map(c -> converter(c, null, admin)).toList();
    }

    /** Importa cartões prontos sem publicar. Reenviar o mesmo lote não duplica. Devolve quantos entraram. */
    public int importar(List<SalvarFlashcardDTO> dtos) {
        // Monta todos antes de gravar: um cartão inválido recusa o lote inteiro
        List<Flashcard> cartoes = dtos.stream().map(dto -> {
            Flashcard cartao = preencher(new Flashcard(), dto);
            String chave = String.join("|", cartao.getTrilha(), cartao.getDisciplina(), cartao.getTema(), cartao.getFrente());
            cartao.setId(UUID.nameUUIDFromBytes(chave.getBytes(StandardCharsets.UTF_8)).toString());
            return cartao;
        }).toList();

        List<Flashcard> novos = cartoes.stream().filter(c -> !repository.existsById(c.getId())).toList();
        repository.saveAll(novos);
        return novos.size();
    }

    public void publicar(List<String> ids) {
        List<Flashcard> cartoes = repository.findAllById(ids).stream().filter(c -> c.getUsuarioId() == null).toList();
        cartoes.forEach(c -> c.setPublicado(true));
        repository.saveAll(cartoes);
    }

    /** Quantos cartões o aluno tem para rever hoje, por trilha. */
    Map<String, Integer> paraHojePorTrilha(Usuario usuario) {
        LocalDate hoje = TrilhaCalendario.hoje();
        Map<String, RevisaoFlashcard> revisoes = revisoes(usuario);
        if (revisoes.isEmpty()) return Map.of();
        return visiveis(usuario).stream().filter(c -> pendente(revisoes.get(c.getId()), hoje))
                .collect(Collectors.toMap(Flashcard::getTrilha, c -> 1, Integer::sum));
    }

    int contar(String trilha, String disciplina, String tema, Usuario usuario) {
        return (int) visiveis(usuario).stream().filter(c -> pertence(c, trilha, disciplina, tema)).count();
    }

    private List<Flashcard> visiveis(Usuario usuario) {
        return Stream.concat(
                repository.findByUsuarioIdIsNullAndPublicado(true).stream(),
                repository.findByUsuarioId(usuario.getId()).stream()).toList();
    }

    private boolean visivel(Flashcard cartao, Usuario usuario) {
        return cartao.getUsuarioId() == null ? cartao.isPublicado() : cartao.getUsuarioId().equals(usuario.getId());
    }

    private Map<String, RevisaoFlashcard> revisoes(Usuario usuario) {
        return revisaoRepository.findByUsuarioId(usuario.getId()).stream()
                .collect(Collectors.toMap(RevisaoFlashcard::getFlashcardId, r -> r, (a, b) -> a));
    }

    private boolean pendente(RevisaoFlashcard revisao, LocalDate hoje) {
        return revisao != null && !revisao.getProximaRevisao().isAfter(hoje);
    }

    private boolean pertence(Flashcard cartao, String trilha, String disciplina, String tema) {
        return (trilha == null || trilha.equals(cartao.getTrilha()))
                && (disciplina == null || disciplina.equals(cartao.getDisciplina()))
                && (tema == null || tema.equals(cartao.getTema()));
    }

    private Integer restantesHoje(Usuario usuario, LocalDate hoje) {
        if (usuario.isPremium()) return null;
        long feitas = revisaoRepository.countByUsuarioIdAndUltimaRevisao(usuario.getId(), hoje);
        return (int) Math.max(0, REVISOES_GRATIS_POR_DIA - feitas);
    }

    private Flashcard buscarEditavel(String id, Usuario usuario) {
        return repository.findById(id)
                .filter(c -> c.getUsuarioId() == null
                        ? "ADMIN".equalsIgnoreCase(usuario.getRole()) : c.getUsuarioId().equals(usuario.getId()))
                .orElseThrow(() -> erro(HttpStatus.NOT_FOUND, "Cartão não encontrado."));
    }

    private Flashcard preencher(Flashcard cartao, SalvarFlashcardDTO dto) {
        if (disciplina(dto.trilha(), dto.disciplina()) == null || tema(dto.trilha(), dto.disciplina(), dto.tema()) == null) {
            throw erro(HttpStatus.BAD_REQUEST, "Escolha uma trilha, uma matéria e um tema válidos.");
        }
        cartao.setTrilha(dto.trilha());
        cartao.setDisciplina(dto.disciplina());
        cartao.setTema(dto.tema());
        cartao.setFrente(texto(dto.frente(), "A frente", TAMANHO_FRENTE, true));
        cartao.setVerso(texto(dto.verso(), "O verso", TAMANHO_VERSO, true));
        cartao.setFonte(texto(dto.fonte(), "A fonte", TAMANHO_FONTE, false));
        if (dto.questaoId() != null) cartao.setQuestaoId(dto.questaoId());
        return cartao;
    }

    private String texto(String valor, String campo, int maximo, boolean obrigatorio) {
        String limpo = valor == null ? "" : valor.strip();
        if (limpo.isEmpty()) {
            if (obrigatorio) throw erro(HttpStatus.BAD_REQUEST, campo + " do cartão não pode ficar em branco.");
            return null;
        }
        if (limpo.length() > maximo) {
            throw erro(HttpStatus.BAD_REQUEST, campo + " do cartão pode ter até " + maximo + " caracteres.");
        }
        return limpo;
    }

    private Disciplina disciplina(String trilha, String disciplina) {
        if (trilha == null || disciplina == null) return null;
        return TrilhaCatalogo.buscar(trilha).flatMap(t -> t.disciplina(disciplina)).orElse(null);
    }

    private Tema tema(String trilha, String disciplina, String tema) {
        Disciplina encontrada = disciplina(trilha, disciplina);
        return encontrada == null || tema == null ? null : encontrada.tema(tema).orElse(null);
    }

    private FlashcardDTO converter(Flashcard c, RevisaoFlashcard revisao, Usuario usuario) {
        Disciplina disciplina = disciplina(c.getTrilha(), c.getDisciplina());
        Tema tema = tema(c.getTrilha(), c.getDisciplina(), c.getTema());
        return new FlashcardDTO(c.getId(), c.getTrilha(),
                c.getDisciplina(), disciplina == null ? "" : disciplina.titulo(),
                c.getTema(), tema == null ? "" : tema.titulo(),
                c.getFrente(), c.getVerso(), c.getFonte(), usuario.getId().equals(c.getUsuarioId()),
                revisao == null ? null : revisao.getProximaRevisao());
    }

    private ResponseStatusException erro(HttpStatus status, String mensagem) {
        return new ResponseStatusException(status, mensagem);
    }
}
