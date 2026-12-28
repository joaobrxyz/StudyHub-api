package com.example.studyhub.service;

import com.example.studyhub.dto.AgendaDTO;
import com.example.studyhub.dto.AulaTrilhaDTO;
import com.example.studyhub.dto.DemonstracaoDTO;
import com.example.studyhub.dto.DisciplinaTrilhaDTO;
import com.example.studyhub.dto.DisciplinaTrilhaDTO.TemaResumo;
import com.example.studyhub.dto.FolgaDTO;
import com.example.studyhub.dto.MateriaDTO;
import com.example.studyhub.dto.PlanoDoDiaDTO;
import com.example.studyhub.dto.PlanoDoDiaDTO.Reforco;
import com.example.studyhub.dto.PlanoDoDiaDTO.TemaDoDia;
import com.example.studyhub.dto.PlanoTrilhaDTO;
import com.example.studyhub.dto.PreviaPlanoDTO;
import com.example.studyhub.dto.ProgressoTrilhaDTO;
import com.example.studyhub.dto.ProvaDTO;
import com.example.studyhub.dto.TemaDetalheDTO;
import com.example.studyhub.dto.TrilhaDTO;
import com.example.studyhub.dto.TrilhaDTO.DisciplinaResumo;
import com.example.studyhub.dto.TrilhaDTO.ProximoTema;
import com.example.studyhub.model.AulaTrilha;
import com.example.studyhub.model.HistoricoQuestoes;
import com.example.studyhub.model.PlanoTrilha;
import com.example.studyhub.model.PlanoTrilha.Nivel;
import com.example.studyhub.model.Questao;
import com.example.studyhub.model.Simulado;
import com.example.studyhub.model.Usuario;
import com.example.studyhub.repository.AulaTrilhaRepository;
import com.example.studyhub.repository.HistoricoRepository;
import com.example.studyhub.repository.PlanoTrilhaRepository;
import com.example.studyhub.repository.QuestaoRepository;
import com.example.studyhub.service.TrilhaCatalogo.Disciplina;
import com.example.studyhub.service.TrilhaCatalogo.Tema;
import com.example.studyhub.service.TrilhaCatalogo.Trilha;
import com.example.studyhub.service.TrilhaProva.Prova;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Random;
import java.util.Set;
import java.util.SortedMap;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;

@Service
public class TrilhaService {

    static final int QUESTOES_POR_TEMA = 10;
    private static final int TEMAS_NO_PLANO_DO_DIA = 6;
    private static final int ITENS_NA_DEMONSTRACAO = 5;
    private static final int DIAS_NA_PREVIA = 7;
    private static final int DIAS_JA_ESTUDADOS = 35;
    private static final int MAXIMO_DE_FOLGAS = 60;
    private static final int TEMAS_POR_DIA_NA_PREVIA = 4;

    @Autowired
    private MongoTemplate mongoTemplate;

    @Autowired
    private QuestaoRepository questaoRepository;

    @Autowired
    private HistoricoRepository historicoRepository;

    @Autowired
    private AulaTrilhaRepository aulaRepository;

    @Autowired
    private PlanoTrilhaRepository planoRepository;

    @Autowired
    private FlashcardService flashcardService;

    // Guarda só os ids por tema: classificar o acervo a cada acesso seria caro na instância atual.
    // "acervo" tem todas as questões de cada disciplina; "ids", só as que entram nos temas.
    private record Baterias(Map<Chave, List<String>> ids, Map<Disciplina, List<String>> acervo,
                            Set<String> comImagem, Set<String> comResolucao) {}

    private record Chave(Disciplina disciplina, Tema tema) {}

    private final Map<String, Baterias> cache = new ConcurrentHashMap<>();

    /** Progresso em todas as trilhas, para a página inicial. */
    public List<ProgressoTrilhaDTO> listarProgresso(Usuario usuario) {
        return TrilhaCatalogo.todas().stream().map(trilha -> {
            Map<Chave, List<String>> baterias = baterias(trilha);
            Map<String, HistoricoQuestoes> historico = historico(usuario, baterias.values());
            List<String> ids = baterias.values().stream().flatMap(List::stream).toList();
            return new ProgressoTrilhaDTO(trilha.slug(), ids.size(), respondidas(ids, historico),
                    baterias.size(), baterias.size() - pendentes(baterias, historico).size());
        }).toList();
    }

    /**
     * Plano de hoje nas trilhas em que o aluno marcou a data da prova, da mais próxima para a mais
     * distante. Sem data futura marcada, a lista vem vazia.
     */
    public List<PlanoDoDiaDTO> planoDoDia(Usuario usuario) {
        LocalDate hoje = TrilhaCalendario.hoje();
        // Uma consulta só: a maioria dos alunos tem plano em uma trilha, e as outras nem são lidas
        Map<String, PlanoTrilha> provas = planoRepository.findAllById(TrilhaCatalogo.todas().stream()
                        .map(t -> PlanoTrilha.chave(usuario.getId(), t.slug())).toList()).stream()
                .filter(p -> p.getDataProva() != null && p.getDataProva().isAfter(hoje))
                .collect(Collectors.toMap(PlanoTrilha::getId, Function.identity()));
        if (provas.isEmpty()) return List.of();

        Map<String, Integer> cartoes = flashcardService.paraHojePorTrilha(usuario);
        List<PlanoDoDiaDTO> planos = new ArrayList<>();
        for (Trilha trilha : TrilhaCatalogo.todas()) {
            PlanoTrilha prova = provas.get(PlanoTrilha.chave(usuario.getId(), trilha.slug()));
            if (prova == null) continue;
            Map<Chave, List<String>> baterias = baterias(trilha);
            if (baterias.isEmpty()) continue;
            planos.add(planoDoDia(trilha, baterias, historico(usuario, baterias.values()), cartoes, hoje, prova));
        }
        planos.sort(Comparator.comparing(PlanoDoDiaDTO::dataProva));
        return planos;
    }

