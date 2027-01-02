package com.example.studyhub.controller;

import com.example.studyhub.dto.CalcularTriDTO;
import com.example.studyhub.dto.EstimarTriDTO;
import com.example.studyhub.dto.EstimativaTriDTO;
import com.example.studyhub.dto.HistoricoTriDTO;
import com.example.studyhub.dto.NotaTriDTO;
import com.example.studyhub.dto.ProvaTriDTO;
import com.example.studyhub.service.TriService;
import com.example.studyhub.service.UsuarioService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/tri")
public class TriController {

    @Autowired
    private TriService triService;

    @Autowired
    private UsuarioService usuarioService;

    // Pública: quem ainda não tem conta escolhe a prova e marca as respostas antes do cadastro
    @GetMapping("/provas")
    public ResponseEntity<List<ProvaTriDTO>> provas() {
        return ResponseEntity.ok(triService.provas());
    }

    @PostMapping
    public ResponseEntity<NotaTriDTO> calcular(@RequestBody CalcularTriDTO dto) {
        return ResponseEntity.ok(triService.calcular(dto, usuarioService.verificarAutenticacao()));
    }

    @PostMapping("/estimativa")
    public ResponseEntity<EstimativaTriDTO> estimar(@RequestBody EstimarTriDTO dto) {
        usuarioService.verificarAcessoPremium();
        return ResponseEntity.ok(triService.estimar(dto));
    }

    @GetMapping("/historico")
    public ResponseEntity<List<HistoricoTriDTO>> historico() {
        return ResponseEntity.ok(triService.historico(usuarioService.verificarAutenticacao()));
    }
}
