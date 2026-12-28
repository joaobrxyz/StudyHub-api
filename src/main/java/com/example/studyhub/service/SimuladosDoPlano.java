package com.example.studyhub.service;

import com.example.studyhub.model.PlanoTrilha;
import com.example.studyhub.model.RespostaDetalhe;
import com.example.studyhub.model.Simulado;
import com.example.studyhub.model.TentativaSimulado;
import com.example.studyhub.model.Usuario;
import com.example.studyhub.repository.SimuladoRepository;
import com.example.studyhub.repository.TentativaSimuladoRepository;
import com.example.studyhub.service.TrilhaCatalogo.Disciplina;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** Os simulados dentro do plano: em que dia cair, quais o aluno já fez e o que o resultado muda. */
@Service
public class SimuladosDoPlano {

    private static final int DIAS_ENTRE_SIMULADOS = 15;
    private static final int DIAS_ATE_O_PRIMEIRO = 7;
    private static final int FOLGA_DA_JANELA = 3; // O simulado pode cair até 3 dias antes ou depois do alvo
    private static final int DIAS_PARA_FAZER = 7; // Prazo de um simulado que ficou para trás
    private static final int DIAS_LIDOS = 60;
    private static final int SIMULADOS_NO_PESO = 2;
    private static final int QUESTOES_NO_PESO = 4; // Com menos do que isso, o resultado pode ser sorte

    @Autowired
    private TentativaSimuladoRepository tentativaRepository;

    @Autowired
    private SimuladoRepository simuladoRepository;

    /**
     * "alvo" identifica o simulado e não muda; "dia" é quando ele cai. "parte" é o dia da prova, no ENEM, e 0 nas
     * outras. "retaFinal" é o que se faz com uma prova antiga, na última semana.
     */
    record Marcado(LocalDate alvo, LocalDate dia, LocalDate feitoEm, int parte, boolean retaFinal, boolean movido) {

        LocalDate quando() {
            return feitoEm != null ? feitoEm : dia;
        }

        /** O dia é só do simulado, sem tema novo. Feito em outra data, o dia volta para os temas. */
        boolean ocupa(LocalDate data) {
            return dia.equals(data) && (feitoEm == null || feitoEm.equals(dia));
        }

        boolean atrasado(LocalDate hoje) {
            return feitoEm == null && dia.isBefore(hoje) && !dia.plusDays(DIAS_PARA_FAZER).isBefore(hoje);
        }
    }

    /** "pesos" tem as matérias que o resultado adianta (mais de 1) ou deixa para depois (menos de 1). */
    record Situacao(List<Marcado> marcados, Map<String, Double> pesos, LocalDate ultimo) {

        static final Situacao VAZIA = new Situacao(List.of(), Map.of(), null);

        Optional<Marcado> em(LocalDate dia) {
            return marcados.stream().filter(m -> m.quando().equals(dia)).findFirst();
        }
    }

    Situacao carregar(Usuario usuario, String trilha, PlanoTrilha plano, Map<DayOfWeek, Integer> ritmo,
                      Map<Disciplina, List<String>> acervo) {
        LocalDate hoje = TrilhaCalendario.hoje();
        if (plano.getDataProva() == null || !plano.getDataProva().isAfter(hoje)) return Situacao.VAZIA;

        List<TentativaSimulado> tentativas = tentativaRepository
                .findByUsuarioIdAndDataFimAfter(usuario.getId(), hoje.minusDays(DIAS_LIDOS).atStartOfDay()).stream()
                .filter(t -> !t.isApenasErros() && valeParaOPlano(t)).toList();
        Set<String> daTrilha = tentativas.isEmpty() ? Set.of() : simuladoRepository.findAllById(
                        tentativas.stream().map(TentativaSimulado::getSimuladoId).distinct().toList()).stream()
                .filter(s -> trilha.equals(s.getTrilha())).map(Simulado::getId).collect(Collectors.toSet());
        tentativas = tentativas.stream().filter(t -> daTrilha.contains(t.getSimuladoId()))
                .sorted(Comparator.comparing(TentativaSimulado::getDataFim)).toList();

        List<LocalDate> feitos = tentativas.stream().map(t -> TrilhaCalendario.dia(t.getDataFim())).toList();
        return new Situacao(conferir(marcar(plano, ritmo, "enem".equals(trilha), hoje), feitos),
                pesos(tentativas.subList(Math.max(0, tentativas.size() - SIMULADOS_NO_PESO), tentativas.size()), acervo),
                feitos.isEmpty() ? null : feitos.get(feitos.size() - 1));
    }