    private PlanoDoDiaDTO planoDoDia(Trilha trilha, Map<Chave, List<String>> baterias,
                                     Map<String, HistoricoQuestoes> historico, Map<String, Integer> cartoes,
                                     LocalDate hoje, PlanoTrilha plano) {
        LocalDate prova = plano.getDataProva();
        Map<DayOfWeek, Integer> ritmo = ritmo(plano);
        List<Chave> pendentes = noPlano(pendentes(baterias, historico), plano);
        List<Chave> feitos = concluidosHoje(baterias, historico, hoje);
        SortedMap<LocalDate, List<Chave>> agenda = agenda(pendentes, feitos.size(), plano, hoje);
        List<Chave> paraHoje = agenda.getOrDefault(hoje, List.of());
        int meta = feitos.size() + paraHoje.size();
        // Com a meta cumprida, hoje continua sendo dia de estudo
        LocalDate proximoDia = agenda.isEmpty() ? null : meta > 0 ? hoje : agenda.firstKey();

        List<TemaDoDia> temas = Stream.concat(
                        feitos.stream(), paraHoje.stream())
                .limit(Math.max(TEMAS_NO_PLANO_DO_DIA, feitos.size() + 1))
                .map(c -> new TemaDoDia(c.disciplina().slug(), c.disciplina().titulo(), c.tema().slug(),
                        c.tema().titulo(), baterias.get(c).size(), respondidas(baterias.get(c), historico),
                        feitos.contains(c)))
                .toList();

        return new PlanoDoDiaDTO(trilha.slug(), prova,
                (int) ChronoUnit.DAYS.between(hoje, prova),
                meta, feitos.size(), idsParaRevisar(historico.values(), hoje).size(),
                cartoes.getOrDefault(trilha.slug(), 0),
                hoje.equals(proximoDia) ? null : proximoDia, temas,
                hoje.equals(proximoDia) ? faltas(plano, historico.values(), hoje, ritmo) : 0,
                proximoDia == null || hoje.equals(proximoDia) ? reforco(baterias, historico, plano, hoje) : null);
    }

    /**
     * O que estudar em cada dia, de hoje até a véspera da prova. Primeiro entram os temas que o aluno pôs em um
     * dia; os outros completam o que cabe em cada um, na ordem do plano. O tema movido que ficou para trás
     * passa à frente dos outros.
     */
    private SortedMap<LocalDate, List<Chave>> agenda(List<Chave> pendentes, int feitosHoje, PlanoTrilha plano,
                                                     LocalDate hoje) {
        SortedMap<LocalDate, List<Chave>> agenda = new TreeMap<>();
        LocalDate prova = plano.getDataProva();
        if (prova == null || !prova.isAfter(hoje)) return agenda;

        List<Chave> atrasados = new ArrayList<>();
        List<Chave> livres = new ArrayList<>();
        for (Chave chave : pendentes) {
            LocalDate dia = plano.getMovidos().get(nomeDoTema(chave));
            if (dia == null || !dia.isBefore(prova)) livres.add(chave);
            else if (dia.isBefore(hoje)) atrasados.add(chave);
            else agenda.computeIfAbsent(dia, d -> new ArrayList<>()).add(chave);
        }
        livres.addAll(0, atrasados);

        // Conta os feitos hoje como se ainda faltassem, para a meta não mudar ao longo do dia
        Map<LocalDate, Long> vagas = TrilhaCalendario.distribuir(
                        pendentes.size() + feitosHoje, hoje, prova, ritmo(plano), plano.getFolgas()).stream()
                .collect(Collectors.groupingBy(d -> d, TreeMap::new, Collectors.counting()));
        Iterator<Chave> proximo = livres.iterator();
        vagas.forEach((dia, total) -> {
            long sobram = total - (dia.equals(hoje) ? feitosHoje : 0) - agenda.getOrDefault(dia, List.of()).size();
            for (long i = 0; i < sobram && proximo.hasNext(); i++) {
                agenda.computeIfAbsent(dia, d -> new ArrayList<>()).add(proximo.next());
            }
        });
        return agenda;
    }

    /** O plano dia a dia, para o calendário. Sem data de prova, a lista vem vazia. */
    public AgendaDTO agenda(String slug, Usuario usuario) {
        Trilha trilha = buscarTrilha(slug);
        PlanoTrilha plano = plano(slug, usuario);
        LocalDate hoje = TrilhaCalendario.hoje();
        LocalDate prova = plano.getDataProva();
        if (prova == null || !prova.isAfter(hoje)) return new AgendaDTO(hoje, prova, List.of());

        Map<Chave, List<String>> baterias = baterias(trilha);
        Map<String, HistoricoQuestoes> historico = historico(usuario, baterias.values());
        List<Chave> semTerminar = pendentes(baterias, historico);
        Map<LocalDate, List<Chave>> feitos = baterias.keySet().stream().filter(c -> !semTerminar.contains(c))
                .collect(Collectors.groupingBy(c -> diaDaUltimaResposta(baterias.get(c), historico)));
        SortedMap<LocalDate, List<Chave>> agenda = agenda(noPlano(semTerminar, plano),
                concluidosHoje(baterias, historico, hoje).size(), plano, hoje);
        Map<DayOfWeek, Integer> ritmo = ritmo(plano);

        List<AgendaDTO.Dia> dias = hoje.minusDays(DIAS_JA_ESTUDADOS).datesUntil(prova).map(dia -> {
            List<AgendaDTO.Tema> temas = Stream.of(feitos, agenda)
                    .flatMap(m -> m.getOrDefault(dia, List.of()).stream().map(c -> new AgendaDTO.Tema(
                            c.disciplina().slug(), c.disciplina().titulo(), c.tema().slug(), c.tema().titulo(),
                            baterias.get(c).size(), respondidas(baterias.get(c), historico), m == feitos,
                            m == agenda && dia.equals(plano.getMovidos().get(nomeDoTema(c)))))).toList();
            AgendaDTO.Tipo tipo = !temas.isEmpty() ? AgendaDTO.Tipo.ESTUDO
                    : plano.getFolgas().contains(dia) ? AgendaDTO.Tipo.FOLGA
                    : !ritmo.containsKey(dia.getDayOfWeek()) ? AgendaDTO.Tipo.LIVRE : AgendaDTO.Tipo.REVISAO;
            return new AgendaDTO.Dia(dia, tipo, temas);
        }).toList();
        return new AgendaDTO(hoje, prova, dias);
    }

