package com.example.studyhub.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Plano de um usuário em uma trilha. O id é "usuario:trilha", então há um por par. */
@Document(collection = "planos_trilha")
public class PlanoTrilha {

    /** Como o aluno se vê em uma matéria. */
    public enum Nivel { FRACO, MEDIO, BOM, PULAR }

    @Id
    private String id;
    private LocalDate dataProva; // Null quando só há temas pulados
    private LocalDate inicio; // Dia em que o aluno escolheu esta data de prova; null nos planos antigos
    private LocalDate atualizadoEm; // Dia em que o aluno criou ou mudou o plano
    private List<Integer> dias; // 1 é segunda e 7 é domingo; null quando estuda todos os dias
    private List<Integer> minutos; // De segunda a domingo; null quando o aluno não informou o tempo
    private Map<String, Nivel> niveis = Map.of(); // Por matéria; sem registro, vale MEDIO
    private Set<String> pulados = new HashSet<>(); // Temas que o aluno já sabe, como "historia/antiguidade"

    private List<String> materias; // Curso superior: as deste semestre. Null nas trilhas com uma prova só
    private Map<String, LocalDate> provas = Map.of(); // Prova de cada matéria do semestre; sem registro, não tem data

    private Set<LocalDate> folgas = new HashSet<>(); // Dias que o aluno tirou do plano, como uma viagem
    // Dia que o aluno escolheu para um tema ou para um simulado, como "simulado/2027-01-03"
    private Map<String, LocalDate> movidos = new HashMap<>();

    public PlanoTrilha() {}

    public PlanoTrilha(String usuarioId, String trilha) {
        this.id = chave(usuarioId, trilha);
    }

    public static String chave(String usuarioId, String trilha) {
        return usuarioId + ":" + trilha;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public LocalDate getDataProva() { return dataProva; }
    public void setDataProva(LocalDate dataProva) { this.dataProva = dataProva; }
    public LocalDate getInicio() { return inicio; }
    public void setInicio(LocalDate inicio) { this.inicio = inicio; }
    public LocalDate getAtualizadoEm() { return atualizadoEm; }
    public void setAtualizadoEm(LocalDate atualizadoEm) { this.atualizadoEm = atualizadoEm; }
    public List<Integer> getDias() { return dias; }
    public void setDias(List<Integer> dias) { this.dias = dias; }
    public List<Integer> getMinutos() { return minutos; }
    public void setMinutos(List<Integer> minutos) { this.minutos = minutos; }
    public Map<String, Nivel> getNiveis() { return niveis; }
    public void setNiveis(Map<String, Nivel> niveis) { this.niveis = niveis == null ? Map.of() : niveis; }
    public List<String> getMaterias() { return materias; }
    public void setMaterias(List<String> materias) { this.materias = materias; }
    public Map<String, LocalDate> getProvas() { return provas; }
    public void setProvas(Map<String, LocalDate> provas) { this.provas = provas == null ? Map.of() : provas; }
    public Set<String> getPulados() { return pulados; }
    public void setPulados(Set<String> pulados) { this.pulados = pulados == null ? new HashSet<>() : pulados; }
    public Set<LocalDate> getFolgas() { return folgas; }
    public void setFolgas(Set<LocalDate> folgas) { this.folgas = folgas == null ? new HashSet<>() : folgas; }
    public Map<String, LocalDate> getMovidos() { return movidos; }
    public void setMovidos(Map<String, LocalDate> movidos) { this.movidos = movidos == null ? new HashMap<>() : movidos; }
}
