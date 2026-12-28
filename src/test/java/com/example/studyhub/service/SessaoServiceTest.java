package com.example.studyhub.service;

import com.example.studyhub.model.Sessao;
import com.example.studyhub.repository.SessaoRepository;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SessaoServiceTest {

    private final Map<String, Sessao> banco = new HashMap<>();
    private Instant agora = Instant.parse("2027-01-10T13:00:00Z");

    @Test
    void oPrazoRecomecaACadaUso() {
        String codigo = service().abrir("u", false, "Chrome").codigo();
        for (int i = 0; i < 3; i++) {
            passar(Duration.ofHours(4));
            assertTrue(service().renovar(codigo).isPresent());
        }
        passar(Duration.ofHours(5).plusSeconds(1));
        assertFalse(service().renovar(codigo).isPresent());
    }

    @Test
    void manterConectadoDuraSeteDias() {
        String codigo = service().abrir("u", true, null).codigo();
        passar(Duration.ofDays(7).minusSeconds(1));
        assertTrue(service().renovar(codigo).isPresent());
        passar(Duration.ofDays(7).plusSeconds(1));
        assertFalse(service().renovar(codigo).isPresent());
    }

    @Test
    void oCodigoNaoFicaNoBanco() {
        String codigo = service().abrir("u", false, null).codigo();
        assertFalse(banco.containsKey(codigo));
        assertTrue(banco.containsKey(SessaoService.hash(codigo)));
    }

    private void passar(Duration tempo) {
        agora = agora.plus(tempo);
    }

    private SessaoService service() {
        SessaoRepository repositorio = (SessaoRepository) Proxy.newProxyInstance(getClass().getClassLoader(),
                new Class<?>[]{SessaoRepository.class}, (proxy, metodo, args) -> switch (metodo.getName()) {
                    case "save" -> { Sessao s = (Sessao) args[0]; banco.put(s.getId(), s); yield s; }
                    case "findById" -> Optional.ofNullable(banco.get(args[0]));
                    case "findByUsuarioIdOrderByUltimoUsoAsc" -> List.copyOf(banco.values());
                    case "deleteByExpiraEmBefore" -> null;
                    default -> throw new UnsupportedOperationException(metodo.getName());
                });
        return new SessaoService(repositorio, Clock.fixed(agora, ZoneOffset.UTC));
    }
}
