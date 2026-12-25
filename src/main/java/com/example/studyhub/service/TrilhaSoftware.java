package com.example.studyhub.service;

import com.example.studyhub.service.TrilhaCatalogo.Disciplina;
import com.example.studyhub.service.TrilhaCatalogo.Tema;
import com.example.studyhub.service.TrilhaCatalogo.Trilha;

import java.util.Arrays;
import java.util.List;

/** Trilha de Engenharia de Software. Cada tema é uma unidade da disciplina no banco. */
final class TrilhaSoftware {

    private TrilhaSoftware() {}

    static final Trilha TRILHA = new Trilha("engenharia-de-software", "Engenharia de Software",
            Arrays.asList(null, "", "ENIAC"), false, List.of(
            Disciplina.de("Arquitetura de Software", "Engenharia de software", "",
                    List.of(
                            "arquitetura de software"),
                    Tema.de("Introdução à arquitetura de sistemas", "",
                            "introducao a arquitetura de sistemas"),
                    Tema.de("Descrição de arquitetura de sistemas", "",
                            "descricao de arquitetura de sistemas"),
                    Tema.de("Padrões de projeto de arquitetura de sistemas", "",
                            "padroes de projeto de arquitetura de sistemas"),
                    Tema.de("Arquitetura de softwares distribuídos", "",
                            "arquitetura de softwares distribuidos"),
                    Tema.de("Modelos de arquitetura para sistemas distribuídos", "",
                            "modelos de arquitetura para"),
                    Tema.de("Arquitetura SOA", "",
                            "arquitetura soa"),
                    Tema.de("Prática de microsserviços", "",
                            "pratica de microsservicos"),
                    Tema.de("Arquiteturas de big data", "",
                            "big data")),

            Disciplina.de("Construção e Gerenciamento de Requisitos", "Engenharia de software", "",
                    List.of(
                            "gerenciamento de requisitos"),
                    Tema.de("Fundamentos da engenharia de requisitos", "",
                            "fundamentos da engenharia de requisitos"),
                    Tema.de("Requisitos de software", "",
                            "requisitos de software"),
                    Tema.de("Requisitos funcionais", "",
                            "identificar requisitos funcionais", "requisitos funcionais"),
                    Tema.de("Elicitação de requisitos", "",
                            "elicitacao de requisitos", "tecnicas de elicitacao",
                            "aplicacao de tecnicas de elicitacao de requisitos de software"),
                    Tema.de("Validação de requisitos", "",
                            "validacao de requisitos"),
                    Tema.de("Verificação de requisitos", "",
                            "verificacao de requisitos"),
                    Tema.de("Rastreabilidade de requisitos", "",
                            "rastreabilidade bidirecional de requisitos de software",
                            "rastreabilidade de requisitos"),
                    Tema.de("Gerenciamento de requisitos", "",
                            "gerenciamento de requisitos")),

            Disciplina.de("Gerência de Projetos de Software", "Engenharia de software", "",
                    List.of(
                            "gerencia de projetos"),
                    Tema.de("Conceitos de gerenciamento de projeto de software", "",
                            "conceitos de gerenciamento de projeto de software"),
                    Tema.de("Gerenciamento de riscos", "",
                            "gerenciamento de riscos"),
                    Tema.de("Estimativas de custo e tempo", "",
                            "estimativas de custo"),
                    Tema.de("Métodos ágeis e modelos de maturidade", "",
                            "metodos ageis e modelos de maturidade"),
                    Tema.de("Gerenciamento ágil de projetos", "",
                            "gerenciamento agil de projetos"),
                    Tema.de("Gerenciamento de projetos modernos", "",
                            "gerenciamento de projetos modernos"),
                    Tema.de("Equipes de alta performance", "",
                            "equipes de alta performance"),
                    Tema.de("Melhorias de processos de software", "",
                            "melhorias de processos")),

            Disciplina.de("Segurança, Auditoria e Blockchain", "Engenharia de software", "",
                    List.of(
                            "seguranca, auditoria e sistemas blockchain"),
                    Tema.de("Segurança da informação", "",
                            "seguranca da informacao"),
                    Tema.de("Segurança de redes, criptografia e certificados", "",
                            "seguranca de redes"),
                    Tema.de("Arquitetura de firewall", "",
                            "arquitetura de firewall"),
                    Tema.de("Verificação e auditoria da configuração", "",
                            "auditoria da configuracao"),
                    Tema.de("Blockchain", "",
                            "blockchain"),
                    Tema.de("Criptografia aplicada a blockchain", "",
                            "criptografia a", "criptografia aplicada a blockchain",
                            "criptografia applied to blockchain"),
                    Tema.de("Funções hash aplicadas a blockchain", "",
                            "funcoes hash aplicadas a blockchain"),
                    Tema.de("Aplicações de blockchain", "",
                            "aplicacoes de blockchain")),

            Disciplina.de("Aplicações Móveis com Flutter", "Desenvolvimento", "",
                    List.of(
                            "aplicacoes moveis"),
                    Tema.de("Introdução a Dart e Flutter", "",
                            "introducao a dart e flutter"),
                    Tema.de("Estrutura básica de aplicativos Flutter", "",
                            "estrutura basica de aplicativos"),
                    Tema.de("Modelagem de aplicativos móveis", "",
                            "modelagem e projeto de aplicativos", "modelagem de aplicativos moveis"),
                    Tema.de("Layout de interfaces no Flutter", "",
                            "compondo leiaute", "layout de interfaces no flutter"),
                    Tema.de("Widgets de entrada de dados", "",
                            "widgets de entrada"),
                    Tema.de("Programação assíncrona em Flutter", "",
                            "programacao assincrona"),
                    Tema.de("Gerenciamento de estado", "",
                            "gerenciamento de estado"),
                    Tema.de("Consumo de serviços na nuvem", "",
                            "consumo de servicos na nuvem")),

            Disciplina.de("Linguagem C#", "Desenvolvimento", "",
                    List.of(
                            "linguagem c#"),
                    Tema.de("Visual Studio", "",
                            "ambiente de desenvolvimento", "visual studio"),
                    Tema.de("Windows Forms I", "",
                            "aplicacoes visuais - i", "windows forms i"),
                    Tema.de("Windows Forms II", "",
                            "aplicacoes visuais - ii", "windows forms ii"),
                    Tema.de("Windows Forms III", "",
                            "aplicacoes visuais - iii", "windows forms iii"),
                    Tema.de("Windows Forms IV", "",
                            "aplicacoes visuais - iv", "windows forms iv"),
                    Tema.de("Relatórios I", "",
                            "aplicacao windows forms - i", "relatorios i"),
                    Tema.de("Relatórios II", "",
                            "aplicacao windows forms - ii", "relatorios ii"),
                    Tema.de("Aplicação em C# com banco de dados", "",
                            "com sgbd", "aplicacao em c# com banco de dados")),

            Disciplina.de("Linguagem C", "Desenvolvimento", "",
                    List.of(
                            "linguagem c avancado"),
                    Tema.de("Fundamentos, funções e ponteiros", "",
                            "fundamentos", "ponteiro", "recursiv", "programacao", "struct", "alocacao"),
                    Tema.de("Estruturas de dados", "",
                            "estruturas de dados", "pilha", "fila", "filas", "lista", "listas", "arvore",
                            "vetores"),
                    Tema.de("Algoritmos e complexidade", "",
                            "analise de algoritmos", "algoritmo", "ordenacao", "busca", "complexidade")),

            Disciplina.de("Bancos de Dados NoSQL", "Desenvolvimento", "",
                    List.of(
                            "nao relacional", "nosql"),
                    Tema.de("Fundamentos do NoSQL e big data", "",
                            "nosql", "big data", "esquema", "relacionais", "evolucao", "modelos de banco"),
                    Tema.de("Consistência e sistemas distribuídos", "",
                            "sistemas distribuidos", "cap", "acid", "base", "consistencia", "escalabilidade",
                            "replicacao"),
                    Tema.de("Bancos de documentos e chave-valor", "",
                            "documento", "documentos", "mongodb", "chave-valor", "redis", "dynamodb", "json",
                            "bson"),
                    Tema.de("Bancos colunares", "",
                            "colunar", "colunares", "familia de colunas", "cassandra", "hbase", "wide-column"),
                    Tema.de("Bancos de grafos", "",
                            "grafo", "grafos", "neo4j", "cypher"),
                    Tema.de("XML e RDF", "",
                            "xml", "rdf", "triplestore", "web semantica", "triplas", "sparql")),

            Disciplina.de("Layout para Web", "Desenvolvimento", "",
                    List.of(
                            "layout para web"),
                    Tema.de("Usabilidade e prototipagem", "",
                            "ihc", "usabilidade", "prototip", "design de interacao", "avaliacao",
                            "experiencia do usuario", "wireframe", "mockup", "interacao humano",
                            "acessibilidade"),
                    Tema.de("HTML, CSS e Bootstrap", "",
                            "front-end", "css", "html", "bootstrap", "responsivo", "javascript"))
    ));
}