    public void moverTema(String slug, String disciplinaSlug, String temaSlug, Usuario usuario, LocalDate dia) {
        String tema = nomeDoTema(buscarTema(buscarTrilha(slug), disciplinaSlug, temaSlug));
        PlanoTrilha plano = planoComData(slug, usuario);
        if (dia == null) {
            plano.getMovidos().remove(tema);
        } else {
            conferirDia(dia, plano);
            plano.getMovidos().put(tema, dia);
            // Quem põe um tema em uma folga quer estudar nesse dia
            plano.getFolgas().remove(dia);
        }
        planoRepository.save(plano);
    }

    public void marcarFolga(String slug, Usuario usuario, FolgaDTO dto) {
        buscarTrilha(slug);
        PlanoTrilha plano = planoComData(slug, usuario);
        if (dto.de() == null || dto.ate() == null || dto.ate().isBefore(dto.de())) {
            throw invalido("Informe o primeiro e o último dia da folga.");
        }
        conferirDia(dto.de(), plano);
        conferirDia(dto.ate(), plano);
        Set<LocalDate> dias = dto.de().datesUntil(dto.ate().plusDays(1)).collect(Collectors.toSet());
        if (dto.folga()) {
            plano.getFolgas().addAll(dias);
            // As que já passaram só servem para não contar como falta; as antigas podem sair
            LocalDate hoje = TrilhaCalendario.hoje();
            plano.getFolgas().removeIf(d -> d.isBefore(hoje.minusDays(DIAS_JA_ESTUDADOS)));
            if (plano.getFolgas().stream().filter(d -> !d.isBefore(hoje)).count() > MAXIMO_DE_FOLGAS) {
                throw invalido("O plano aceita até " + MAXIMO_DE_FOLGAS + " dias de folga.");
            }
            plano.getMovidos().values().removeIf(dias::contains);
        } else {
            plano.getFolgas().removeAll(dias);
        }
        planoRepository.save(plano);
    }

    private PlanoTrilha planoComData(String slug, Usuario usuario) {
        PlanoTrilha plano = plano(slug, usuario);
        if (plano.getDataProva() == null) throw invalido("Informe a data da prova antes de mudar o calendário.");
        return plano;
    }

    private static void conferirDia(LocalDate dia, PlanoTrilha plano) {
        if (dia.isBefore(TrilhaCalendario.hoje()) || !dia.isBefore(plano.getDataProva())) {
            throw invalido("Escolha um dia de hoje até a véspera da prova.");
        }
    }

    private static LocalDate diaDaUltimaResposta(List<String> ids, Map<String, HistoricoQuestoes> historico) {
        return ids.stream().map(id -> historico.get(id).getUltimaResolucao()).filter(Objects::nonNull)
                .map(TrilhaCalendario::dia).max(Comparator.naturalOrder()).orElse(LocalDate.MIN);
    }

    /** Conta desde a última resposta na trilha ou desde a última mudança no plano, a que for mais recente. */
    private static int faltas(PlanoTrilha plano, Collection<HistoricoQuestoes> historico, LocalDate hoje,
                              Map<DayOfWeek, Integer> ritmo) {
        LocalDate ultima = Stream.concat(
                        historico.stream().map(HistoricoQuestoes::getUltimaResolucao)
                                .filter(Objects::nonNull).map(TrilhaCalendario::dia),
                        Stream.ofNullable(plano.getAtualizadoEm()))
                .max(Comparator.naturalOrder()).orElse(null);
        return TrilhaCalendario.diasPerdidos(ultima, hoje, ritmo, plano.getFolgas());
    }

    /** O tema concluído com pior resultado que já é hora de refazer. Um por dia, para não tomar o lugar dos novos. */
    private Reforco reforco(Map<Chave, List<String>> baterias, Map<String, HistoricoQuestoes> historico,
                            PlanoTrilha plano, LocalDate hoje) {
        return noPlano(List.copyOf(baterias.keySet()), plano).stream()
                .filter(c -> baterias.get(c).stream().allMatch(id ->
                        historico.containsKey(id) && historico.get(id).getUltimaResolucao() != null))
                .filter(c -> TrilhaCalendario.deveReforcar(acertos(baterias.get(c), historico), baterias.get(c).size(),
                        baterias.get(c).stream().map(id -> TrilhaCalendario.dia(historico.get(id).getUltimaResolucao()))
                                .min(Comparator.naturalOrder()).orElseThrow(), hoje))
                .min(Comparator.comparingDouble(c ->
                        (double) acertos(baterias.get(c), historico) / baterias.get(c).size()))
                .map(c -> new Reforco(c.disciplina().slug(), c.disciplina().titulo(), c.tema().slug(), c.tema().titulo(),
                        acertos(baterias.get(c), historico), baterias.get(c).size()))
                .orElse(null);
    }

    // Só a primeira resposta conta: rever hoje um tema antigo não o torna concluído hoje.
    private List<Chave> concluidosHoje(Map<Chave, List<String>> baterias, Map<String, HistoricoQuestoes> historico,
                                       LocalDate hoje) {
        return baterias.entrySet().stream()
                .filter(e -> historico.keySet().containsAll(e.getValue()) && concluidoHoje(e.getValue(), historico, hoje))
                .map(Map.Entry::getKey).toList();
    }

