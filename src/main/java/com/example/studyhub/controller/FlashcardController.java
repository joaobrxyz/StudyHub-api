package com.example.studyhub.controller;

import com.example.studyhub.dto.EstudoFlashcardsDTO;
import com.example.studyhub.dto.RespostaFlashcardDTO;
import com.example.studyhub.dto.ResumoFlashcardsDTO;
import com.example.studyhub.service.FlashcardService;
import com.example.studyhub.service.UsuarioService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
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
}
