package com.example.studyhub.service;

import java.text.Normalizer;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * Trilhas do site e classificação das questões em disciplinas e temas.
 *
 * O catálogo é fixo porque "disciplina" e "topicos" variam entre os lotes do pipeline
 * (ex.: "Ética Profissional" e "Estatuto da OAB e Ética Profissional" são a mesma disciplina).
 */
public final class TrilhaCatalogo {

    /** Recebe as questões da disciplina que não se encaixam em nenhum tema do catálogo. */
    static final Tema OUTROS = new Tema("outros-temas", "Outros temas", "", List.of());

    private static final int TAMANHO_TERMO_CURTO = 5;

    private static final List<Trilha> TRILHAS = List.of(TrilhaOab.TRILHA);

    private TrilhaCatalogo() {}

    /** Os termos ficam sem acento e em minúsculas, como o texto depois de normalizar(). */
    public record Tema(String slug, String titulo, String baseLegal, List<String> termos) {

        static Tema de(String titulo, String baseLegal, String... termos) {
            return new Tema(gerarSlug(titulo), titulo, baseLegal, List.of(termos));
        }
    }

    public record Disciplina(String slug, String titulo, int questoesNaProva, String lei, String leiUrl,
                             List<String> nomes, List<Tema> temas) {

        static Disciplina de(String titulo, int questoesNaProva, String lei, String leiUrl,
                             List<String> nomes, Tema... temas) {
            return new Disciplina(gerarSlug(titulo), titulo, questoesNaProva, lei, leiUrl, nomes, List.of(temas));
        }

        public Optional<Tema> tema(String temaSlug) {
            if (OUTROS.slug().equals(temaSlug)) return Optional.of(OUTROS);
            return temas.stream().filter(t -> t.slug().equals(temaSlug)).findFirst();
        }
    }

    public record Trilha(String slug, String titulo, String instituicao, List<Disciplina> disciplinas) {

        public Optional<Disciplina> disciplina(String disciplinaSlug) {
            return disciplinas.stream().filter(d -> d.slug().equals(disciplinaSlug)).findFirst();
        }
    }

    public static Optional<Trilha> buscar(String slug) {
        return TRILHAS.stream().filter(t -> t.slug().equals(slug)).findFirst();
    }

    /** Vence o nome mais longo: "Direito Processual Penal" não pode cair em "Direito Penal". */
    public static Optional<Disciplina> identificarDisciplina(Trilha trilha, String nomeNoBanco) {
        String texto = " " + normalizar(nomeNoBanco) + " ";
        return trilha.disciplinas().stream()
                .filter(d -> tamanhoDoNome(d, texto) > 0)
                .max(Comparator.comparingInt(d -> tamanhoDoNome(d, texto)));
    }

    private static int tamanhoDoNome(Disciplina disciplina, String texto) {
        return disciplina.nomes().stream().filter(texto::contains).mapToInt(String::length).max().orElse(0);
    }

    /**
     * A taxonomia do pipeline decide, do nível mais amplo para o mais específico. O enunciado só é
     * usado quando ela não aponta nenhum tema, porque ele cita assuntos laterais.
     */
    public static Tema classificar(Disciplina disciplina, List<String> topicos, String enunciado) {
        // O primeiro nível é a própria disciplina e não ajuda a separar os temas.
        List<String> niveis = topicos == null || topicos.size() < 2 ? List.of() : topicos.subList(1, topicos.size());
        for (String nivel : niveis) {
            Tema tema = melhorTema(disciplina, nivel);
            if (tema != OUTROS) return tema;
        }
        return melhorTema(disciplina, enunciado);
    }

    private static Tema melhorTema(Disciplina disciplina, String bruto) {
        String texto = normalizar(bruto);
        Tema melhor = OUTROS;
        long maior = 0;
        for (Tema tema : disciplina.temas()) {
            // Termos longos são mais específicos: "acao rescisoria" vale mais que "acao".
            long pontos = tema.termos().stream().filter(t -> contem(texto, t)).mapToInt(String::length).sum();
            if (pontos > maior) {
                maior = pontos;
                melhor = tema;
            }
        }
        return melhor;
    }

    /**
     * Procura o termo no começo de uma palavra, para aceitar plurais e derivados ("licitac").
     * Termos curtos precisam ser a palavra inteira: "juri" não é "juridico" nem "mora" é "moral".
     */
    static boolean contem(String texto, String termo) {
        for (int i = texto.indexOf(termo); i >= 0; i = texto.indexOf(termo, i + 1)) {
            boolean comecaPalavra = i == 0 || !Character.isLetterOrDigit(texto.charAt(i - 1));
            if (!comecaPalavra) continue;
            if (termo.length() > TAMANHO_TERMO_CURTO) return true;

            int fim = i + termo.length();
            if (texto.startsWith("s", fim)) fim++;
            if (fim == texto.length() || !Character.isLetterOrDigit(texto.charAt(fim))) return true;
        }
        return false;
    }

    static String normalizar(String texto) {
        if (texto == null) return "";
        return Normalizer.normalize(texto, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT);
    }

    static String gerarSlug(String titulo) {
        return normalizar(titulo).replaceAll("[^a-z0-9]+", "-").replaceAll("^-|-$", "");
    }
}
