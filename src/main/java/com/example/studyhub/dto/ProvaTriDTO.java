package com.example.studyhub.dto;

import java.util.List;

/** Uma edição do ENEM com nota TRI. "cores" tem as do 1º dia e depois as do 2º. */
public record ProvaTriDTO(int ano, List<List<String>> cores) {}