    /**
     * Um simulado a cada 15 dias, contados da prova para trás, para a data não mudar de um dia para o outro. Na
     * reta final entra a prova completa, em dois dias no ENEM. O dia da semana com mais tempo tem preferência.
     */
    static List<Marcado> marcar(PlanoTrilha plano, Map<DayOfWeek, Integer> ritmo, boolean doisDias, LocalDate hoje) {
        LocalDate prova = plano.getDataProva();
        List<Marcado> marcados = new ArrayList<>();

        // Os dois últimos dias ficam para revisar e descansar
        LocalDate reta = TrilhaCalendario.retaFinal(plano.getInicio(), prova);
        List<LocalDate> semana = reta.isBefore(prova.minusDays(2))
                ? reta.datesUntil(prova.minusDays(2)).filter(d -> !plano.getFolgas().contains(d)).toList() : List.of();
        List<LocalDate> deEstudo = semana.stream().filter(d -> ritmo.containsKey(d.getDayOfWeek())).toList();
        LocalDate alvo = prova.minusDays(TrilhaCalendario.DIAS_DE_REVISAO);
        List<LocalDate> completos = melhores(deEstudo.isEmpty() ? semana : deEstudo, ritmo, alvo)
                .limit(doisDias ? 2 : 1).sorted().toList();
        for (int i = 0; i < completos.size(); i++) {
            marcados.add(marcado(plano, alvo.plusDays(i), completos.get(i), doisDias ? i + 1 : 0, true));
        }

        // Plano salvo antes de existir a data de início: só marca de hoje em diante
        LocalDate desde = plano.getInicio() == null ? hoje : plano.getInicio().plusDays(DIAS_ATE_O_PRIMEIRO);
        LocalDate antigo = hoje.minusDays(DIAS_LIDOS);
        for (int i = 1; ; i++) {
            LocalDate centro = alvo.minusDays((long) DIAS_ENTRE_SIMULADOS * i);
            LocalDate fim = centro.plusDays(FOLGA_DA_JANELA);
            if (fim.isBefore(desde) || fim.isBefore(antigo)) break;
            int parte = doisDias ? 1 + i % 2 : 0;
            melhores(centro.minusDays(FOLGA_DA_JANELA).datesUntil(fim.plusDays(1))
                    .filter(d -> !d.isBefore(desde) && ritmo.containsKey(d.getDayOfWeek()) && !plano.getFolgas().contains(d))
                    .toList(), ritmo, centro)
                    .findFirst().ifPresent(dia -> marcados.add(marcado(plano, centro, dia, parte, false)));
        }
        marcados.sort(Comparator.comparing(Marcado::dia));
        return marcados;
    }

    /** Liga cada simulado do plano a um que o aluno entregou por perto. "feitos" vem em ordem de data. */
    static List<Marcado> conferir(List<Marcado> marcados, List<LocalDate> feitos) {
        List<LocalDate> livres = new ArrayList<>(feitos);
        return marcados.stream().map(m -> {
            Optional<LocalDate> feito = livres.stream().filter(d -> !d.isBefore(m.dia().minusDays(FOLGA_DA_JANELA))
                    && !d.isAfter(m.dia().plusDays(DIAS_PARA_FAZER))).findFirst();
            feito.ifPresent(livres::remove);
            return new Marcado(m.alvo(), m.dia(), feito.orElse(null), m.parte(), m.retaFinal(), m.movido());
        }).toList();
    }

    /** Simulado entregue com mais da metade em branco não mostra o que o aluno sabe. */
    static boolean valeParaOPlano(TentativaSimulado tentativa) {
        List<RespostaDetalhe> respostas = tentativa.getDetalhesRespostas();
        if (respostas == null || respostas.isEmpty()) return false;
        long marcadas = respostas.stream()
                .filter(r -> r.getAlternativaMarcada() != null && !r.getAlternativaMarcada().isBlank()).count();
        return marcadas * 2 >= respostas.size();
    }

    /** Menos de 50% de acertos adianta a matéria; 75% ou mais deixa para depois. */
    static Map<String, Double> pesos(List<TentativaSimulado> tentativas, Map<Disciplina, List<String>> acervo) {
        Map<String, Boolean> respostas = new HashMap<>();
        tentativas.stream().map(TentativaSimulado::getDetalhesRespostas).flatMap(d -> d == null ? Stream.empty() : d.stream())
                .forEach((RespostaDetalhe r) -> respostas.put(r.getQuestaoId(), r.isCorreta()));
        if (respostas.isEmpty()) return Map.of();

        Map<String, Double> pesos = new HashMap<>();
        acervo.forEach((disciplina, ids) -> {
            List<Boolean> daMateria = ids.stream().filter(respostas::containsKey).map(respostas::get).toList();
            if (daMateria.size() < QUESTOES_NO_PESO) return;
            long acertos = daMateria.stream().filter(c -> c).count();
            if (acertos * 2 < daMateria.size()) pesos.put(disciplina.slug(), 1.5);
            else if (acertos * 4 >= daMateria.size() * 3L) pesos.put(disciplina.slug(), 0.65);
        });
        return pesos;
    }

    static String chave(LocalDate alvo) {
        return "simulado/" + alvo;
    }

    private static Marcado marcado(PlanoTrilha plano, LocalDate alvo, LocalDate dia, int parte, boolean retaFinal) {
        LocalDate movido = plano.getMovidos().get(chave(alvo));
        boolean vale = movido != null && movido.isBefore(plano.getDataProva());
        return new Marcado(alvo, vale ? movido : dia, null, parte, retaFinal, vale);
    }

    /** Primeiro os dias com mais tempo, depois o fim de semana e, por último, os mais perto do alvo. */
    private static Stream<LocalDate> melhores(Collection<LocalDate> dias, Map<DayOfWeek, Integer> ritmo, LocalDate alvo) {
        return dias.stream().sorted(Comparator
                .comparing((LocalDate d) -> -ritmo.getOrDefault(d.getDayOfWeek(), 0))
                .thenComparing(d -> d.getDayOfWeek().getValue() < 6)
                .thenComparing(d -> Math.abs(d.toEpochDay() - alvo.toEpochDay()))
                .thenComparing(Comparator.naturalOrder()));
    }
}