    private boolean concluidoHoje(List<String> ids, Map<String, HistoricoQuestoes> historico, LocalDate hoje) {
        return ids.stream().map(historico::get).anyMatch(h -> h.getTentativas() == 1
                && h.getUltimaResolucao() != null && hoje.equals(TrilhaCalendario.dia(h.getUltimaResolucao())));
    }

    /**
     * Questões e cartões de disciplinas variadas, para a página de quem não tem conta. São sempre os
     * mesmos, para a rota pública não servir para baixar o acervo. Por isso a resolução, que é Premium,
     * pode ir junto.
     */
    public DemonstracaoDTO demonstracao(String slug) {
        Baterias baterias = carregarBaterias(buscarTrilha(slug));
        List<Chave> temas = pendentes(baterias.ids(), Map.of());
        List<Disciplina> disciplinas = variar(temas.stream().map(Chave::disciplina).distinct().toList());

        // Uma questão por disciplina; trilha com poucas disciplinas completa com outros temas
        List<String> ids = Stream.concat(
                        disciplinas.stream().flatMap(d -> paraVisitantes(baterias, temas, d).limit(1)),
                        disciplinas.stream().flatMap(d -> paraVisitantes(baterias, temas, d)))
                .distinct().limit(ITENS_NA_DEMONSTRACAO).toList();
        return new DemonstracaoDTO(carregarQuestoes(ids), flashcardService.amostra(
                slug, variar(buscarTrilha(slug).disciplinas()), ITENS_NA_DEMONSTRACAO));
    }

    /** Questões sem imagem da disciplina, primeiro as que têm resolução. */
    private Stream<String> paraVisitantes(Baterias baterias, List<Chave> temas, Disciplina disciplina) {
        return temas.stream().filter(c -> c.disciplina() == disciplina)
                .flatMap(c -> baterias.ids().get(c).stream()).filter(id -> !baterias.comImagem().contains(id))
                .sorted(Comparator.comparing(id -> !baterias.comResolucao().contains(id)));
    }

    /** Uma disciplina de cada grupo primeiro, como as áreas do ENEM; depois as outras, na mesma ordem. */
    private List<Disciplina> variar(List<Disciplina> disciplinas) {
        Set<String> grupos = new HashSet<>();
        return Stream.concat(disciplinas.stream().filter(d -> grupos.add(d.grupo())).toList().stream(),
                disciplinas.stream()).distinct().toList();
    }

    public TrilhaDTO resumo(String slug, Usuario usuario) {
        Trilha trilha = buscarTrilha(slug);
        Map<Chave, List<String>> baterias = baterias(trilha);
        Map<String, HistoricoQuestoes> historico = historico(usuario, baterias.values());
        List<Chave> pendentes = pendentes(baterias, historico);
        LocalDate hoje = TrilhaCalendario.hoje();
        PlanoTrilha plano = plano(slug, usuario);
        LocalDate dataProva = plano.getDataProva();
        List<Chave> aEstudar = noPlano(pendentes, plano);
        Map<DayOfWeek, Integer> ritmo = ritmo(plano);
        List<LocalDate> datas = dataProva == null ? List.of()
                : TrilhaCalendario.distribuir(aEstudar.size(), hoje, dataProva, ritmo, plano.getFolgas());
        List<Chave> proximos = dataProva == null ? aEstudar
                : agenda(aEstudar, 0, plano, hoje).values().stream().flatMap(List::stream).toList();

        List<DisciplinaResumo> disciplinas = new ArrayList<>();
        for (Disciplina disciplina : trilha.disciplinas()) {
            List<Chave> temas = baterias.keySet().stream().filter(c -> c.disciplina() == disciplina).toList();
            if (temas.isEmpty()) continue;
            List<String> ids = temas.stream().flatMap(c -> baterias.get(c).stream()).toList();
            disciplinas.add(new DisciplinaResumo(
                    disciplina.slug(), disciplina.titulo(), disciplina.grupo(), disciplina.questoesNaProva(), ids.size(),
                    respondidas(ids, historico), acertos(ids, historico), temas.size(),
                    (int) temas.stream().filter(c -> !pendentes.contains(c)).count()));
        }

        return new TrilhaDTO(
                slug, trilha.titulo(), dataProva, plano.getDias(), plano.getMinutos(), plano.getNiveis(),
                disciplinas.stream().mapToInt(DisciplinaResumo::totalQuestoes).sum(),
                disciplinas.stream().mapToInt(DisciplinaResumo::respondidas).sum(),
                disciplinas.stream().mapToInt(DisciplinaResumo::acertos).sum(),
                idsParaRevisar(historico.values(), hoje).size(),
                baterias.size(), baterias.size() - pendentes.size(),
                dataProva == null ? null : temasPorDia(datas, ritmo),
                nosProximosDias(datas, hoje), faltaTempo(aEstudar.size(), hoje, plano),
                proximos.stream().limit(3).map(c -> new ProximoTema(
                        c.disciplina().slug(), c.disciplina().titulo(), c.tema().slug(), c.tema().titulo())).toList(),
                disciplinas);
    }

