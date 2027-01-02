package com.example.studyhub.service;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Confere o cálculo com notas oficiais de participantes, dos microdados públicos do Inep, que são anônimos. */
class NotaTriTest {

    /** Gabarito da prova azul pelo idioma, com X nas questões que o Inep tirou do cálculo. */
    private static final Map<String, String> GABARITOS = Map.ofEntries(
            Map.entry("2023i", "BBDABDACEEDCCDBADBDEDCCEBCACEACAACAACACBBEAAECDAEECABAACEAADECBDAABCDCABADCDEABAABCDDEBADBDBEABDABDCACDBECDDDBCAAABBACCCADEBECCCEDAEEEDBCCDEEABCBEDCEABBEBDABDDAXDAXECAADDCCBEBEABCC"),
            Map.entry("2023e", "AAEBADACEEDCCDBADBDEDCCEBCACEACAACAACACBBEAAECDAEECABAACEAADECBDAABCDCABADCDEABAABCDDEBADBDBEABDABDCACDBECDDDBCAAABBACCCADEBECCCEDAEEEDBCCDEEABCBEDCEABBEBDABDDAXDAXECAADDCCBEBEABCC"),
            Map.entry("2024i", "CAAAEECBECEDDCBDEDDCECBDCBCEADBBDBDDCBEDADEEBCECEBEBCDBADDEBBABCDCAECEDADBAEABEADCEDADACBCBCEAACDEDCAAEDDDEBBDDBECCAEDBBAAACCAEEXCBBCEDABBABBADDDBBCECEADCEBCCCDBADCBEDAECADACDBCECE"),
            Map.entry("2024e", "CDDDAECBECEDDCBDEDDCECBDCBCEADBBDBDDCBEDADEEBCECEBEBCDBADDEBBABCDCAECEDADBAEABEADCEDADACBCBCEAACDEDCAAEDDDEBBDDBECCAEDBBAAACCAEEXCBBCEDABBABBADDDBBCECEADCEBCCCDBADCBEDAECADACDBCECE"),
            Map.entry("2025i", "DDDEAECDCEBCECAECAEBCBCBEBABABDEBCEDABCABADDCEDECADCEEDCADBDEBBACDDECBADABBCABACEEDDBCBCEADDCDCBDDCDAEAAEAECEEBDBBCCDCBBBDXBXDCEAEEXABACBECECCADDBECBDDDACBECCDEABBADEDEABEXAXCCBEAD"),
            Map.entry("2025e", "BADDCECDCEBCECAECAEBCBCBEBABABDEBCEDABCABADDCEDECADCEEDCADBDEBBACDDECBADABBCABACEEDDBCBCEADDCDCBDDCDAEAAEAECEEBDBBCCDCBBBDXBXDCEAEEXABACBECECCADDBECBDDDACBECCDEABBADEDEABEXAXCCBEAD"));

    /** Ano, dia, idioma, as duas notas oficiais, na ordem da prova, e as respostas na prova azul. */
    private static final String[][] OFICIAIS = {
            {"2023", "1", "i", "345.6", "411.6", "DCDDBBACAEBBDCAADCCEACBBBEDADEEEACDBECADBECCACDEEEDEDAABDCDDECBCDEEDBCCEADEEBBDACDBECAEBDE"},
            {"2023", "2", "i", "487.2", "340.5", "ABCDEACBEDCCEEBBECDECEDAEDCDCEAAAAACDCACEEEEDBEEBEBCCDCCBBDCCBCDCDCBDECDDDBAABCDBADBDCEBEE"},
            {"2023", "1", "i", "494.9", "561.5", "BBEABBEAAAACCDDBBDDADAEBCCBCABDCABACAAEBBECABCDADACABBABAAACECADBAECDCCDADCDAEDAABBEDAADDD"},
            {"2023", "2", "i", "434.6", "458", "EBDBEDDCACEECBEAABBEAACCACBCCDDAABDEACAECDDACDCEEACCDCBCBDCEAAEDCABCDADEDDEDADEBDDBCABDBAC"},
            {"2023", "1", "i", "691.6", "683", "BBDABDACEEDCCBBADCDCDCCEBBADEACABCAECACBBEAAEDDAEECABBDDEAADECBDAABCDCABADCDAABDDBCDDEBADB"},
            {"2023", "2", "i", "640.3", "869.1", "BBEABBADCCAEEBECEEBDEDDBBBCDCCACEBECBCBDADEABBCCDEEABEBEDCEABBEBDABCDACDADECAADDCCBEEEBACC"},
            {"2024", "1", "e", "363.3", "402.1", "ECEBADEBACEBDAECBDAECADEBDABDCEDDACEAEDBECCEAACEDBEACDBEADEBCEADBEBDACEBDACCADBECABEDADAEC"},
            {"2024", "2", "i", "405.1", "379.9", "CAADDBADCCECAAAAABADABABBCDEBABAACDADCBCBEEABBEEDBBECACBDDCCCDEABEAEEAAEAEBCBECDCACEACBCEA"},
            {"2024", "1", "i", "671.2", "762.2", "CAABEECBECEDDABDEDDCECBBCBCEADDBDBDACBEDADEEBCECEBEBCDBADDEBBDBCDCAECEDADBAEABEADCEDADACCC"},
            {"2024", "2", "i", "686.2", "855.5", "CCECACDCDCAAECDDEBBDBBBCAAEDBBDAACEAEEBDBCDCDABBABBADDDCBCEBEADCDBCCCDBEDCAEDAECCDACDBCECE"},
            {"2025", "1", "e", "359.2", "364", "ABCBDACDBECBBDCBCADDBCADBECBDACACDABDBCDBDBCBCDBBCDACEBDBCBACDBDBDECABDACBBDBBADACCB-DCBDA"},
            {"2025", "2", "i", "511.3", "332.4", "ABCEBBEDEEAEAAEECDCCEAEBEBBDDACDDCBEAEADCBCADDACCADEEBEDABBDACBADEBADCCAADDCBACEDBBCEABACB"},
            {"2025", "1", "i", "574", "586", "EDEDAECDCEACBEAEBAEBBBCBBBACEDDCCDEAAACADADDCEBCCDBEBEDCAAEDEBBDCBAEDDACADDEAAACCEBDACACEC"},
            {"2025", "2", "i", "535", "582.3", "EDCAEBBDCDACEAADEEACCCEDCCBBDDBEAADEDECEBBDCCCCBDCCCACDBDEEDDDCCAABCDEAABDDDADCAABDECBBDDA"},
            {"2025", "1", "i", "683.4", "547.2", "DDDEAE-DCEBCEEAECAEBCBABEBABABDEBACDABCABABDCBAECBCBEAADADACEBBECAEEDEAEADCBABDDEACDABBCAB"},
            {"2025", "2", "i", "674.7", "876.7", "DDCECBDDCDAECAAAEDEEBDBDBCBCEADDDEBDCDACDBABACBEDACCADDBECBDDDACBECCDEABBADCDEABEAABACBEAD"}};

