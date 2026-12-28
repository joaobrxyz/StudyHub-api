package com.example.studyhub.service;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.Test;

import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EmailServiceTest {

    @Test
    void mandaOLinkEUmaRecusaNaoQuebraOPedido() throws Exception {
        AtomicReference<String> corpo = new AtomicReference<>();
        AtomicReference<String> chave = new AtomicReference<>();
        int[] status = {200};
        HttpServer servidor = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        servidor.createContext("/emails", troca -> {
            corpo.set(new String(troca.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            chave.set(troca.getRequestHeaders().getFirst("Authorization"));
            troca.sendResponseHeaders(status[0], -1);
            troca.close();
        });
        servidor.start();
        try {
            EmailService service = new EmailService("chave-de-teste",
                    "http://127.0.0.1:" + servidor.getAddress().getPort(), "StudyHub <contato@studyhub.com.br>");
            service.sendPasswordResetEmail("ana@teste.com", "abc-123");
            assertEquals("Bearer chave-de-teste", chave.get());
            assertTrue(corpo.get().contains("ana@teste.com"));
            assertTrue(corpo.get().contains("reset-password?token=abc-123"));

            status[0] = 422;
            assertDoesNotThrow(() -> service.sendPasswordResetEmail("ana@teste.com", "abc-123"));
        } finally {
            servidor.stop(0);
        }
    }
}
