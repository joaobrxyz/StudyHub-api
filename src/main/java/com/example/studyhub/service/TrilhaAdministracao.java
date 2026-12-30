package com.example.studyhub.service;

import com.example.studyhub.service.TrilhaCatalogo.Disciplina;
import com.example.studyhub.service.TrilhaCatalogo.Tema;
import com.example.studyhub.service.TrilhaCatalogo.Trilha;

import java.util.List;

/** Curso de Administração. Economia é a mesma matéria do curso de Direito, com as mesmas questões e cartões. */
final class TrilhaAdministracao {

    private static final String BASE = "Áreas da Administração";

    private TrilhaAdministracao() {}

    static final Trilha TRILHA = new Trilha("administracao", "Administração", List.of("Autoral StudyHub", "ENADE"), false,
            List.of(
                    Disciplina.de("Teorias da Administração", BASE, "", List.of("teorias da administracao"),
                            Tema.de("Administração científica e clássica", "", "administracao cientifica e classica"),
                            Tema.de("Burocracia e relações humanas", "", "burocracia e relacoes humanas"),
                            Tema.de("Abordagens sistêmica e contingencial", "", "abordagens sistemica e contingencial"),
                            Tema.de("Funções administrativas", "", "funcoes administrativas"),
                            Tema.de("Estrutura organizacional", "", "estrutura organizacional"),
                            Tema.de("Decisão e gestão contemporânea", "", "decisao e gestao contemporanea")),
                    Disciplina.de("Marketing", BASE, "", List.of("marketing"),
                            Tema.de("Fundamentos e composto de marketing", "", "fundamentos e composto de marketing"),
                            Tema.de("Comportamento do consumidor", "", "comportamento do consumidor"),
                            Tema.de("Segmentação e posicionamento", "", "segmentacao e posicionamento"),
                            Tema.de("Pesquisa de marketing", "", "pesquisa de marketing"),
                            Tema.de("Produto, marca e preço", "", "produto, marca e preco"),
                            Tema.de("Distribuição, comunicação e digital", "", "distribuicao, comunicacao e digital")),
                    Disciplina.de("Gestão de Pessoas", BASE, "", List.of("gestao de pessoas"),
                            Tema.de("Recrutamento e seleção", "", "recrutamento e selecao"),
                            Tema.de("Treinamento e desenvolvimento", "", "treinamento e desenvolvimento"),
                            Tema.de("Avaliação de desempenho", "", "avaliacao de desempenho"),
                            Tema.de("Motivação", "", "motivacao"),
                            Tema.de("Liderança e cultura", "", "lideranca e cultura"),
                            Tema.de("Remuneração e relações de trabalho", "", "remuneracao e relacoes de trabalho")),
                    Disciplina.de("Administração Financeira", BASE, "", List.of("administracao financeira"),
                            Tema.de("Demonstrações e indicadores", "", "demonstracoes e indicadores"),
                            Tema.de("Capital de giro", "", "capital de giro"),
                            Tema.de("Matemática financeira", "", "matematica financeira"),
                            Tema.de("Análise de investimentos", "", "analise de investimentos"),
                            Tema.de("Risco e fontes de recursos", "", "risco e fontes de recursos"),
                            Tema.de("Custos e ponto de equilíbrio", "", "custos e ponto de equilibrio")),
                    Disciplina.de("Produção e Logística", BASE, "", List.of("producao e logistica"),
                            Tema.de("Sistemas de produção", "", "sistemas de producao"),
                            Tema.de("Planejamento e controle da produção", "", "planejamento e controle da producao"),
                            Tema.de("Gestão de estoques", "", "gestao de estoques"),
                            Tema.de("Qualidade", "", "qualidade"),
                            Tema.de("Logística e cadeia de suprimentos", "", "logistica e cadeia de suprimentos"),
                            Tema.de("Produtividade e pesquisa operacional", "", "produtividade e pesquisa operacional")),
                    Disciplina.de("Estratégia Empresarial", BASE, "", List.of("estrategia empresarial"),
                            Tema.de("Análise do ambiente", "", "analise do ambiente"),
                            Tema.de("Cinco forças e vantagem competitiva", "", "cinco forcas e vantagem competitiva"),
                            Tema.de("Planejamento estratégico e BSC", "", "planejamento estrategico e bsc"),
                            Tema.de("Crescimento e portfólio", "", "crescimento e portfolio"),
                            Tema.de("Inovação e novos negócios", "", "inovacao e novos negocios"),
                            Tema.de("Ética, governança e sustentabilidade", "", "etica, governanca e sustentabilidade")),
                    Disciplina.de("Contabilidade", BASE, "", List.of("contabilidade"),
                            Tema.de("Patrimônio e princípios", "", "patrimonio e principios"),
                            Tema.de("Débito e crédito", "", "debito e credito"),
                            Tema.de("Balanço patrimonial", "", "balanco patrimonial"),
                            Tema.de("Demonstração do resultado", "", "demonstracao do resultado"),
                            Tema.de("Estoques e depreciação", "", "estoques e depreciacao"),
                            Tema.de("Orçamento e controladoria", "", "orcamento e controladoria")),
                    Disciplina.de("Sistemas de Informação", BASE, "", List.of("sistemas de informacao"),
                            Tema.de("Dado, informação e conhecimento", "", "dado, informacao e conhecimento"),
                            Tema.de("Tipos de sistemas", "", "tipos de sistemas"),
                            Tema.de("ERP, CRM e processos", "", "erp, crm e processos"),
                            Tema.de("Dados e BI", "", "dados e bi"),
                            Tema.de("Segurança e LGPD", "", "seguranca e lgpd"),
                            Tema.de("Transformação digital e IA", "", "transformacao digital e ia")),
                    Disciplina.de("Comportamento Organizacional", BASE, "", List.of("comportamento organizacional"),
                            Tema.de("Personalidade, valores e percepção", "", "personalidade, valores e percepcao"),
                            Tema.de("Grupos e equipes", "", "grupos e equipes"),
                            Tema.de("Comunicação", "", "comunicacao"),
                            Tema.de("Conflito e negociação", "", "conflito e negociacao"),
                            Tema.de("Poder e política", "", "poder e politica"),
                            Tema.de("Clima, mudança e bem-estar", "", "clima, mudanca e bem-estar")),
                    Disciplina.de("Métodos Quantitativos", BASE, "", List.of("metodos quantitativos"),
                            Tema.de("Estatística descritiva", "", "estatistica descritiva"),
                            Tema.de("Probabilidade", "", "probabilidade"),
                            Tema.de("Amostragem e pesquisa", "", "amostragem e pesquisa"),
                            Tema.de("Correlação e previsão", "", "correlacao e previsao"),
                            Tema.de("Programação linear", "", "programacao linear"),
                            Tema.de("Decisão e projetos", "", "decisao e projetos")),
                    economia(),
                    Disciplina.de("Departamento Pessoal", "Outras matérias", "", List.of("departamento pessoal"),
                            Tema.de("Contrato de trabalho", "", "contrato de trabalho"),
                            Tema.de("Jornada e descanso", "", "jornada e descanso"),
                            Tema.de("Salário e folha", "", "salario e folha"),
                            Tema.de("Férias e décimo terceiro", "", "ferias e decimo terceiro"),
                            Tema.de("Rescisão e FGTS", "", "rescisao e fgts"),
                            Tema.de("Saúde e segurança", "", "saude e seguranca")),
                    Disciplina.de("Legislação para Negócios", "Outras matérias", "", List.of("legislacao para negocios"),
                            Tema.de("Consumidor e fornecedor", "", "consumidor e fornecedor"),
                            Tema.de("Prazos, vícios e garantia", "", "prazos, vicios e garantia"),
                            Tema.de("Publicidade e práticas abusivas", "", "publicidade e praticas abusivas"),
                            Tema.de("Empresário e sociedades", "", "empresario e sociedades"),
                            Tema.de("Contratos", "", "contratos"),
                            Tema.de("Marcas e patentes", "", "marcas e patentes"))));

    private static Disciplina economia() {
        Disciplina d = TrilhaDireito.TRILHA.disciplina("economia").orElseThrow();
        return new Disciplina(d.slug(), d.titulo(), "Outras matérias", 0, d.lei(), d.leiUrl(), d.area(), d.nomes(), d.temas());
    }
}