    private final ParametrosTri parametros = new ParametrosTri();

    @Test
    void chegaANotaOficial() {
        for (String[] o : OFICIAIS) {
            int inicio = (Integer.parseInt(o[1]) - 1) * 90;
            String gabarito = GABARITOS.get(o[0] + o[2]);
            Map<String, ParametrosTri.Questao> prova = parametros.doAno(Integer.parseInt(o[0]));
            Map<NotaTri.Area, List<NotaTri.Item>> itens = new EnumMap<>(NotaTri.Area.class);
            Map<NotaTri.Area, List<Boolean>> acertos = new EnumMap<>(NotaTri.Area.class);
            for (int i = 0; i < 90; i++) {
                int numero = inicio + i + 1;
                ParametrosTri.Questao q = prova.getOrDefault(String.valueOf(numero), prova.get(numero + o[2]));
                if (q == null) continue;
                itens.computeIfAbsent(q.area(), a -> new ArrayList<>()).add(q.item());
                acertos.computeIfAbsent(q.area(), a -> new ArrayList<>()).add(o[5].charAt(i) == gabarito.charAt(inicio + i));
            }
            NotaTri.Area primeira = inicio == 0 ? NotaTri.Area.LC : NotaTri.Area.CN;
            NotaTri.Area segunda = inicio == 0 ? NotaTri.Area.CH : NotaTri.Area.MT;
            String caso = o[0] + ", dia " + o[1];
            assertEquals(Double.parseDouble(o[3]), NotaTri.calcular(primeira, itens.get(primeira), acertos.get(primeira)), 0.06, caso);
            assertEquals(Double.parseDouble(o[4]), NotaTri.calcular(segunda, itens.get(segunda), acertos.get(segunda)), 0.06, caso);
        }
    }

    @Test
    void temQuatroAreasEmTodosOsAnos() {
        assertEquals(15, parametros.cores().keySet().size());
        for (int ano : parametros.cores().keySet()) {
            Map<NotaTri.Area, Integer> porArea = new EnumMap<>(NotaTri.Area.class);
            parametros.doAno(ano).values().forEach(q -> porArea.merge(q.area(), 1, Integer::sum));
            assertEquals(4, porArea.size(), "áreas de " + ano);
            porArea.forEach((area, questoes) -> assertTrue(questoes >= 38, ano + " " + area + " " + questoes));
        }
    }

    /** O arquivo de 2009 tinha 141.931 no lugar de 1.41931, e a nota sairia errada sem nenhum aviso. */
    @Test
    void naoTemCasaDecimalTrocada() {
        for (int ano : parametros.cores().keySet()) {
            parametros.doAno(ano).forEach((numero, q) -> assertTrue(
                    q.item().a() > 0 && q.item().a() < 10 && Math.abs(q.item().b()) < 100 && q.item().c() >= 0 && q.item().c() <= 0.5,
                    ano + ", questão " + numero));
        }
    }
}