    public DisciplinaTrilhaDTO detalharDisciplina(String slug, String disciplinaSlug, Usuario usuario) {
        Trilha trilha = buscarTrilha(slug);
        Disciplina disciplina = buscarDisciplina(trilha, disciplinaSlug);
        Map<Chave, List<String>> baterias = baterias(trilha);
        Map<String, HistoricoQuestoes> historico = historico(usuario, baterias.values());

        // O calendário considera a trilha inteira, não só esta disciplina.
        PlanoTrilha plano = plano(slug, usuario);
        List<Chave> pendentes = noPlano(pendentes(baterias, historico), plano);
        Map<Chave, LocalDate> datas = new HashMap<>();
        if (plano.getDataProva() != null) {
            LocalDate hoje = TrilhaCalendario.hoje();
            agenda(pendentes, concluidosHoje(baterias, historico, hoje).size(), plano, hoje)
                    .forEach((dia, doDia) -> doDia.forEach(c -> datas.put(c, dia)));
        }

        List<Chave> temas = baterias.keySet().stream().filter(c -> c.disciplina() == disciplina).toList();
        Set<String> aulas = aulaRepository.findAllById(temas.stream().map(c -> chaveAula(slug, c)).toList())
                .stream().map(AulaTrilha::getId).collect(Collectors.toSet());

        return new DisciplinaTrilhaDTO(
                disciplina.slug(), disciplina.titulo(), disciplina.questoesNaProva(),
                disciplina.lei(), disciplina.leiUrl(),
                temas.stream().filter(pendentes::contains).findFirst().map(c -> c.tema().slug()).orElse(null),
                temas.stream().map(c -> {
                    List<String> ids = baterias.get(c);
                    return new TemaResumo(
                            c.tema().slug(), c.tema().titulo(), c.tema().baseLegal(), ids.size(),
                            respondidas(ids, historico), acertos(ids, historico),
                            aulas.contains(chaveAula(slug, c)),
                            datas.get(c),
                            plano.getPulados().contains(nomeDoTema(c)));
                }).toList());
    }

    public TemaDetalheDTO detalharTema(String slug, String disciplinaSlug, String temaSlug, Usuario usuario) {
        Trilha trilha = buscarTrilha(slug);
        Chave chave = buscarTema(trilha, disciplinaSlug, temaSlug);
        Disciplina disciplina = chave.disciplina();
        Map<Chave, List<String>> baterias = baterias(trilha);
        List<String> ids = baterias.get(chave);
        if (ids == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Este tema ainda não tem questões.");
        }

        Map<String, Boolean> resultados = new HashMap<>();
        historico(usuario, List.of(ids)).forEach((id, h) -> resultados.put(id, acertou(h)));

        List<Chave> ordem = baterias.keySet().stream().filter(c -> c.disciplina() == disciplina).toList();
        int posicao = ordem.indexOf(chave);

        return new TemaDetalheDTO(
                chave.tema().slug(), chave.tema().titulo(), disciplina.titulo(), chave.tema().baseLegal(),
                disciplina.lei(), disciplina.leiUrl(),
                aulaRepository.findById(chaveAula(slug, chave)).orElse(null),
                carregarQuestoes(ids, usuario), resultados,
                posicao + 1 < ordem.size() ? ordem.get(posicao + 1).tema().slug() : null,
                flashcardService.contar(slug, disciplinaSlug, temaSlug));
    }

    public List<Questao> questoesParaRevisar(String slug, Usuario usuario) {
        Map<String, HistoricoQuestoes> historico = historico(usuario, baterias(buscarTrilha(slug)).values());
        return carregarQuestoes(idsParaRevisar(historico.values(), TrilhaCalendario.hoje()), usuario);
    }

    /**
     * Sorteia as questões de um simulado, na ordem dos blocos da prova. "anteriores" são as questões
     * dos simulados que o aluno já gerou nesta trilha, mesmo sem entregar.
     */
    List<String> sortearProva(String slug, Prova prova, Usuario usuario, List<String> anteriores) {
        Map<String, List<String>> acervo = carregarBaterias(buscarTrilha(slug)).acervo().entrySet().stream()
                .collect(Collectors.toMap(e -> e.getKey().slug(), Map.Entry::getValue));

        Map<String, Integer> usos = new HashMap<>();
        historico(usuario, acervo.values()).keySet().forEach(id -> usos.merge(id, 1, Integer::sum));
        anteriores.forEach(id -> usos.merge(id, 1, Integer::sum));

        Random random = new Random();
        List<String> questoes = prova.blocos().stream()
                .flatMap(bloco -> TrilhaProva.sortear(bloco, acervo, usos, random).stream())
                .toList();
        if (questoes.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Esta trilha ainda não tem questões.");
        }
        return questoes;
    }

    Prova buscarProva(String slug, String prova) {
        return TrilhaProva.buscar(slug, prova)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Simulado não encontrado."));
    }

    public ProvaDTO montarProva(String slug, Simulado simulado, Usuario usuario) {
        Trilha trilha = buscarTrilha(slug);
        Prova prova = buscarProva(slug, simulado.getProva());
        List<Questao> questoes = new ArrayList<>();
        List<ProvaDTO.Item> itens = new ArrayList<>();
        for (Questao questao : carregarQuestoes(simulado.getQuestoes(), usuario)) {
            // Simulado gerado antes de a banca anular a questão
            if (questao.isAnulada()) continue;
            // Questão de fora da trilha só aparece se o aluno a incluiu na mão; ela não conta para a prova.
            TrilhaCatalogo.identificarDisciplina(
                    trilha, questao.getDisciplina(), questao.getTopicos()).ifPresent(disciplina -> {
                Tema tema = TrilhaCatalogo.classificar(disciplina, questao.getTopicos(), questao.getEnunciado());
                questoes.add(questao);
                itens.add(new ProvaDTO.Item(
                        questao.getId(), disciplina.slug(), disciplina.titulo(), tema.slug(), tema.titulo()));
            });
        }
        return new ProvaDTO(simulado.getId(), simulado.getNome(), simulado.getDificuldade(),
                // Na prova real, uma questão anulada não encurta o tempo
                simulado.getCor() != null ? prova.minutos() : prova.minutosPara(questoes.size()),
                prova.acertosPara(questoes.size()), simulado.getCor(), questoes, itens);
    }

