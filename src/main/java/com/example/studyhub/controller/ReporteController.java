package com.example.studyhub.controller;

import com.example.studyhub.dto.NovoReporteDTO;
import com.example.studyhub.model.Reporte;
import com.example.studyhub.service.ReporteService;
import com.example.studyhub.service.UsuarioService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Avisos de erro nas questões: qualquer pessoa envia, só o administrador lê e resolve. */
@RestController
@RequestMapping("/reportes")
public class ReporteController {

    private final ReporteService reporteService;
    private final UsuarioService usuarioService;

    public ReporteController(ReporteService reporteService, UsuarioService usuarioService) {
        this.reporteService = reporteService;
        this.usuarioService = usuarioService;
    }

    @PostMapping
    public ResponseEntity<Void> criar(@RequestBody NovoReporteDTO dto) {
        reporteService.criar(dto);
        return ResponseEntity.ok().build();
    }

    @GetMapping
    public ResponseEntity<List<Reporte>> abertos() {
        usuarioService.verificarPermissaoAdmin();
        return ResponseEntity.ok(reporteService.abertos());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> resolver(@PathVariable String id) {
        usuarioService.verificarPermissaoAdmin();
        reporteService.resolver(id);
        return ResponseEntity.ok().build();
    }
}
