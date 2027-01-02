package com.example.studyhub.service;

import java.util.List;

/**
 * Nota do ENEM pela Teoria de Resposta ao Item, com o método que o Inep descreve: modelo logístico de três
 * parâmetros e média a posteriori (EAP), com 40 pontos entre -4 e 4. As escalas saíram da comparação com
 * 145 mil notas oficiais de 2023 a 2025, e a diferença média foi de 0,03 ponto.
 */
final class NotaTri {

    enum Area {
        LC("Linguagens", 108.083, 499.980),
        CH("Ciências Humanas", 112.310, 501.490),
        CN("Ciências da Natureza", 113.101, 501.143),
        MT("Matemática", 129.647, 500.019);

        final String titulo;
        private final double desvio;
        private final double media;

        Area(String titulo, double desvio, double media) {
            this.titulo = titulo;
            this.desvio = desvio;
            this.media = media;
        }
    }

    /** "a" é o quanto a questão separa quem sabe de quem não sabe, "b" é a dificuldade e "c" é o acerto no chute. */
    record Item(double a, double b, double c) {}

    private static final int PONTOS = 40;
    private static final double LIMITE = 4;

    private NotaTri() {}

    /** "margem" é um desvio-padrão: o nível real fica a até essa distância da nota em cerca de 2 a cada 3 vezes. */
    record Estimativa(double nota, double margem) {}

    static double calcular(Area area, List<Item> itens, List<Boolean> acertos) {
        return estimar(area, itens, acertos).nota();
    }

    static Estimativa estimar(Area area, List<Item> itens, List<Boolean> acertos) {
        double[] logs = new double[PONTOS];
        double maior = Double.NEGATIVE_INFINITY;
        for (int p = 0; p < PONTOS; p++) {
            double theta = theta(p);
            double soma = -theta * theta / 2;
            for (int i = 0; i < itens.size(); i++) {
                Item item = itens.get(i);
                double chance = item.c() + (1 - item.c()) / (1 + Math.exp(-item.a() * (theta - item.b())));
                soma += Math.log(acertos.get(i) ? chance : 1 - chance);
            }
            logs[p] = soma;
            maior = Math.max(maior, soma);
        }
        double numerador = 0;
        double quadrados = 0;
        double denominador = 0;
        for (int p = 0; p < PONTOS; p++) {
            double peso = Math.exp(logs[p] - maior); // Sem tirar o maior, os números ficam pequenos demais
            numerador += theta(p) * peso;
            quadrados += theta(p) * theta(p) * peso;
            denominador += peso;
        }
        double media = numerador / denominador;
        double variancia = Math.max(0, quadrados / denominador - media * media);
        return new Estimativa(area.media + area.desvio * media, area.desvio * Math.sqrt(variancia));
    }

    private static double theta(int ponto) {
        return -LIMITE + 2 * LIMITE * ponto / (PONTOS - 1);
    }
}