    /** Sem data, apaga o plano. Os temas pulados continuam: eles valem com ou sem plano. */
    public void salvarPlano(String slug, Usuario usuario, PlanoTrilhaDTO dto) {
        Trilha trilha = buscarTrilha(slug);
        PlanoTrilha plano = new PlanoTrilha(usuario.getId(), slug);
        if (dto.dataProva() != null) preencher(plano, trilha, dto);
        PlanoTrilha anterior = plano(slug, usuario);
        plano.setPulados(anterior.getPulados());
        if (dto.dataProva() != null) {
            plano.setFolgas(anterior.getFolgas());
            plano.setMovidos(anterior.getMovidos());
        }
        if (plano.getDataProva() == null && plano.getPulados().isEmpty()) planoRepository.deleteById(plano.getId());
        else planoRepository.save(plano);
    }

    /** O aluno já sabe o tema e não quer vê-lo no plano, ou mudou de ideia. */
    public void pularTema(String slug, String disciplinaSlug, String temaSlug, Usuario usuario, boolean pular) {
        String tema = nomeDoTema(buscarTema(buscarTrilha(slug), disciplinaSlug, temaSlug));
        PlanoTrilha plano = plano(slug, usuario);
        if (plano.getId() == null) plano = new PlanoTrilha(usuario.getId(), slug);
        if (pular ? plano.getPulados().add(tema) : plano.getPulados().remove(tema)) planoRepository.save(plano);
    }

    public List<MateriaDTO> materias(String slug) {
        Trilha trilha = buscarTrilha(slug);
        Map<Disciplina, Long> temas = baterias(trilha).keySet().stream()
                .collect(Collectors.groupingBy(Chave::disciplina, Collectors.counting()));
        return trilha.disciplinas().stream().filter(temas::containsKey)
                .map(d -> new MateriaDTO(d.slug(), d.titulo(), d.grupo(), temas.get(d).intValue())).toList();
    }

    /** Como fica o plano para quem ainda não tem conta. Só títulos: as questões ficam para depois do cadastro. */
    public PreviaPlanoDTO previaDoPlano(String slug, PlanoTrilhaDTO dto) {
        Trilha trilha = buscarTrilha(slug);
        PlanoTrilha plano = new PlanoTrilha();
        preencher(plano, trilha, dto);
        LocalDate hoje = TrilhaCalendario.hoje();
        LocalDate dataProva = plano.getDataProva();
        Map<DayOfWeek, Integer> ritmo = ritmo(plano);
        Map<Chave, List<String>> baterias = baterias(trilha);
        List<Chave> temas = noPlano(pendentes(baterias, Map.of()), plano);
        List<LocalDate> datas = TrilhaCalendario.distribuir(temas.size(), hoje, dataProva, ritmo, Set.of());
        Set<LocalDate> estudo = Set.copyOf(TrilhaCalendario.diasDeEstudo(hoje, dataProva, ritmo, Set.of()));

        LocalDate fim = hoje.plusDays(DIAS_NA_PREVIA);
        List<PreviaPlanoDTO.Dia> semana = hoje.datesUntil(fim.isBefore(dataProva) ? fim : dataProva).map(dia -> {
            int primeiro = datas.indexOf(dia);
            int total = primeiro < 0 ? 0 : datas.lastIndexOf(dia) - primeiro + 1;
            return new PreviaPlanoDTO.Dia(dia, !estudo.contains(dia), total,
                    temas.stream().skip(Math.max(primeiro, 0)).limit(Math.min(total, TEMAS_POR_DIA_NA_PREVIA))
                            .map(c -> new PreviaPlanoDTO.Tema(
                                    c.disciplina().titulo(), c.tema().titulo(), baterias.get(c).size()))
                            .toList());
        }).toList();
        return new PreviaPlanoDTO(slug, dataProva, (int) ChronoUnit.DAYS.between(hoje, dataProva), temas.size(),
                temasPorDia(datas, ritmo), nosProximosDias(datas, hoje), faltaTempo(temas.size(), hoje, plano),
                datas.isEmpty() ? null : datas.get(datas.size() - 1), semana);
    }

    /** Confere as escolhas do aluno e passa para o plano. */
    private void preencher(PlanoTrilha plano, Trilha trilha, PlanoTrilhaDTO dto) {
        LocalDate hoje = TrilhaCalendario.hoje();
        // O limite evita percorrer séculos de calendário por causa de um ano digitado errado
        if (dto.dataProva() == null || !dto.dataProva().isAfter(hoje) || dto.dataProva().isAfter(hoje.plusYears(5))) {
            throw invalido("A data da prova precisa ser futura, em até 5 anos.");
        }
        plano.setDataProva(dto.dataProva());
        plano.setAtualizadoEm(hoje);

        List<Integer> dias = dto.dias() == null ? List.of() : dto.dias();
        if (dto.minutos() != null) {
            if (dto.minutos().size() != 7 || dto.minutos().stream().anyMatch(m -> m == null || m < 0 || m > 1440)
                    || dto.minutos().stream().allMatch(m -> m == 0)) {
                throw invalido("Informe os minutos de segunda a domingo, com pelo menos um dia de estudo.");
            }
            plano.setMinutos(dto.minutos());
            dias = IntStream.rangeClosed(1, 7).filter(d -> dto.minutos().get(d - 1) > 0).boxed().toList();
        }
        if (dias.stream().anyMatch(d -> d == null || d < 1 || d > 7)) {
            throw invalido("Os dias vão de 1 (segunda) a 7 (domingo).");
        }
        dias = dias.stream().distinct().sorted().toList();
        plano.setDias(dias.isEmpty() || dias.size() == 7 ? null : dias);

        Map<String, Nivel> niveis = new HashMap<>();
        if (dto.niveis() != null) {
            trilha.disciplinas().forEach(d -> {
                Nivel nivel = dto.niveis().get(d.slug());
                if (nivel != null && nivel != Nivel.MEDIO) niveis.put(d.slug(), nivel);
            });
        }
        if (materias(trilha.slug()).stream().map(MateriaDTO::slug).allMatch(m -> niveis.get(m) == Nivel.PULAR)) {
            throw invalido("Deixe pelo menos uma matéria no plano.");
        }
        plano.setNiveis(niveis);
    }

