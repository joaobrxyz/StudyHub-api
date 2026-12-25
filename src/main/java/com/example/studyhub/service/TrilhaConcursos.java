package com.example.studyhub.service;

import com.example.studyhub.service.TrilhaCatalogo.Disciplina;
import com.example.studyhub.service.TrilhaCatalogo.Tema;
import com.example.studyhub.service.TrilhaCatalogo.Trilha;

import java.util.Arrays;
import java.util.List;

/** Trilha com as matérias que se repetem em concursos de bancas diferentes. */
final class TrilhaConcursos {

    private TrilhaConcursos() {}

    static final Trilha TRILHA = new Trilha("concursos", "Concursos",
            Arrays.asList("Gerado com ia", "BANESTES - FGV", "FGV", "DPE-RS", "CEBRASPE - TCE/MS", "Cebraspe", "Vunesp", "FCC", "Bancos",
                    "Mindsight", "Gupy"), false, List.of(
            Disciplina.de("Raciocínio Lógico", "Conhecimentos básicos", "",
                    List.of(
                            "raciocinio logico"),
                    Tema.de("Proposições e tabela-verdade", "",
                            "tabela-verdade", "tabelas-verdade", "tabela verdade", "bicondicional", "disjuncao",
                            "conjuncao", "proposic", "condicional", "logica proposicional",
                            "valores de verdade", "conectiv", "tautologia"),
                    Tema.de("Negação e equivalência", "",
                            "negacao", "equivalencia", "de morgan", "contrapositiva", "modus"),
                    Tema.de("Argumentos, silogismos e quantificadores", "",
                            "silogis", "quadrado de oposicao", "quantificador", "categoric", "argument",
                            "deduc", "dedutiv", "inferencia", "verdades e mentiras", "verdade e mentira",
                            "contradicao"),
                    Tema.de("Conjuntos e diagramas", "",
                            "conjunto", "venn", "interseccao", "uniao"),
                    Tema.de("Sequências e padrões", "",
                            "sequencia", "padroes", "progressao", "sucess"),
                    Tema.de("Associação, ordem e calendário", "",
                            "associacao", "calendario", "ordenacao", "ordem", "posic", "parentesco", "data",
                            "datas", "dias"),
                    Tema.de("Contagem e probabilidade", "",
                            "combinatoria", "probabilidade", "anagrama", "principio multiplicativo", "permutac",
                            "contagem", "casa dos pombos", "combinac"),
                    Tema.de("Matemática básica", "",
                            "matematica basica", "aritmetica", "algebra", "porcentagem", "proporc", "geometria", "estatistica",
                            "equac", "regra de tres", "grandezas", "media", "matrizes", "razao", "unidades",
                            "fracoes", "triangul")),

            Disciplina.de("Língua Portuguesa", "Conhecimentos básicos", "",
                    List.of(
                            "lingua portuguesa"),
                    Tema.de("Interpretação de texto", "",
                            "interpretacao", "compreensao", "tipologia", "genero", "ironia", "finalidade",
                            "comunicacao", "inferencia", "figuras de linguagem"),
                    Tema.de("Vocabulário e semântica", "",
                            "semantica", "vocabulario", "sinonim", "substituicao de termos", "sentido",
                            "significa", "polissemia"),
                    Tema.de("Coesão e conectivos", "",
                            "coesao", "coerencia", "conectiv", "conjunc", "referenciacao", "operadores"),
                    Tema.de("Concordância, regência e crase", "",
                            "concordancia", "regencia", "crase"),
                    Tema.de("Sintaxe, verbos e pronomes", "",
                            "sintaxe", "sintatic", "voz verbal", "vozes", "verbo", "verbal", "verbais",
                            "pronom", "colocacao", "oracoes", "morfolog", "classes de palavras", "gramatica"),
                    Tema.de("Pontuação e ortografia", "",
                            "pontuacao", "virgula", "ortograf", "acentuacao", "hifen", "redacao oficial")),

            Disciplina.de("Direito Administrativo", "Direito", "",
                    List.of(
                            "direito administrativo", "licitacoes e contratos"),
                    Tema.de("Licitações e contratos", "",
                            "licitac", "contrato", "contratos", "adjudicacao", "habilitacao",
                            "termo de referencia", "propostas", "registro de precos", "14.133", "aditivos",
                            "recebimento do objeto"),
                    Tema.de("Atos e poderes administrativos", "",
                            "ato administrativo", "atos administrativos", "poder", "poderes", "autotutela",
                            "discricionari", "abuso", "principios"),
                    Tema.de("Organização administrativa", "",
                            "organizacao administrativa", "administracao publica indireta", "autarquia",
                            "delegacao", "convenio", "descentraliza"),
                    Tema.de("Agentes públicos e ética", "",
                            "agente publico", "agentes publicos", "servidor", "servidores", "cargo", "etica",
                            "improbidade"),
                    Tema.de("Controle e tribunais de contas", "",
                            "controle", "tribunal de contas", "tribunais de contas", "auditoria", "fiscalizacao"),
                    Tema.de("Responsabilidade do Estado e bens públicos", "",
                            "responsabilidade civil", "bens publicos", "intervencao", "servicos publicos",
                            "responsabilizacao")),

            Disciplina.de("Direito Constitucional", "Direito", "",
                    List.of(
                            "direito constitucional"),
                    Tema.de("Direitos e garantias fundamentais", "",
                            "direitos fundamentais", "direitos individuais", "direitos sociais", "liberdade",
                            "acao popular", "mandado", "garantias", "nacionalidade"),
                    Tema.de("Organização do Estado e servidores", "",
                            "organizacao do estado", "competencia", "competencias", "federac", "servidores",
                            "administracao publica", "municipio"),
                    Tema.de("Poderes e funções essenciais", "",
                            "poder legislativo", "poder executivo", "poder judiciario",
                            "organizacao dos poderes", "funcoes essenciais", "ministerio publico", "defensoria",
                            "controle externo", "processo legislativo", "tribunal de contas")),

            Disciplina.de("Tecnologia da Informação", "Conhecimentos específicos", "",
                    List.of(
                            "banco de dados", "ciencia da computacao", "conhecimentos especificos",
                            "seguranca da informacao", "contratacao de ti", "gestao de ti",
                            "tecnologia da informacao", "itil", "redes de computadores", "programacao",
                            "informatica", "inteligencia artificial", "gerenciamento de projetos",
                            "governanca de ti"),
                    Tema.de("Banco de dados", "",
                            "banco de dados", "bancos de dados", "sql", "sgbd", "modelagem", "olap",
                            "normalizacao", "crud"),
                    Tema.de("Programação e desenvolvimento web", "",
                            "programacao", "desenvolvimento web", "javascript", "jquery", "html", "python",
                            "algoritmo", "estruturas de dados", "orientada a objetos", "ajax", "sintaxe"),
                    Tema.de("Engenharia de software e projetos", "",
                            "engenharia de software", "metodologias ageis", "scrum", "requisitos", "uml",
                            "projetos", "pmbok", "testes de software"),
                    Tema.de("Segurança da informação", "",
                            "seguranca", "criptografia", "27001", "27005", "backup", "phishing", "ransomware",
                            "autenticacao", "lgpd"),
                    Tema.de("Redes e infraestrutura", "",
                            "redes", "rede", "sistemas operacionais", "arquitetura de computadores", "802.11",
                            "nuvem", "protocolo", "memoria", "hardware"),
                    Tema.de("Governança, ITIL e contratação de TI", "",
                            "governanca", "itil", "cobit", "gestao de ti", "contratacao", "gestao de servicos",
                            "servicos de ti", "inteligencia artificial"))
    ));
}
