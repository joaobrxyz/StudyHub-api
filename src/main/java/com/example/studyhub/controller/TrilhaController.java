package com.example.studyhub.controller;

import com.example.studyhub.dto.AgendaDTO;
import com.example.studyhub.dto.AulaTrilhaDTO;
import com.example.studyhub.dto.DemonstracaoDTO;
import com.example.studyhub.dto.DisciplinaTrilhaDTO;
import com.example.studyhub.dto.FolgaDTO;
import com.example.studyhub.dto.MateriaDTO;
import com.example.studyhub.dto.MoverTemaDTO;
import com.example.studyhub.dto.PlanoDoDiaDTO;
import com.example.studyhub.dto.PlanoTrilhaDTO;
import com.example.studyhub.dto.PreviaPlanoDTO;
import com.example.studyhub.dto.ProgressoTrilhaDTO;
import com.example.studyhub.dto.ProvaDTO;
import com.example.studyhub.dto.SemestreDTO;
import com.example.studyhub.dto.TemaDetalheDTO;
import com.example.studyhub.dto.TemaPuladoDTO;
import com.example.studyhub.dto.TrilhaDTO;
import com.example.studyhub.model.AulaTrilha;
import com.example.studyhub.model.Questao;
import com.example.studyhub.model.Simulado;
import com.example.studyhub.model.Usuario;
import com.example.studyhub.service.SimuladoService;
import com.example.studyhub.service.TrilhaService;
import com.example.studyhub.service.UsuarioService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/trilhas")
public class TrilhaController {

    @Autowired
    private TrilhaService trilhaService;

    @Autowired
    private SimuladoService simuladoService;

    @Autowired
    private UsuarioService usuarioService;

    @GetMapping
    public ResponseEntity<List<ProgressoTrilhaDTO>> listarProgresso() {
        return ResponseEntity.ok(trilhaService.listarProgresso(usuarioService.verificarAutenticacao()));
    }

    @GetMapping("/plano-do-dia")
    public ResponseEntity<List<PlanoDoDiaDTO>> planoDoDia() {
        return ResponseEntity.ok(trilhaService.planoDoDia(usuarioService.verificarAutenticacao()));
    }

    // Pública: é o que o visitante experimenta antes de criar a conta
    @GetMapping("/{slug}/demonstracao")
    public ResponseEntity<DemonstracaoDTO> demonstracao(@PathVariable String slug) {
        return ResponseEntity.ok(trilhaService.demonstracao(slug));
    }

    // Públicas: a página "Monte seu plano" mostra a divisão antes do cadastro
    @GetMapping("/{slug}/materias")
    public ResponseEntity<List<MateriaDTO>> materias(@PathVariable String slug) {
        return ResponseEntity.ok(trilhaService.materias(slug));
    }

    @PostMapping("/{slug}/previa-do-plano")
    public ResponseEntity<PreviaPlanoDTO> previaDoPlano(@PathVariable String slug, @RequestBody PlanoTrilhaDTO dto) {
        return ResponseEntity.ok(trilhaService.previaDoPlano(slug, dto));
    }

    @GetMapping("/{slug}/previa-do-plano")
    public ResponseEntity<PreviaPlanoDTO> previaDoPlano(
            @PathVariable String slug,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dataProva,
            @RequestParam(required = false) List<Integer> dias) {
        return ResponseEntity.ok(trilhaService.previaDoPlano(slug, new PlanoTrilhaDTO(dataProva, dias, null, null)));
    }

    @GetMapping("/{slug}")
    public ResponseEntity<TrilhaDTO> resumo(@PathVariable String slug) {
        return ResponseEntity.ok(trilhaService.resumo(slug, usuarioService.verificarAutenticacao()));
    }

    @GetMapping("/{slug}/disciplinas/{disciplina}")
    public ResponseEntity<DisciplinaTrilhaDTO> detalharDisciplina(@PathVariable String slug,
                                                                  @PathVariable String disciplina) {
        return ResponseEntity.ok(
                trilhaService.detalharDisciplina(slug, disciplina, usuarioService.verificarAutenticacao()));
    }

    @GetMapping("/{slug}/disciplinas/{disciplina}/temas/{tema}")
    public ResponseEntity<TemaDetalheDTO> detalharTema(@PathVariable String slug, @PathVariable String disciplina,
                                                       @PathVariable String tema) {
        return ResponseEntity.ok(
                trilhaService.detalharTema(slug, disciplina, tema, usuarioService.verificarAutenticacao()));
    }

    // Recurso Premium, como o filtro "Meus Erros"
    @GetMapping("/{slug}/revisao")
    public ResponseEntity<List<Questao>> revisao(@PathVariable String slug) {
        return ResponseEntity.ok(trilhaService.questoesParaRevisar(slug, usuarioService.verificarAcessoPremium()));
    }

