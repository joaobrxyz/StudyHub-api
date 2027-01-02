package com.example.studyhub.service;

import com.example.studyhub.dto.AgendaDTO;
import com.example.studyhub.dto.AulaTrilhaDTO;
import com.example.studyhub.dto.DemonstracaoDTO;
import com.example.studyhub.dto.DisciplinaTrilhaDTO;
import com.example.studyhub.dto.DisciplinaTrilhaDTO.TemaResumo;
import com.example.studyhub.dto.FolgaDTO;
import com.example.studyhub.dto.MateriaDTO;
import com.example.studyhub.dto.PlanoDoDiaDTO;
import com.example.studyhub.dto.PlanoDoDiaDTO.Ajuste;
import com.example.studyhub.dto.PlanoDoDiaDTO.Reforco;
import com.example.studyhub.dto.PlanoDoDiaDTO.TemaDoDia;
import com.example.studyhub.dto.PlanoTrilhaDTO;
import com.example.studyhub.dto.PreviaPlanoDTO;
import com.example.studyhub.dto.ProgressoTrilhaDTO;
import com.example.studyhub.dto.ProvaDTO;
import com.example.studyhub.dto.SemestreDTO;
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
import com.example.studyhub.service.SimuladosDoPlano.Marcado;
import com.example.studyhub.service.SimuladosDoPlano.Situacao;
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
import java.util.Collections;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Random;
import java.util.Set;
import java.util.SortedMap;
import java.util.SortedSet;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;

@Service
public class TrilhaService {

    private static final String ENEM = "enem";

    static final int QUESTOES_POR_TEMA = 10;
    private static final int TEMAS_NO_PLANO_DO_DIA = 6;
    private static final int MINIMO_NO_SIMULADO_DO_CURSO = 5;
    private static final int MAXIMO_NO_SIMULADO_DO_CURSO = 60;
    private static final int ITENS_NA_DEMONSTRACAO = 5;
    private static final int DIAS_NA_PREVIA = 7;
    private static final int DIAS_JA_ESTUDADOS = 35;
    private static final int MAXIMO_DE_FOLGAS = 60;
    private static final int TEMAS_POR_DIA_NA_PREVIA = 4;
    private static final int REFORCOS_NA_RETA_FINAL = 3;
    private static final int DIAS_COM_AVISO_DE_AJUSTE = 3;

    @Autowired
    private MongoTemplate mongoTemplate;

    @Autowired
    private ParametrosTri parametrosTri;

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

    @Autowired
    private SimuladosDoPlano simuladosDoPlano;

    // Guarda só os ids por tema: classificar o acervo a cada acesso seria caro na instância atual.
    // "acervo" tem todas as questões de cada disciplina; "ids", só as que entram nos temas.
    private record Baterias(Map<Chave, List<String>> ids, Map<Disciplina, List<String>> acervo,
                            Set<String> comImagem, Set<String> comResolucao, Set<String> semTri) {}

    private record Chave(Disciplina disciplina, Tema tema) {}

    /** O plano com o que é calculado uma vez por pedido. "reta" é o primeiro dia sem tema novo. */
    private record Montagem(PlanoTrilha plano, Map<DayOfWeek, Integer> ritmo, LocalDate reta, Situacao simulados) {

        /** Folgas e dias de simulado, em que não entra tema novo. */
        Set<LocalDate> semTema() {
            return Stream.concat(plano.getFolgas().stream(), simulados.marcados().stream()
                    .filter(m -> m.ocupa(m.dia())).map(Marcado::dia)).collect(Collectors.toSet());
        }

        /** Curso superior: cada matéria tem a sua prova, e não há simulado nem reta final. */
        boolean semestre() {
            return plano.getMaterias() != null;
        }

        /** Prova da matéria. Sem data, vale o fim do plano. */
        LocalDate prova(Chave chave) {
            return plano.getProvas().getOrDefault(chave.disciplina().slug(), plano.getDataProva());
        }

