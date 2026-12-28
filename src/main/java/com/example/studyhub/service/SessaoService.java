package com.example.studyhub.service;

import com.example.studyhub.model.Sessao;
import com.example.studyhub.repository.SessaoRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;
import java.util.Optional;

/**
 * Aparelhos conectados. O token de acesso dura poucos minutos; a sessão é o que permite pedir outro.
 * O prazo recomeça a cada uso, para ninguém cair no meio de uma prova.
 */
@Service
public class SessaoService {

    static final int MAXIMO_DE_APARELHOS = 3;
    static final Duration PRAZO_NORMAL = Duration.ofHours(5);
    static final Duration PRAZO_MANTER = Duration.ofDays(7);

    /** O código só existe aqui e no cookie; o banco guarda o hash. */
    public record Aberta(String codigo, Duration prazo) {}

    public record Renovada(String usuarioId, Duration prazo) {}

    private final SessaoRepository sessoes;
    private final Clock relogio;
    private final SecureRandom sorteio = new SecureRandom();

    @Autowired
    public SessaoService(SessaoRepository sessoes) {
        this(sessoes, Clock.systemUTC());
    }

    SessaoService(SessaoRepository sessoes, Clock relogio) {
        this.sessoes = sessoes;
        this.relogio = relogio;
    }

    /** Conecta um aparelho. Se já houver três, sai o que está há mais tempo sem uso. */
    public Aberta abrir(String usuarioId, boolean manterConectado, String aparelho) {
        Instant agora = relogio.instant();
        sessoes.deleteByExpiraEmBefore(agora);

        List<Sessao> abertas = sessoes.findByUsuarioIdOrderByUltimoUsoAsc(usuarioId);
        int sobrando = abertas.size() - (MAXIMO_DE_APARELHOS - 1);
        for (int i = 0; i < sobrando; i++) sessoes.deleteById(abertas.get(i).getId());

        byte[] bytes = new byte[32];
        sorteio.nextBytes(bytes);
        String codigo = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        Sessao sessao = new Sessao(hash(codigo), usuarioId, manterConectado, encurtar(aparelho));
        usar(sessao, agora);
        return new Aberta(codigo, prazo(sessao));
    }

    /** Vazio se a sessão acabou, foi encerrada ou nunca existiu. */
    public Optional<Renovada> renovar(String codigo) {
        if (codigo == null || codigo.isBlank()) return Optional.empty();
        Instant agora = relogio.instant();
        return sessoes.findById(hash(codigo))
                .filter(s -> s.getExpiraEm().isAfter(agora))
                .map(s -> {
                    usar(s, agora);
                    return new Renovada(s.getUsuarioId(), prazo(s));
                });
    }

    public void encerrar(String codigo) {
        if (codigo != null && !codigo.isBlank()) sessoes.deleteById(hash(codigo));
    }

    public void encerrarTodas(String usuarioId) {
        sessoes.deleteByUsuarioId(usuarioId);
    }

    private void usar(Sessao sessao, Instant agora) {
        sessao.setUltimoUso(agora);
        sessao.setExpiraEm(agora.plus(prazo(sessao)));
        sessoes.save(sessao);
    }

    private static Duration prazo(Sessao sessao) {
        return sessao.isManterConectado() ? PRAZO_MANTER : PRAZO_NORMAL;
    }

    private static String encurtar(String aparelho) {
        return aparelho != null && aparelho.length() > 200 ? aparelho.substring(0, 200) : aparelho;
    }

    static String hash(String codigo) {
        try {
            byte[] resumo = MessageDigest.getInstance("SHA-256").digest(codigo.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(resumo);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
