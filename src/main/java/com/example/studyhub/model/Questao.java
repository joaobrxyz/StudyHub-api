package com.example.studyhub.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Transient;
import org.springframework.data.mongodb.core.mapping.Document;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@JsonIgnoreProperties(ignoreUnknown = true)
@Document(collection = "questoes")
public class Questao {

    // Precisa haver outra seção depois: sem ela, o trecho poderia ser a resolução inteira
    private static final Pattern ANALISE = Pattern.compile(
            "\\A\\s*#+[ \\t]*Análise[^\\n]*\\n(.+?)\\n#+[ \\t]", Pattern.DOTALL | Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);

    // Análise por alternativa, como nas provas da OAB: "* **A (Correta)**: explicação"
    private static final Pattern ALTERNATIVA = Pattern.compile(
            "^[ \\t]*[*-][ \\t]+(\\*\\*([A-E])[ \\t]*\\(.*?)(?=^[ \\t]*[*-][ \\t]+\\*\\*[A-E][ \\t]*\\(|\\z)",
            Pattern.DOTALL | Pattern.MULTILINE);

    @Id
    private String id;

    @NotBlank(message = "O enunciado não pode ser vazio.")
    private String enunciado;

    @NotBlank(message = "A resposta é obrigatória.")
    private String resposta;

    @NotEmpty(message = "A questão deve ter alternativas.")
    private String[] alternativas;

    @NotBlank(message = "A disciplina não pode ser vazio.")
    private String disciplina;

    @NotNull(message = "A dificuldade é obrigatória.")
    private Dificuldade dificuldade;

    // ESTES CAMPOS SÃO OPCIONAIS E NÃO EXIGEM VALIDAÇÃO:
    private String ano;
    private String edicao;
    private String instituicao;
    private List<String> topicos;
    private String resolucaoTexto;
    private String resolucaoVideoId;
    private boolean anulada;

    /** Endereço da questão depois de /questoes/, como "enem/2026/questao-30-prova-azul". */
    private String slug;

    /** Número da questão em cada cor de prova. */
    private Map<String, Integer> numeros;

    /** Parte da resolução que fica aberta na página da questão. Não vai para o banco. */
    @Transient
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private String analise;

    public Questao() {}

    public Questao(String enunciado, String resposta, String[] alternativas, String disciplina, String ano, Dificuldade dificuldade, String instituicao) {
        this.enunciado = enunciado;
        this.resposta = resposta;
        this.alternativas = alternativas;
        this.disciplina = disciplina;
        this.ano = ano;
        this.dificuldade = dificuldade;
        this.instituicao = instituicao;
    }

    // Getters e Setters
    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getEnunciado() {
        return enunciado;
    }

    public void setEnunciado(String enunciado) {
        this.enunciado = enunciado;
    }

    public String getResposta() {
        return resposta;
    }

    public void setResposta(String resposta) {
        this.resposta = resposta;
    }

    public String[] getAlternativas() {
        return alternativas;
    }

    public void setAlternativas(String[] alternativas) {
        this.alternativas = alternativas;
    }

    public String getDisciplina() {
        return disciplina;
    }

    public void setDisciplina(String disciplina) {
        this.disciplina = disciplina;
    }

    public String getAno() {
        return ano;
    }

    public void setAno(String ano) {
        this.ano = ano;
    }

    public Dificuldade getDificuldade() { // Alterado o tipo de retorno
        return dificuldade;
    }

    public void setDificuldade(Dificuldade dificuldade) { // Alterado o tipo do parâmetro
        this.dificuldade = dificuldade;
    }

    public String getInstituicao() {
        return instituicao;
    }

    public void setInstituicao(String instituicao) {
        this.instituicao = instituicao;
    }

    public List<String> getTopicos() {
        return topicos;
    }

    public void setTopicos(List<String> topicos) {
        this.topicos = topicos;
    }

    public String getResolucaoTexto() {
        return resolucaoTexto;
    }

    public void setResolucaoTexto(String resolucaoTexto) {
        this.resolucaoTexto = resolucaoTexto;
    }

    public String getResolucaoVideoId() {
        return resolucaoVideoId;
    }

    public void setResolucaoVideoId(String resolucaoVideoId) {
        this.resolucaoVideoId = resolucaoVideoId;
    }

    /** Anulada pela banca: continua no acervo, mas não vale acerto nem erro. */
    public boolean isAnulada() {
        return anulada;
    }

    public void setAnulada(boolean anulada) {
        this.anulada = anulada;
    }

    public String getEdicao() {
        return edicao;
    }

    public void setEdicao(String edicao) {
        this.edicao = edicao;
    }

    public String getSlug() {
        return slug;
    }

    public void setSlug(String slug) {
        this.slug = slug;
    }

    public Map<String, Integer> getNumeros() {
        return numeros;
    }

    public void setNumeros(Map<String, Integer> numeros) {
        this.numeros = numeros;
    }

    public String getAnalise() {
        return analise;
    }

    /**
     * Copia a "Análise da Questão" da resolução. Só para questões com endereço próprio.
     * Se a análise explica cada alternativa, ela é quase a resolução inteira, que é Premium:
     * abre só a explicação da alternativa do gabarito, e nada se a questão foi anulada.
     */
    public void abrirAnalise() {
        analise = null;
        if (slug == null || resolucaoTexto == null) return;
        Matcher m = ANALISE.matcher(resolucaoTexto.replace("\r\n", "\n"));
        if (m.find()) analise = soDoGabarito(m.group(1).trim());
    }

    private String soDoGabarito(String texto) {
        Matcher m = ALTERNATIVA.matcher(texto);
        boolean porAlternativa = false;
        while (m.find()) {
            porAlternativa = true;
            if (String.valueOf(m.group(2).charAt(0) - 'A').equals(resposta) && !anulada) return m.group(1).trim();
        }
        return porAlternativa ? null : texto;
    }
}