        boolean naReta(LocalDate dia) {
            return reta != null && !dia.isBefore(reta);
        }

        AgendaDTO.Tipo tipo(LocalDate dia, boolean temTema) {
            if (temTema) return AgendaDTO.Tipo.ESTUDO;
            if (plano.getFolgas().contains(dia)) return AgendaDTO.Tipo.FOLGA;
            if (simulados.em(dia).isPresent()) return AgendaDTO.Tipo.SIMULADO;
            if (!semestre() && dia.equals(plano.getDataProva().minusDays(1))) return AgendaDTO.Tipo.VESPERA;
            if (!ritmo.containsKey(dia.getDayOfWeek())) return AgendaDTO.Tipo.LIVRE;
            return naReta(dia) ? AgendaDTO.Tipo.RETA_FINAL : AgendaDTO.Tipo.REVISAO;
        }
    }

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
            planos.add(planoDoDia(trilha, baterias, historico(usuario, baterias.values()), cartoes, hoje,
                    montar(trilha, prova, usuario)));
        }
        planos.sort(Comparator.comparing(PlanoDoDiaDTO::dataProva));
        return planos;
    }

    private PlanoDoDiaDTO planoDoDia(Trilha trilha, Map<Chave, List<String>> baterias,
                                     Map<String, HistoricoQuestoes> historico, Map<String, Integer> cartoes,
                                     LocalDate hoje, Montagem montagem) {
        PlanoTrilha plano = montagem.plano();
        LocalDate prova = plano.getDataProva();
        List<Chave> pendentes = noPlano(pendentes(baterias, historico), montagem);
        List<Chave> feitos = concluidosHoje(baterias, historico, hoje);
        SortedMap<LocalDate, List<Chave>> agenda = agenda(pendentes, feitos.size(), montagem, hoje);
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

        AgendaDTO.Tipo tipo = montagem.tipo(hoje, meta > 0);
        List<Marcado> marcados = montagem.simulados().marcados();
        AgendaDTO.Simulado simulado = montagem.simulados().em(hoje)
                .or(() -> marcados.stream().filter(m -> m.atrasado(hoje)).reduce((a, b) -> b))
                .map(TrilhaService::paraDTO).orElse(null);

        return new PlanoDoDiaDTO(trilha.slug(), prova,
                (int) ChronoUnit.DAYS.between(hoje, prova),
                meta, feitos.size(), idsParaRevisar(daRevisao(baterias, historico, plano), hoje).size(),
                cartoes.getOrDefault(trilha.slug(), 0),
                hoje.equals(proximoDia) || tipo == AgendaDTO.Tipo.SIMULADO ? null : proximoDia, temas,
                hoje.equals(proximoDia) ? faltas(plano, historico.values(), hoje, montagem.ritmo()) : 0,
                tipo == AgendaDTO.Tipo.SIMULADO || tipo == AgendaDTO.Tipo.VESPERA || !hoje.equals(proximoDia) && proximoDia != null
                        ? List.of() : reforcos(baterias, historico, montagem, hoje),
                tipo, simulado,
                montagem.naReta(hoje) ? pendentes.size() - agenda.values().stream().mapToInt(List::size).sum() : 0,
                ajuste(pendentes, montagem, hoje), montagem.semestre(),
                provas(trilha, plano).stream().filter(p -> !p.data().isBefore(hoje)).findFirst().orElse(null));
    }

    /** Provas do semestre que já têm data, da mais próxima para a mais distante. */
    private static List<AgendaDTO.Prova> provas(Trilha trilha, PlanoTrilha plano) {
        return plano.getProvas().entrySet().stream()
                .flatMap(e -> trilha.disciplina(e.getKey()).stream().map(d -> new AgendaDTO.Prova(e.getValue(), d.titulo())))
                .sorted(Comparator.comparing(AgendaDTO.Prova::data).thenComparing(AgendaDTO.Prova::materia)).toList();
    }

    /** O que o último simulado mudou. Aparece por alguns dias, enquanto ainda há tema para reordenar. */
    private static Ajuste ajuste(List<Chave> pendentes, Montagem montagem, LocalDate hoje) {
        LocalDate ultimo = montagem.simulados().ultimo();
        if (ultimo == null || ultimo.plusDays(DIAS_COM_AVISO_DE_AJUSTE).isBefore(hoje) || montagem.naReta(hoje)) return null;
        Map<String, Double> pesos = montagem.simulados().pesos();
        List<Disciplina> materias = pendentes.stream().map(Chave::disciplina).distinct().toList();
        List<String> antes = materias.stream().filter(d -> pesos.getOrDefault(d.slug(), 1.0) > 1).map(Disciplina::titulo).toList();
        List<String> depois = materias.stream().filter(d -> pesos.getOrDefault(d.slug(), 1.0) < 1).map(Disciplina::titulo).toList();
        return antes.isEmpty() && depois.isEmpty() ? null : new Ajuste(antes, depois);
    }

    private static AgendaDTO.Simulado paraDTO(Marcado m) {
        return new AgendaDTO.Simulado(m.alvo(), m.dia(), m.parte(), m.retaFinal(), m.feitoEm() != null, m.movido());
    }

    private Montagem montar(Trilha trilha, PlanoTrilha plano, Usuario usuario) {
        Map<DayOfWeek, Integer> ritmo = ritmo(plano);
        if (plano.getMaterias() != null) return new Montagem(plano, ritmo, plano.getDataProva(), Situacao.VAZIA);
        return new Montagem(plano, ritmo,
                plano.getDataProva() == null ? null : TrilhaCalendario.retaFinal(plano.getInicio(), plano.getDataProva()),
                simuladosDoPlano.carregar(usuario, trilha.slug(), plano, ritmo, carregarBaterias(trilha).acervo()));
    }

    /**
     * O que estudar em cada dia, de hoje até a reta final. Primeiro entram os temas que o aluno pôs em um
     * dia; os outros completam o que cabe em cada um, na ordem do plano. O tema movido que ficou para trás
     * passa à frente dos outros.
     */
    private SortedMap<LocalDate, List<Chave>> agenda(List<Chave> pendentes, int feitosHoje, Montagem montagem,
                                                     LocalDate hoje) {
        PlanoTrilha plano = montagem.plano();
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
        Map<LocalDate, Long> vagas = datas(pendentes, feitosHoje, montagem, hoje).stream()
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

    /** Os dias dos temas, um item por tema. */
    private static List<LocalDate> datas(List<Chave> temas, int feitosHoje, Montagem montagem, LocalDate hoje) {
        if (!montagem.semestre()) {
            return TrilhaCalendario.distribuir(
                    temas.size() + feitosHoje, hoje, montagem.reta(), montagem.ritmo(), montagem.semTema());
        }
        SortedSet<LocalDate> estudo = new TreeSet<>();
        Map<Chave, LocalDate> prazos = prazos(temas, montagem, hoje, estudo);
        if (feitosHoje > 0) estudo.add(hoje);
        return TrilhaCalendario.distribuirPorPrazo(Stream.concat(
                Collections.nCopies(feitosHoje, hoje).stream(), prazos.values().stream().sorted()).toList(), estudo, montagem.ritmo());
    }

    /**
     * Prazo de cada tema do semestre. Os de uma matéria ficam espalhados até a prova dela, para o aluno ver todas
     * ao mesmo tempo, e não uma de cada vez. Junta em "estudo" os dias usados.
     */
    private static Map<Chave, LocalDate> prazos(List<Chave> temas, Montagem montagem, LocalDate hoje, Set<LocalDate> estudo) {
        Map<Chave, LocalDate> prazos = new LinkedHashMap<>();
        temas.stream().collect(Collectors.groupingBy(Chave::disciplina, LinkedHashMap::new, Collectors.toList()))
                .values().forEach(daMateria -> {
                    List<LocalDate> dias = TrilhaCalendario.diasAntesDaProva(
                            hoje, montagem.prova(daMateria.get(0)), montagem.ritmo(), montagem.semTema());
                    estudo.addAll(dias);
                    int total = daMateria.size();
                    for (int i = 0; i < total; i++) {
                        prazos.put(daMateria.get(i), dias.get(((i + 1) * dias.size() + total - 1) / total - 1));
                    }
                });
        return prazos;
    }

    /** O plano dia a dia, para o calendário. Sem data de prova, a lista vem vazia. */
    public AgendaDTO agenda(String slug, Usuario usuario) {
        Trilha trilha = buscarTrilha(slug);
        PlanoTrilha plano = plano(slug, usuario);
        LocalDate hoje = TrilhaCalendario.hoje();
        LocalDate prova = plano.getDataProva();
        if (prova == null || !prova.isAfter(hoje)) return new AgendaDTO(hoje, prova, List.of(), null);

        Map<Chave, List<String>> baterias = baterias(trilha);
        Map<String, HistoricoQuestoes> historico = historico(usuario, baterias.values());
        List<Chave> semTerminar = pendentes(baterias, historico);
        Map<LocalDate, List<Chave>> feitos = baterias.keySet().stream().filter(c -> !semTerminar.contains(c))
                .collect(Collectors.groupingBy(c -> diaDaUltimaResposta(baterias.get(c), historico)));
        Montagem montagem = montar(trilha, plano, usuario);
        SortedMap<LocalDate, List<Chave>> agenda = agenda(noPlano(semTerminar, montagem),
                concluidosHoje(baterias, historico, hoje).size(), montagem, hoje);

        List<AgendaDTO.Dia> dias = hoje.minusDays(DIAS_JA_ESTUDADOS).datesUntil(prova).map(dia -> {
            List<AgendaDTO.Tema> temas = Stream.of(feitos, agenda)
                    .flatMap(m -> m.getOrDefault(dia, List.of()).stream().map(c -> new AgendaDTO.Tema(
                            c.disciplina().slug(), c.disciplina().titulo(), c.tema().slug(), c.tema().titulo(),
                            baterias.get(c).size(), respondidas(baterias.get(c), historico), m == feitos,
                            m == agenda && dia.equals(plano.getMovidos().get(nomeDoTema(c)))))).toList();
            return new AgendaDTO.Dia(dia, montagem.tipo(dia, !temas.isEmpty()), temas,
                    montagem.simulados().em(dia).map(TrilhaService::paraDTO).orElse(null));
        }).toList();
        return new AgendaDTO(hoje, prova, dias, montagem.semestre() ? provas(trilha, plano) : null);
    }

    public void moverTema(String slug, String disciplinaSlug, String temaSlug, Usuario usuario, LocalDate dia) {
        mudarDeDia(nomeDoTema(buscarTema(buscarTrilha(slug), disciplinaSlug, temaSlug)), planoComData(slug, usuario), dia);
    }

    /** "alvo" é a identificação do simulado, que vem na agenda. */
    public void moverSimulado(String slug, LocalDate alvo, Usuario usuario, LocalDate dia) {
        PlanoTrilha plano = planoComData(slug, usuario);
        if (montar(buscarTrilha(slug), plano, usuario).simulados().marcados().stream()
                .noneMatch(m -> m.alvo().equals(alvo) && m.feitoEm() == null)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Este simulado não está no plano.");
        }
        mudarDeDia(SimuladosDoPlano.chave(alvo), plano, dia);
    }

    private void mudarDeDia(String item, PlanoTrilha plano, LocalDate dia) {
        if (dia == null) {
            plano.getMovidos().remove(item);
        } else {
            conferirDia(dia, plano);
            plano.getMovidos().put(item, dia);
            // Quem põe algo em uma folga quer estudar nesse dia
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

    /**
     * Temas concluídos que já é hora de refazer, do pior resultado para o melhor. Um por dia, para não tomar o
     * lugar dos novos; na reta final, quando não há novos, até três.
     */
    private List<Reforco> reforcos(Map<Chave, List<String>> baterias, Map<String, HistoricoQuestoes> historico,
                                   Montagem montagem, LocalDate hoje) {
        boolean reta = montagem.naReta(hoje);
        int limite = !reta ? 1 : montagem.plano().getMinutos() == null ? REFORCOS_NA_RETA_FINAL
                : Math.min(REFORCOS_NA_RETA_FINAL, montagem.ritmo().getOrDefault(hoje.getDayOfWeek(), 0));
        return noPlano(List.copyOf(baterias.keySet()), montagem).stream()
                .filter(c -> baterias.get(c).stream().allMatch(id ->
                        historico.containsKey(id) && historico.get(id).getUltimaResolucao() != null))
                .filter(c -> {
                    int acertos = acertos(baterias.get(c), historico), total = baterias.get(c).size();
                    LocalDate ultima = baterias.get(c).stream()
                            .map(id -> TrilhaCalendario.dia(historico.get(id).getUltimaResolucao()))
                            .min(Comparator.naturalOrder()).orElseThrow();
                    return reta ? TrilhaCalendario.deveReforcarNaRetaFinal(acertos, total, ultima, hoje)
                            : TrilhaCalendario.deveReforcar(acertos, total, ultima, hoje);
                })
                .sorted(Comparator.comparingDouble(c ->
                        (double) acertos(baterias.get(c), historico) / baterias.get(c).size()))
                .limit(limite)
                .map(c -> new Reforco(c.disciplina().slug(), c.disciplina().titulo(), c.tema().slug(), c.tema().titulo(),
                        acertos(baterias.get(c), historico), baterias.get(c).size()))
                .toList();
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
        Montagem montagem = montar(trilha, plano, usuario);
        List<Chave> aEstudar = noPlano(pendentes, montagem);
        Map<DayOfWeek, Integer> ritmo = montagem.ritmo();
        List<LocalDate> datas = dataProva == null ? List.of()
                : datas(aEstudar, 0, montagem, hoje);
        List<Chave> agendados = agenda(aEstudar, 0, montagem, hoje).values().stream().flatMap(List::stream).toList();
        // Na reta final não há tema marcado, mas o aluno ainda pode abrir os que faltaram
        List<Chave> proximos = agendados.isEmpty() ? aEstudar : agendados;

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
                idsParaRevisar(daRevisao(baterias, historico, plano), hoje).size(),
                baterias.size(), baterias.size() - pendentes.size(),
                dataProva == null ? null : temasPorDia(datas, ritmo),
                nosProximosDias(datas, hoje), faltaTempo(aEstudar.size(), hoje, montagem),
                proximos.stream().limit(3).map(c -> new ProximoTema(
                        c.disciplina().slug(), c.disciplina().titulo(), c.tema().slug(), c.tema().titulo())).toList(),
                disciplinas,
                montagem.semestre() ? new SemestreDTO(plano.getMaterias(), plano.getProvas(), plano.getDias()) : null);
    }

    public DisciplinaTrilhaDTO detalharDisciplina(String slug, String disciplinaSlug, Usuario usuario) {
        Trilha trilha = buscarTrilha(slug);
        Disciplina disciplina = buscarDisciplina(trilha, disciplinaSlug);
        Map<Chave, List<String>> baterias = baterias(trilha);
        Map<String, HistoricoQuestoes> historico = historico(usuario, baterias.values());

        // O calendário considera a trilha inteira, não só esta disciplina.
        PlanoTrilha plano = plano(slug, usuario);
        Montagem montagem = montar(trilha, plano, usuario);
        List<Chave> pendentes = noPlano(pendentes(baterias, historico), montagem);
        Map<Chave, LocalDate> datas = new HashMap<>();
        if (plano.getDataProva() != null) {
            LocalDate hoje = TrilhaCalendario.hoje();
            agenda(pendentes, concluidosHoje(baterias, historico, hoje).size(), montagem, hoje)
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
        Map<Chave, List<String>> baterias = baterias(buscarTrilha(slug));
        Map<String, HistoricoQuestoes> historico = historico(usuario, baterias.values());
        return carregarQuestoes(idsParaRevisar(
                daRevisao(baterias, historico, plano(slug, usuario)), TrilhaCalendario.hoje()), usuario);
    }

    /** No curso superior, a revisão fica nas matérias do semestre. */
    private static Collection<HistoricoQuestoes> daRevisao(Map<Chave, List<String>> baterias,
                                                           Map<String, HistoricoQuestoes> historico, PlanoTrilha plano) {
        if (plano.getMaterias() == null) return historico.values();
        return baterias.entrySet().stream().filter(e -> plano.getMaterias().contains(e.getKey().disciplina().slug()))
                .flatMap(e -> e.getValue().stream()).map(historico::get).filter(Objects::nonNull).toList();
    }

    /**
     * Sorteia as questões de um simulado, na ordem dos blocos da prova. "anteriores" são as questões
     * dos simulados que o aluno já gerou nesta trilha, mesmo sem entregar.
     */
    List<String> sortearProva(String slug, Prova prova, Usuario usuario, List<String> anteriores) {
        Baterias baterias = carregarBaterias(buscarTrilha(slug));
        // No ENEM, só as questões com parâmetros do Inep, para o simulado poder ter nota TRI
        Map<String, List<String>> acervo = baterias.acervo().entrySet().stream().collect(Collectors.toMap(
                e -> e.getKey().slug(), e -> e.getValue().stream().filter(id -> !baterias.semTri().contains(id)).toList()));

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

    /** Matérias e tamanho pedidos pelo aluno, com o tempo do curso. */
    Prova montarFormatoDoCurso(String slug, List<String> pedidas, int questoes) {
        if (!buscarTrilha(slug).curso()) throw invalido("Esta trilha tem um simulado próprio.");
        List<String> materias = pedidas == null ? List.of() : pedidas.stream().distinct().toList();
        Set<String> comQuestoes = materias(slug).stream().map(MateriaDTO::slug).collect(Collectors.toSet());
        if (materias.isEmpty() || !comQuestoes.containsAll(materias)) {
            throw invalido("Escolha pelo menos uma matéria do curso.");
        }
        if (questoes < MINIMO_NO_SIMULADO_DO_CURSO || questoes > MAXIMO_NO_SIMULADO_DO_CURSO) {
            throw invalido("Escolha de " + MINIMO_NO_SIMULADO_DO_CURSO + " a " + MAXIMO_NO_SIMULADO_DO_CURSO + " questões.");
        }
        Prova base = buscarProva(slug, TrilhaProva.DO_CURSO);
        return new Prova(base.slug(), base.titulo(), base.minutosPara(questoes), null, TrilhaProva.dividir(materias, questoes));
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
            // Outra data de prova é outro plano; com a mesma, os simulados e a reta final não mudam de lugar
            plano.setInicio(dto.dataProva().equals(anterior.getDataProva()) ? anterior.getInicio() : TrilhaCalendario.hoje());
        }
        if (plano.getDataProva() == null && plano.getPulados().isEmpty()) planoRepository.deleteById(plano.getId());
        else planoRepository.save(plano);
    }

    /** Curso superior: troca as matérias do semestre e as datas. Os temas que o aluno já sabe e as folgas continuam. */
    public void salvarSemestre(String slug, Usuario usuario, SemestreDTO dto) {
        Trilha trilha = buscarTrilha(slug);
        if (!trilha.curso()) throw invalido("Esta trilha não tem matérias por semestre.");
        Set<String> comQuestoes = materias(slug).stream().map(MateriaDTO::slug).collect(Collectors.toSet());
        List<String> materias = dto.materias() == null ? List.of() : dto.materias().stream().distinct().toList();
        if (materias.isEmpty() || !comQuestoes.containsAll(materias)) {
            throw invalido("Escolha pelo menos uma matéria do curso.");
        }

        LocalDate hoje = TrilhaCalendario.hoje();
        Map<String, LocalDate> provas = new HashMap<>();
        materias.forEach(m -> {
            LocalDate data = dto.provas() == null ? null : dto.provas().get(m);
            if (data == null) return;
            // Uma prova que já passou continua no semestre, só sem temas
            if (data.isBefore(hoje.minusYears(1)) || data.isAfter(hoje.plusYears(1))) {
                throw invalido("A data da prova precisa ser em até 1 ano.");
            }
            provas.put(m, data);
        });
        LocalDate ultima = provas.values().stream().max(Comparator.naturalOrder()).orElse(hoje);
        if (provas.size() < materias.size()) {
            LocalDate fim = TrilhaCalendario.fimDoSemestre(hoje);
            if (fim.isAfter(ultima)) ultima = fim;
        }
        if (!ultima.isAfter(hoje)) throw invalido("Pelo menos uma prova precisa ser depois de hoje.");

        PlanoTrilha anterior = plano(slug, usuario);
        PlanoTrilha plano = new PlanoTrilha(usuario.getId(), slug);
        plano.setMaterias(materias);
        plano.setProvas(provas);
        plano.setDataProva(ultima);
        plano.setInicio(hoje);
        plano.setAtualizadoEm(hoje);
        plano.setDias(conferirDias(dto.dias()));
        plano.setPulados(anterior.getPulados());
        plano.setFolgas(anterior.getFolgas());
        plano.setMovidos(anterior.getMovidos());
        planoRepository.save(plano);
    }

    /** Dias da semana em ordem; null quando são todos. */
    private static List<Integer> conferirDias(List<Integer> pedidos) {
        List<Integer> dias = pedidos == null ? List.of() : pedidos;
        if (dias.stream().anyMatch(d -> d == null || d < 1 || d > 7)) {
            throw invalido("Os dias vão de 1 (segunda) a 7 (domingo).");
        }
        dias = dias.stream().distinct().sorted().toList();
        return dias.isEmpty() || dias.size() == 7 ? null : dias;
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
        plano.setInicio(hoje);
        LocalDate dataProva = plano.getDataProva();
        Map<DayOfWeek, Integer> ritmo = ritmo(plano);
        Montagem montagem = new Montagem(plano, ritmo, TrilhaCalendario.retaFinal(hoje, dataProva), new Situacao(
                SimuladosDoPlano.marcar(plano, ritmo, "enem".equals(slug), hoje), Map.of(), null));
        Map<Chave, List<String>> baterias = baterias(trilha);
        List<Chave> temas = noPlano(pendentes(baterias, Map.of()), montagem);
        List<LocalDate> datas = TrilhaCalendario.distribuir(temas.size(), hoje, montagem.reta(), ritmo, montagem.semTema());
        Set<LocalDate> estudo = Set.copyOf(TrilhaCalendario.diasDeEstudo(hoje, montagem.reta(), ritmo, montagem.semTema()));

        LocalDate fim = hoje.plusDays(DIAS_NA_PREVIA);
        List<PreviaPlanoDTO.Dia> semana = hoje.datesUntil(fim.isBefore(dataProva) ? fim : dataProva).map(dia -> {
            int primeiro = datas.indexOf(dia);
            int total = primeiro < 0 ? 0 : datas.lastIndexOf(dia) - primeiro + 1;
            return new PreviaPlanoDTO.Dia(dia, !estudo.contains(dia), total,
                    temas.stream().skip(Math.max(primeiro, 0)).limit(Math.min(total, TEMAS_POR_DIA_NA_PREVIA))
                            .map(c -> new PreviaPlanoDTO.Tema(
                                    c.disciplina().titulo(), c.tema().titulo(), baterias.get(c).size()))
                            .toList(), montagem.tipo(dia, total > 0));
        }).toList();
        return new PreviaPlanoDTO(slug, dataProva, (int) ChronoUnit.DAYS.between(hoje, dataProva), temas.size(),
                temasPorDia(datas, ritmo), nosProximosDias(datas, hoje), faltaTempo(temas.size(), hoje, montagem),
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
        plano.setDias(conferirDias(dias));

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
     * Tira do plano o que o aluno pulou. Se ele disse como vai em alguma matéria ou já fez um simulado, mistura
     * todas: quanto maior o peso na prova e a dificuldade do aluno, mais cedo e mais vezes a matéria aparece.
     */
    private static List<Chave> noPlano(List<Chave> pendentes, Montagem montagem) {
        PlanoTrilha plano = montagem.plano();
        if (montagem.semestre()) {
            LocalDate hoje = TrilhaCalendario.hoje();
            List<Chave> doSemestre = pendentes.stream()
                    .filter(c -> plano.getMaterias().contains(c.disciplina().slug()) && montagem.prova(c).isAfter(hoje)
                            && !plano.getPulados().contains(nomeDoTema(c))).toList();
            Map<Chave, LocalDate> prazos = prazos(doSemestre, montagem, hoje, new HashSet<>());
            return doSemestre.stream().sorted(Comparator.comparing(prazos::get)).toList();
        }
        Map<String, Double> pesos = montagem.simulados().pesos();
        Stream<Chave> temas = pendentes.stream()
                .filter(c -> nivel(plano, c) != Nivel.PULAR && !plano.getPulados().contains(nomeDoTema(c)));
        if (pesos.isEmpty() && plano.getNiveis().values().stream().allMatch(n -> n == Nivel.PULAR)) return temas.toList();
        return temas.sorted(Comparator.comparingDouble(c -> (posicaoNaDisciplina(c) + 1.0)
                / (Math.max(1, c.disciplina().questoesNaProva()) * prioridade(plano, c)
                * pesos.getOrDefault(c.disciplina().slug(), 1.0)))).toList();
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
    private static boolean faltaTempo(int temas, LocalDate hoje, Montagem montagem) {
        if (montagem.reta() == null || montagem.naReta(hoje) || montagem.plano().getMinutos() == null) return false;
        return temas > TrilhaCalendario.quantosCabem(
                TrilhaCalendario.diasDeEstudo(hoje, montagem.reta(), montagem.ritmo(), montagem.semTema()), montagem.ritmo());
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

    /** Onde a questão fica na trilha, com os endereços da disciplina e do tema. */
    record TemaDaQuestao(String disciplina, String tituloDisciplina, String tema, String titulo) {}

    Optional<TemaDaQuestao> temaDaQuestao(String slug, Questao questao) {
        Trilha trilha = buscarTrilha(slug);
        return TrilhaCatalogo.identificarDisciplina(trilha, questao.getDisciplina(), questao.getTopicos()).map(disciplina -> {
            Tema tema = TrilhaCatalogo.classificar(disciplina, questao.getTopicos(), questao.getEnunciado());
            return new TemaDaQuestao(disciplina.slug(), disciplina.titulo(), tema.slug(), tema.titulo());
        });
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
        query.fields().include("disciplina", "topicos", "enunciado", "ano", "slug", "numeros");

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
        Set<String> semTri = !ENEM.equals(trilha.slug()) ? Set.of() : questoes.stream()
                .filter(q -> parametrosTri.daQuestao(q).isEmpty()).map(Questao::getId).collect(Collectors.toSet());
        return new Baterias(ordenadas, acervo, comImagem, comResolucao, semTri);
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
