package com.example.studyhub.service;

import com.example.studyhub.dto.CalcularTriDTO;
import com.example.studyhub.dto.EstimarTriDTO;
import com.example.studyhub.dto.EstimativaTriDTO;
import com.example.studyhub.dto.HistoricoTriDTO;
import com.example.studyhub.dto.NotaTriDTO;
import com.example.studyhub.dto.ProvaTriDTO;
import com.example.studyhub.model.CalculoTri;
import com.example.studyhub.model.Questao;
import com.example.studyhub.model.Usuario;
import com.example.studyhub.repository.CalculoTriRepository;
import com.example.studyhub.repository.QuestaoRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Nota TRI das provas antigas do ENEM. De graça, a pessoa calcula uma prova de cada dia, o que dá a nota
 * das quatro áreas. O Premium abre as outras provas, o peso de cada erro e os temas que mais sobem a nota.
 */
@Service
public class TriService {

    private static final int QUESTOES_POR_DIA = 90;
    /** Com menos que isto em uma área, a nota varia demais. */
    private static final int MINIMO_NA_ESTIMATIVA = 20;
    private static final int MAXIMO_NA_ESTIMATIVA = 200;
    private static final Pattern RESPOSTAS = Pattern.compile("[A-E-]{" + QUESTOES_POR_DIA + "}");

    @Autowired
    private ParametrosTri parametros;

    @Autowired
    private QuestaoRepository questaoRepository;

    @Autowired
    private CalculoTriRepository calculoRepository;

    @Autowired
    private TrilhaService trilhaService;

    /** Questão da prova com o que entra na conta. */
    private record Marcada(int numero, NotaTri.Area area, NotaTri.Item item, char letra, char gabarito, Questao questao) {
        boolean certa() {
            return letra == gabarito;
        }
    }

    /** As provas que têm nota, da mais recente para a mais antiga. */
    public List<ProvaTriDTO> provas() {
        List<ProvaTriDTO> provas = new ArrayList<>();
        parametros.cores().forEach((ano, cores) -> provas.add(0, new ProvaTriDTO(ano, cores)));
        return provas;
    }

    public NotaTriDTO calcular(CalcularTriDTO pedido, Usuario usuario) {
        boolean completo = usuario.isPremium();
        if (pedido.dia() != 1 && pedido.dia() != 2) throw invalido("Escolha o 1º ou o 2º dia.");
        if (pedido.cor() == null) throw invalido("Escolha a cor da prova.");
        if (pedido.respostas() == null || !RESPOSTAS.matcher(pedido.respostas()).matches()) {
            throw invalido("Envie as 90 respostas do dia.");
        }
        if (pedido.respostas().chars().allMatch(c -> c == '-')) throw invalido("Marque suas respostas.");
        List<CalculoTri> calculos = calculoRepository.findByUsuarioIdOrderByDataDesc(usuario.getId());
        if (!completo) conferirLimite(pedido, calculos);

        ProvaReal prova = new ProvaReal("enem", pedido.ano(), pedido.cor(), pedido.dia(), pedido.idioma());
        List<Marcada> marcadas = montar(prova, pedido.respostas());
        if (marcadas.isEmpty()) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Prova não encontrada.");

        Map<NotaTri.Area, List<Marcada>> porArea = new LinkedHashMap<>();
        for (Marcada m : marcadas) porArea.computeIfAbsent(m.area(), a -> new ArrayList<>()).add(m);

        List<NotaTriDTO.Area> areas = new ArrayList<>();
        List<NotaTriDTO.Erro> erros = new ArrayList<>();
        List<NotaTriDTO.Tema> temas = new ArrayList<>();
        Map<String, Double> notas = new LinkedHashMap<>();
        porArea.forEach((area, questoes) -> {
            double nota = nota(area, questoes, Set.of());
            notas.put(area.name(), arredondar(nota));
            int acertos = (int) questoes.stream().filter(Marcada::certa).count();
            areas.add(new NotaTriDTO.Area(area.name(), area.titulo, arredondar(nota), arredondar(extremo(area, questoes, false)),
                    arredondar(extremo(area, questoes, true)), acertos, questoes.size()));
            avaliarErros(area, questoes, nota, erros, temas);
        });
        erros.sort(Comparator.comparingDouble(NotaTriDTO.Erro::pontos).reversed().thenComparing(NotaTriDTO.Erro::numero));
        temas.sort(Comparator.comparingDouble(NotaTriDTO.Tema::pontos).reversed().thenComparing(NotaTriDTO.Tema::titulo));

        LocalDate hoje = LocalDate.now(ZoneId.of("America/Sao_Paulo"));
        // Abrir um resultado antigo não é uma nota nova na evolução
        boolean repetido = calculos.stream().anyMatch(c -> c.getAno() == pedido.ano() && c.getDia() == pedido.dia()
                && c.getCor().equals(pedido.cor()) && Objects.equals(c.getIdioma(), prova.idioma())
                && c.getRespostas().equals(pedido.respostas()));
        if (!repetido) {
            calculoRepository.save(new CalculoTri(usuario.getId(), pedido.ano(), pedido.dia(), pedido.cor(), prova.idioma(),
                    pedido.respostas(), hoje, notas));
        }
        return new NotaTriDTO(pedido.ano(), pedido.dia(), pedido.cor(), prova.idioma(), hoje, pedido.respostas(), completo, areas,
                erros.size(), completo ? erros : erros.stream().limit(1).toList(),
                temas.size(), completo ? temas : List.of());
    }

