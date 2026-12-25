package com.example.studyhub.controller;

import com.example.studyhub.dto.EstudoFlashcardsDTO;
import com.example.studyhub.dto.FlashcardDTO;
import com.example.studyhub.dto.RespostaFlashcardDTO;
import com.example.studyhub.dto.ResumoFlashcardsDTO;
import com.example.studyhub.dto.SalvarFlashcardDTO;
import com.example.studyhub.service.FlashcardService;
import com.example.studyhub.service.UsuarioService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/flashcards")
public class FlashcardController {

    @Autowired
    private FlashcardService flashcardService;

    @Autowired
    private UsuarioService usuarioService;

    @GetMapping("/resumo")
    public ResponseEntity<ResumoFlashcardsDTO> resumo() {
        return ResponseEntity.ok(flashcardService.resumo(usuarioService.verificarAutenticacao()));
    }

    @GetMapping("/estudo")
    public ResponseEntity<EstudoFlashcardsDTO> estudar(@RequestParam(required = false) String trilha,
                                                       @RequestParam(required = false) String disciplina,
                                                       @RequestParam(required = false) String tema) {
        return ResponseEntity.ok(
                flashcardService.estudar(trilha, disciplina, tema, usuarioService.verificarAutenticacao()));
    }

    @PostMapping("/{id}/resposta")
    public ResponseEntity<Map<String, LocalDate>> responder(@PathVariable String id,
                                                            @RequestBody RespostaFlashcardDTO dto) {
        LocalDate proxima = flashcardService.responder(id, dto.avaliacao(), usuarioService.verificarAutenticacao());
        return ResponseEntity.ok(Map.of("proximaRevisao", proxima));
    }

    @GetMapping("/meus")
    public ResponseEntity<List<FlashcardDTO>> listarProprios() {
        return ResponseEntity.ok(flashcardService.listarProprios(usuarioService.verificarAutenticacao()));
    }

    @PostMapping
    public ResponseEntity<FlashcardDTO> criar(@RequestBody SalvarFlashcardDTO dto) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(flashcardService.criar(dto, usuarioService.verificarAutenticacao()));
    }

    // Cada um edita os próprios cartões; o administrador, também os prontos
    @PutMapping("/{id}")
    public ResponseEntity<FlashcardDTO> editar(@PathVariable String id, @RequestBody SalvarFlashcardDTO dto) {
        return ResponseEntity.ok(flashcardService.editar(id, dto, usuarioService.verificarAutenticacao()));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> excluir(@PathVariable String id) {
        flashcardService.excluir(id, usuarioService.verificarAutenticacao());
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/pendentes")
    public ResponseEntity<List<FlashcardDTO>> listarNaoPublicados() {
        return ResponseEntity.ok(flashcardService.listarNaoPublicados(usuarioService.verificarPermissaoAdmin()));
    }

    @PostMapping("/lote")
    public ResponseEntity<Map<String, Integer>> importar(@RequestBody List<SalvarFlashcardDTO> dtos) {
        usuarioService.verificarPermissaoAdmin();
        return ResponseEntity.ok(Map.of("importados", flashcardService.importar(dtos)));
    }

    @PostMapping("/publicar")
    public ResponseEntity<Void> publicar(@RequestBody List<String> ids) {
        usuarioService.verificarPermissaoAdmin();
        flashcardService.publicar(ids);
        return ResponseEntity.noContent().build();
    }
}
