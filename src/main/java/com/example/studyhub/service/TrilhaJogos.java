package com.example.studyhub.service;

import com.example.studyhub.service.TrilhaCatalogo.Disciplina;
import com.example.studyhub.service.TrilhaCatalogo.Tema;
import com.example.studyhub.service.TrilhaCatalogo.Trilha;

import java.util.Arrays;
import java.util.List;

/** Trilha de Jogos Digitais, com as disciplinas de criação, arte e som. */
final class TrilhaJogos {

    private TrilhaJogos() {}

    static final Trilha TRILHA = new Trilha("jogos-digitais", "Jogos Digitais",
            Arrays.asList(null, "", "ENIAC"), false, List.of(
            Disciplina.de("Game Engine 2D", "Criação de jogos", "",
                    List.of(
                            "game engine"),
                    Tema.de("Game design e seus elementos", "",
                            "game design e seus elementos"),
                    Tema.de("Introdução ao design de games", "",
                            "introducao ao design de games"),
                    Tema.de("Construct 2: introdução", "",
                            "construct2: introducao", "construct 2: introducao"),
                    Tema.de("Construct 2: elementos de jogos", "",
                            "construct2: elementos", "construct 2: elementos"),
                    Tema.de("Construct 2: lógica de jogo", "",
                            "construct2: logica", "construct 2: logica"),
                    Tema.de("Comunicação em equipes multidisciplinares", "",
                            "equipes multidisciplinares"),
                    Tema.de("Design de experiências", "",
                            "design de experiencias"),
                    Tema.de("Gamificação", "",
                            "gamificacao")),

            Disciplina.de("Criação de Cenários e Personagens", "Arte e som", "",
                    List.of(
                            "cenarios e personagens"),
                    Tema.de("Gêneros e sistemas de jogos", "",
                            "game design", "generos de jogos", "generos e sistemas", "design de sistemas", "mecanica"),
                    Tema.de("Narrativa e personagens", "",
                            "narrativa", "personagem", "personagens", "dramatic", "escrita criativa", "roteiro",
                            "storytelling"),
                    Tema.de("Cenários e level design", "",
                            "level design", "cenario", "cenarios", "fases", "ambienta"),
                    Tema.de("Gamificação e novas tecnologias", "",
                            "gamificacao", "realidade aumentada", "realidade virtual", "engajamento",
                            "interacao humano"),
                    Tema.de("Animação e produção", "",
                            "animacao", "producao", "ferramentas", "prototip")),

            Disciplina.de("Ferramentas para Desenvolvimento Gráfico", "Arte e som", "",
                    List.of(
                            "desenvolvimento grafico"),
                    Tema.de("Imagem digital: bitmap e vetor", "",
                            "imagem digital", "teoria da imagem", "bitmap", "fotografia", "pixels", "resolucao",
                            "formatos", "cor", "cores"),
                    Tema.de("Ilustração vetorial", "",
                            "vetorial", "inkscape", "bezier", "vetores"),
                    Tema.de("Edição de imagens", "",
                            "processamento de imagens", "gimp", "camadas", "filtros", "edicao de imagens"),
                    Tema.de("Pixel art e pintura digital", "",
                            "pixel art", "pintura digital", "pincel", "desenho digital", "hardware grafico",
                            "mesas digitalizadoras")),

            Disciplina.de("Efeitos de Som e Trilha Sonora", "Arte e som", "",
                    List.of(
                            "efeitos de som"),
                    Tema.de("Introdução ao som", "",
                            "introducao ao som"),
                    Tema.de("História da sonorização para jogos", "",
                            "breve historia da sonorizacao", "historia da sonorizacao"),
                    Tema.de("Produção sonora na indústria de jogos", "",
                            "producao sonora na industria"),
                    Tema.de("Avanços nos sons e nas músicas para jogos", "",
                            "avancos nos sons"),
                    Tema.de("Gravação de sons", "",
                            "gravacao de sons"),
                    Tema.de("Sonorização do audiovisual", "",
                            "sonorizacao do audiovisual"),
                    Tema.de("Música no audiovisual", "",
                            "musica no audiovisual"),
                    Tema.de("Som para animação digital 2D", "",
                            "som para animacao digital 2d"))
    ));
}