    @PostMapping("/{slug}/simulado")
    public ResponseEntity<Map<String, String>> gerarProva(@PathVariable String slug,
                                                          @RequestParam(required = false) String prova) {
        Simulado simulado = simuladoService.gerarProva(slug, prova, usuarioService.verificarAutenticacao());
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of("id", simulado.getId()));
    }

    @PostMapping("/{slug}/simulado-do-curso")
    public ResponseEntity<Map<String, String>> gerarDoCurso(@PathVariable String slug,
                                                            @RequestParam List<String> materias,
                                                            @RequestParam int questoes) {
        Simulado simulado = simuladoService.gerarDoCurso(
                slug, materias, questoes, usuarioService.verificarAutenticacao());
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of("id", simulado.getId()));
    }

    /** Prova real, como a amarela do 1º dia do ENEM 2026. Na OAB, "ano" é o número do exame. */
    @PostMapping("/{slug}/prova-real")
    public ResponseEntity<Map<String, String>> gerarProvaReal(@PathVariable String slug,
                                                              @RequestParam int ano,
                                                              @RequestParam String cor,
                                                              @RequestParam int dia,
                                                              @RequestParam(required = false) String idioma) {
        Simulado simulado = simuladoService.gerarProvaReal(
                slug, ano, cor, dia, idioma, usuarioService.verificarAutenticacao());
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of("id", simulado.getId()));
    }

    @GetMapping("/{slug}/simulado/{id}")
    public ResponseEntity<ProvaDTO> buscarProva(@PathVariable String slug, @PathVariable String id) {
        Usuario usuario = usuarioService.verificarAutenticacao();
        Simulado simulado = simuladoService.buscarPorIdEUsuario(id, usuario.getId())
                .filter(s -> slug.equals(s.getTrilha()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Simulado não encontrado."));
        return ResponseEntity.ok(trilhaService.montarProva(slug, simulado, usuario));
    }

    @PutMapping("/{slug}/plano")
    public ResponseEntity<Void> salvarPlano(@PathVariable String slug, @RequestBody PlanoTrilhaDTO dto) {
        trilhaService.salvarPlano(slug, usuarioService.verificarAutenticacao(), dto);
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/{slug}/semestre")
    public ResponseEntity<Void> salvarSemestre(@PathVariable String slug, @RequestBody SemestreDTO dto) {
        trilhaService.salvarSemestre(slug, usuarioService.verificarAutenticacao(), dto);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{slug}/agenda")
    public ResponseEntity<AgendaDTO> agenda(@PathVariable String slug) {
        return ResponseEntity.ok(trilhaService.agenda(slug, usuarioService.verificarAutenticacao()));
    }

    @PutMapping("/{slug}/agenda/folgas")
    public ResponseEntity<Void> marcarFolga(@PathVariable String slug, @RequestBody FolgaDTO dto) {
        trilhaService.marcarFolga(slug, usuarioService.verificarAutenticacao(), dto);
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/{slug}/agenda/simulados/{alvo}/dia")
    public ResponseEntity<Void> moverSimulado(@PathVariable String slug,
                                              @PathVariable @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate alvo,
                                              @RequestBody MoverTemaDTO dto) {
        trilhaService.moverSimulado(slug, alvo, usuarioService.verificarAutenticacao(), dto.data());
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/{slug}/disciplinas/{disciplina}/temas/{tema}/dia")
    public ResponseEntity<Void> moverTema(@PathVariable String slug, @PathVariable String disciplina,
                                          @PathVariable String tema, @RequestBody MoverTemaDTO dto) {
        trilhaService.moverTema(slug, disciplina, tema, usuarioService.verificarAutenticacao(), dto.data());
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/{slug}/disciplinas/{disciplina}/temas/{tema}/pulado")
    public ResponseEntity<Void> pularTema(@PathVariable String slug, @PathVariable String disciplina,
                                          @PathVariable String tema, @RequestBody TemaPuladoDTO dto) {
        trilhaService.pularTema(slug, disciplina, tema, usuarioService.verificarAutenticacao(), dto.pulado());
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/{slug}/disciplinas/{disciplina}/temas/{tema}/aula")
    public ResponseEntity<AulaTrilha> salvarAula(@PathVariable String slug, @PathVariable String disciplina,
                                                 @PathVariable String tema, @Valid @RequestBody AulaTrilhaDTO dto) {
        usuarioService.verificarPermissaoAdmin();
        return ResponseEntity.ok(trilhaService.salvarAula(slug, disciplina, tema, dto));
    }
}
