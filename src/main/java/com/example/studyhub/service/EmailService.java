package com.example.studyhub.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.List;
import java.util.Map;

/** Envia e-mails pela API do Resend, porque o plano grátis do Render bloqueia as portas de SMTP. */
@Service
public class EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailService.class);

    private final String chave;
    private final String remetente;
    private final RestClient resend;

    public EmailService(@Value("${resend.api.key}") String chave, @Value("${resend.api.url}") String url,
                        @Value("${resend.remetente}") String remetente) {
        this.chave = chave;
        this.remetente = remetente;
        SimpleClientHttpRequestFactory conexao = new SimpleClientHttpRequestFactory();
        conexao.setConnectTimeout(10_000);
        conexao.setReadTimeout(20_000);
        this.resend = RestClient.builder().baseUrl(url).requestFactory(conexao).build();
    }

    /** Fora da requisição: esperar o envio mostraria, pela demora, quais e-mails têm conta. */
    @Async
    public void sendPasswordResetEmail(String to, String token) {
        String link = "https://studyhub.com.br/auth/reset-password?token=" + token;
        enviar(to, "Crie uma nova senha no StudyHub", """
                Olá,

                Você pediu para criar uma nova senha no StudyHub. Abra o link abaixo em até 60 minutos:

                %s

                Se não foi você, ignore este e-mail. Sua senha continua a mesma.

                StudyHub
                """.formatted(link), """
                <div style="font-family:Arial,sans-serif;font-size:16px;line-height:1.5;color:#0f172a;max-width:480px">
                <p>Olá,</p>
                <p>Você pediu para criar uma nova senha no StudyHub. O botão vale por 60 minutos.</p>
                <p><a href="%s" style="display:inline-block;background:#2563eb;color:#ffffff;font-weight:bold;\
                text-decoration:none;border-radius:24px;padding:12px 24px">Criar nova senha</a></p>
                <p style="color:#475569">Se não foi você, ignore este e-mail. Sua senha continua a mesma.</p>
                <p>StudyHub</p>
                </div>
                """.formatted(link));
    }

    private void enviar(String para, String assunto, String texto, String html) {
        if (chave.isBlank()) {
            log.error("E-mail não enviado: falta a variável RESEND_API_KEY.");
            return;
        }
        try {
            resend.post().uri("/emails").header("Authorization", "Bearer " + chave)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of("from", remetente, "to", List.of(para), "subject", assunto,
                            "text", texto, "html", html))
                    .retrieve().toBodilessEntity();
        } catch (RestClientException e) {
            // A resposta do Resend diz o motivo; ela não traz o link nem o token
            log.error("O Resend não enviou o e-mail: {}", e.getMessage());
        }
    }
}