    private static ResponseStatusException invalido(String mensagem) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, mensagem);
    }

    /** Quantos temas cabem em cada dia de estudo da semana. Sem o tempo, todos valem o mesmo. */
    private static Map<DayOfWeek, Integer> ritmo(PlanoTrilha plano) {
        Map<DayOfWeek, Integer> ritmo = new EnumMap<>(DayOfWeek.class);
        for (DayOfWeek dia : DayOfWeek.values()) {
            if (plano.getDias() != null && !plano.getDias().contains(dia.getValue())) continue;
            ritmo.put(dia, plano.getMinutos() == null ? 1
                    : TrilhaCalendario.temasNoTempo(plano.getMinutos().get(dia.getValue() - 1)));
        }
        return ritmo;
    }

    /**
     * Tira do plano o que o aluno pulou. Se ele disse como vai em alguma matéria, mistura todas: quanto maior o
     * peso na prova e a dificuldade do aluno, mais cedo e mais vezes a matéria aparece.
     */
    private static List<Chave> noPlano(List<Chave> pendentes, PlanoTrilha plano) {
        Stream<Chave> temas = pendentes.stream()
                .filter(c -> nivel(plano, c) != Nivel.PULAR && !plano.getPulados().contains(nomeDoTema(c)));
        if (plano.getNiveis().values().stream().allMatch(n -> n == Nivel.PULAR)) return temas.toList();
        return temas.sorted(Comparator.comparingDouble(c -> (posicaoNaDisciplina(c) + 1.0)
                / (Math.max(1, c.disciplina().questoesNaProva()) * prioridade(plano, c)))).toList();
    }

    private static Nivel nivel(PlanoTrilha plano, Chave chave) {
        return plano.getNiveis().getOrDefault(chave.disciplina().slug(), Nivel.MEDIO);
    }

    private static double prioridade(PlanoTrilha plano, Chave chave) {
        return switch (nivel(plano, chave)) {
            case FRACO -> 2;
            case BOM -> 0.5;
            default -> 1;
        };
    }

    private static String nomeDoTema(Chave chave) {
        return chave.disciplina().slug() + "/" + chave.tema().slug();
    }

    /** Null quando a quantidade muda conforme o dia da semana. */
    private static Integer temasPorDia(List<LocalDate> datas, Map<DayOfWeek, Integer> ritmo) {
        if (Set.copyOf(ritmo.values()).size() > 1) return null;
        return datas.isEmpty() ? 0 : datas.lastIndexOf(datas.get(0)) + 1;
    }

    private static int nosProximosDias(List<LocalDate> datas, LocalDate hoje) {
        return (int) datas.stream().filter(d -> d.isBefore(hoje.plusDays(DIAS_NA_PREVIA))).count();
    }

    /** O aluno disse quanto tempo tem, e ele não dá para todos os temas. */
    private static boolean faltaTempo(int temas, LocalDate hoje, PlanoTrilha plano) {
        if (plano.getDataProva() == null || plano.getMinutos() == null) return false;
        Map<DayOfWeek, Integer> ritmo = ritmo(plano);
        return temas > TrilhaCalendario.quantosCabem(
                TrilhaCalendario.diasDeEstudo(hoje, plano.getDataProva(), ritmo, plano.getFolgas()), ritmo);
    }

    public AulaTrilha salvarAula(String slug, String disciplinaSlug, String temaSlug, AulaTrilhaDTO dto) {
        buscarTema(buscarTrilha(slug), disciplinaSlug, temaSlug);
        return aulaRepository.save(new AulaTrilha(
                slug, disciplinaSlug, temaSlug, dto.videoId(), dto.titulo(), dto.canal()));
    }

    private Trilha buscarTrilha(String slug) {
        return TrilhaCatalogo.buscar(slug)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Trilha não encontrada."));
    }

    private Disciplina buscarDisciplina(Trilha trilha, String disciplinaSlug) {
        return trilha.disciplina(disciplinaSlug)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Disciplina não encontrada."));
    }

    private Chave buscarTema(Trilha trilha, String disciplinaSlug, String temaSlug) {
        Disciplina disciplina = buscarDisciplina(trilha, disciplinaSlug);
        return disciplina.tema(temaSlug).map(t -> new Chave(disciplina, t))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Tema não encontrado."));
    }

    /** Prepara as trilhas quando a API inicia e a cada hora, para nenhum aluno esperar a leitura do acervo. */
    @Scheduled(initialDelay = 5, fixedDelay = 3600, timeUnit = TimeUnit.SECONDS)
    void atualizarCache() {
        for (Trilha trilha : TrilhaCatalogo.todas()) {
            if (cache.containsKey(trilha.slug())) cache.put(trilha.slug(), lerAcervo(trilha));
            else carregarBaterias(trilha);
        }
    }

    // computeIfAbsent faz dois acessos simultâneos à mesma trilha esperarem uma leitura só
    private Baterias carregarBaterias(Trilha trilha) {
        return cache.computeIfAbsent(trilha.slug(), slug -> lerAcervo(trilha));
    }

    /** Ids das questões de cada tema, na ordem do catálogo. Temas sem questão ficam de fora. */
    private Baterias lerAcervo(Trilha trilha) {
        Query query = new Query(Criteria.where("instituicao").in(trilha.instituicoes()).and("anulada").ne(true));
        query.fields().include("disciplina", "topicos", "enunciado", "ano");

        // Provas mais recentes primeiro; o id desempata para a bateria não mudar entre acessos.
        List<Questao> questoes = mongoTemplate.find(query, Questao.class).stream()
                .sorted(Comparator.comparing((Questao q) -> q.getAno() == null ? "" : q.getAno()).reversed()
                        .thenComparing(Questao::getId))
                .toList();

        Map<Chave, List<String>> encontradas = new HashMap<>();
        Map<Disciplina, List<String>> acervo = new HashMap<>();
        for (Questao questao : questoes) {
            TrilhaCatalogo.identificarDisciplina(
                    trilha, questao.getDisciplina(), questao.getTopicos()).ifPresent(disciplina -> {
                Tema tema = TrilhaCatalogo.classificar(disciplina, questao.getTopicos(), questao.getEnunciado());
                List<String> bateria = encontradas.computeIfAbsent(new Chave(disciplina, tema), c -> new ArrayList<>());
                if (bateria.size() < QUESTOES_POR_TEMA) bateria.add(questao.getId());
                acervo.computeIfAbsent(disciplina, d -> new ArrayList<>()).add(questao.getId());
            });
        }

        Map<Chave, List<String>> ordenadas = new LinkedHashMap<>();
        for (Disciplina disciplina : trilha.disciplinas()) {
            Stream.concat(disciplina.temas().stream(), Stream.of(TrilhaCatalogo.OUTROS))
                    .map(t -> new Chave(disciplina, t))
                    .filter(encontradas::containsKey)
                    .forEach(c -> ordenadas.put(c, encontradas.get(c)));
        }
        Set<String> comImagem = questoes.stream()
                .filter(q -> q.getEnunciado() != null && q.getEnunciado().contains("!["))
                .map(Questao::getId).collect(Collectors.toSet());
        // Só os ids: trazer o texto das resoluções pesaria na memória
        Query resolvidas = new Query(Criteria.where("instituicao").in(trilha.instituicoes())
                .and("resolucaoTexto").nin(null, ""));
        resolvidas.fields().include("id");
        Set<String> comResolucao = mongoTemplate.find(resolvidas, Questao.class).stream()
                .map(Questao::getId).collect(Collectors.toSet());
        return new Baterias(ordenadas, acervo, comImagem, comResolucao);
    }

    private Map<Chave, List<String>> baterias(Trilha trilha) {
        return carregarBaterias(trilha).ids();
    }

    /**
     * Temas com questão sem resposta, começando pelas disciplinas que mais caem na prova.
     * Disciplinas de mesmo peso se alternam, para não estudar uma inteira antes de ver a próxima.
     */
    private List<Chave> pendentes(Map<Chave, List<String>> baterias, Map<String, HistoricoQuestoes> historico) {
        return baterias.entrySet().stream()
                .filter(e -> !historico.keySet().containsAll(e.getValue()))
                .map(Map.Entry::getKey)
                .sorted(Comparator.comparingInt((Chave c) -> c.disciplina().questoesNaProva()).reversed()
                        .thenComparingInt(TrilhaService::posicaoNaDisciplina))
                .toList();
    }

    private static int posicaoNaDisciplina(Chave chave) {
        int posicao = chave.disciplina().temas().indexOf(chave.tema());
        return posicao >= 0 ? posicao : Integer.MAX_VALUE; // "Outros temas" fica por último
    }

    /** Plano do aluno na trilha; sem data quando ele ainda não marcou a prova. */
    private PlanoTrilha plano(String slug, Usuario usuario) {
        return planoRepository.findById(PlanoTrilha.chave(usuario.getId(), slug)).orElseGet(PlanoTrilha::new);
    }

    private String chaveAula(String slug, Chave chave) {
        return AulaTrilha.chave(slug, chave.disciplina().slug(), chave.tema().slug());
    }

    private int respondidas(List<String> ids, Map<String, HistoricoQuestoes> historico) {
        return (int) ids.stream().filter(historico::containsKey).count();
    }

    private int acertos(List<String> ids, Map<String, HistoricoQuestoes> historico) {
        return (int) ids.stream().filter(id -> acertou(historico.get(id))).count();
    }

    private Map<String, HistoricoQuestoes> historico(Usuario usuario, Collection<List<String>> ids) {
        List<String> todos = ids.stream().flatMap(List::stream).toList();
        return historicoRepository.findByUsuarioIdAndQuestaoIdIn(usuario.getId(), todos).stream()
                .collect(Collectors.toMap(HistoricoQuestoes::getQuestaoId, h -> h, (a, b) -> a));
    }

    private List<String> idsParaRevisar(Collection<HistoricoQuestoes> historico, LocalDate hoje) {
        return historico.stream()
                .filter(h -> h.getUltimaResolucao() != null)
                .filter(h -> TrilhaCalendario.deveRevisar(h.getStatusAtual(), h.getErros(), h.getAcertos(),
                        TrilhaCalendario.dia(h.getUltimaResolucao()), hoje))
                .sorted(Comparator.comparing(HistoricoQuestoes::getUltimaResolucao))
                .map(HistoricoQuestoes::getQuestaoId)
                .toList();
    }

    private List<Questao> carregarQuestoes(List<String> ids, Usuario usuario) {
        List<Questao> questoes = carregarQuestoes(ids);
        if (!usuario.isPremium()) ocultarResolucao(questoes);
        return questoes;
    }

    private List<Questao> carregarQuestoes(List<String> ids) {
        Map<String, Questao> porId = questaoRepository.findAllById(ids).stream()
                .collect(Collectors.toMap(Questao::getId, q -> q));
        return ids.stream().map(porId::get).filter(Objects::nonNull).toList();
    }

    // A resolução é Premium: não sai do servidor para quem não assina
    private void ocultarResolucao(List<Questao> questoes) {
        questoes.forEach(q -> {
            q.setResolucaoTexto(null);
            q.setResolucaoVideoId(null);
        });
    }

    private boolean acertou(HistoricoQuestoes historico) {
        return historico != null && "ACERTOU".equals(historico.getStatusAtual());
    }
}