    /** Sem Premium, só o último cálculo de cada dia de prova. */
    public List<HistoricoTriDTO> historico(Usuario usuario) {
        Set<Integer> dias = new HashSet<>();
        return calculoRepository.findByUsuarioIdOrderByDataDesc(usuario.getId()).stream()
                .filter(c -> usuario.isPremium() || dias.add(c.getDia()))
                .map(HistoricoTriDTO::new).toList();
    }

    /** Simulado com questões de vários anos. Só no Premium, e só nas áreas com questões bastantes. */
    public EstimativaTriDTO estimar(EstimarTriDTO pedido) {
        Map<String, String> respostas = pedido.respostas();
        if (respostas == null || respostas.isEmpty() || respostas.size() > MAXIMO_NA_ESTIMATIVA) {
            throw invalido("Envie de 1 a " + MAXIMO_NA_ESTIMATIVA + " respostas.");
        }
        Map<NotaTri.Area, List<NotaTri.Item>> itens = new EnumMap<>(NotaTri.Area.class);
        Map<NotaTri.Area, List<Boolean>> acertos = new EnumMap<>(NotaTri.Area.class);
        int naConta = 0;
        for (Questao questao : questaoRepository.findAllById(respostas.keySet())) {
            ParametrosTri.Questao tri = questao.isAnulada() ? null : parametros.daQuestao(questao).orElse(null);
            if (tri == null) continue;
            itens.computeIfAbsent(tri.area(), a -> new ArrayList<>()).add(tri.item());
            acertos.computeIfAbsent(tri.area(), a -> new ArrayList<>())
                    .add(questao.getResposta().equals(respostas.get(questao.getId())));
            naConta++;
        }
        List<EstimativaTriDTO.Area> areas = new ArrayList<>();
        itens.forEach((area, doArea) -> {
            if (doArea.size() < MINIMO_NA_ESTIMATIVA) return;
            NotaTri.Estimativa e = NotaTri.estimar(area, doArea, acertos.get(area));
            areas.add(new EstimativaTriDTO.Area(area.name(), area.titulo, arredondar(e.nota()),
                    arredondar(e.nota() - e.margem()), arredondar(e.nota() + e.margem()), doArea.size()));
        });
        return new EstimativaTriDTO(areas, respostas.size() - naConta);
    }

    private void conferirLimite(CalcularTriDTO pedido, List<CalculoTri> calculos) {
        boolean outraProva = calculos.stream()
                .anyMatch(c -> c.getDia() == pedido.dia() && c.getAno() != pedido.ano());
        if (outraProva) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Você já usou sua nota TRI grátis do " + pedido.dia() + "º dia.");
        }
    }

    private List<Marcada> montar(ProvaReal prova, String respostas) {
        if (!parametros.cores().containsKey(prova.edicao())) return List.of();
        List<Questao> acervo = questaoRepository.findBySlugStartingWith(prova.endereco());
        Map<String, Questao> porId = new LinkedHashMap<>();
        acervo.forEach(q -> porId.put(q.getId(), q));

        List<Marcada> marcadas = new ArrayList<>();
        for (String id : prova.questoes(acervo)) {
            Questao questao = porId.get(id);
            int numero = questao.getNumeros().get(prova.cor());
            ParametrosTri.Questao tri = parametros.daQuestao(questao).orElse(null);
            if (tri == null) continue; // O Inep não usou a questão no cálculo
            char letra = respostas.charAt(numero - 1 - (prova.dia() - 1) * QUESTOES_POR_DIA);
            marcadas.add(new Marcada(numero, tri.area(), tri.item(), letra,
                    (char) ('A' + Integer.parseInt(questao.getResposta())), questao));
        }
        return marcadas;
    }

    private void avaliarErros(NotaTri.Area area, List<Marcada> questoes, double nota,
                              List<NotaTriDTO.Erro> erros, List<NotaTriDTO.Tema> temas) {
        Map<TrilhaService.TemaDaQuestao, Set<Marcada>> porTema = new LinkedHashMap<>();
        for (Marcada m : questoes) {
            if (m.certa()) continue;
            TrilhaService.TemaDaQuestao tema = trilhaService.temaDaQuestao("enem", m.questao()).orElse(null);
            erros.add(new NotaTriDTO.Erro(m.numero(), area.name(), m.letra() == '-' ? null : String.valueOf(m.letra()),
                    String.valueOf(m.gabarito()), arredondar(nota(area, questoes, Set.of(m)) - nota),
                    m.questao().getSlug(), tema == null ? null : tema.titulo()));
            if (tema != null) porTema.computeIfAbsent(tema, t -> new HashSet<>()).add(m);
        }
        porTema.forEach((tema, erradas) -> temas.add(new NotaTriDTO.Tema(area.name(), tema.disciplina(), tema.tituloDisciplina(),
                tema.tema(), tema.titulo(), erradas.size(), arredondar(nota(area, questoes, erradas) - nota))));
    }

    /** A nota da área se as questões de "corrigidas" estivessem certas. */
    private static double nota(NotaTri.Area area, List<Marcada> questoes, Set<Marcada> corrigidas) {
        return NotaTri.calcular(area, questoes.stream().map(Marcada::item).toList(),
                questoes.stream().map(m -> m.certa() || corrigidas.contains(m)).toList());
    }

    private static double extremo(NotaTri.Area area, List<Marcada> questoes, boolean certas) {
        return NotaTri.calcular(area, questoes.stream().map(Marcada::item).toList(), questoes.stream().map(m -> certas).toList());
    }

    /** Uma casa, como o Inep divulga. */
    private static double arredondar(double valor) {
        return Math.round(valor * 10) / 10.0;
    }

    private static ResponseStatusException invalido(String mensagem) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, mensagem);
    }
}
