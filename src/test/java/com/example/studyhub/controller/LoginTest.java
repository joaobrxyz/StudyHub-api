package com.example.studyhub.controller;

import com.example.studyhub.model.Usuario;
import com.example.studyhub.repository.SessaoRepository;
import com.example.studyhub.repository.UsuarioRepository;
import com.example.studyhub.service.GoogleService;
import com.example.studyhub.service.JwtService;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Date;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

/** Sobe a API inteira. Apaga o banco, então só roda no banco de teste do GitHub. */
@SpringBootTest
@AutoConfigureMockMvc
@EnabledIfEnvironmentVariable(named = "MONGODB_URI", matches = "mongodb://localhost:27017/studyhub-teste")
class LoginTest {

    private static final String SITE = "https://studyhub.com.br";
    private static final String COOKIE = "studyhub_sessao";

    @Autowired private MockMvc mvc;
    @Autowired private UsuarioRepository usuarios;
    @Autowired private SessaoRepository sessoes;
    @Autowired private PasswordEncoder senhas;
    @Autowired private JwtService jwt;
    @MockitoBean private GoogleService google;

    @BeforeEach
    void preparar() {
        usuarios.deleteAll();
        sessoes.deleteAll();
        usuarios.save(new Usuario("Ana", "ana@teste.com", senhas.encode("senha-da-ana")));
        when(google.conferir(any())).thenReturn(new GoogleService.ContaGoogle("g-1", "ana@teste.com", "Ana G"));
    }

    @Test
    void sessaoNormalESessaoLonga() throws Exception {
        MockHttpServletResponse normal = entrar(false);
        String cookie = normal.getHeader("Set-Cookie");
        assertTrue(cookie.contains("Max-Age=18000") && cookie.contains("HttpOnly") && cookie.contains("Secure")
                && cookie.contains("SameSite=Strict") && cookie.contains("Path=/auth"), cookie);
        assertTrue(entrar(true).getHeader("Set-Cookie").contains("Max-Age=604800"));

        assertEquals(200, pedirUsuario(token(normal)).getStatus());
        assertEquals("ana@teste.com", jwt.extractUsername(token(normal)));
    }

    @Test
    void renovaOAcessoEAoSairNaoRenovaMais() throws Exception {
        Cookie sessao = entrar(false).getCookie(COOKIE);
        MockHttpServletResponse renovado = enviar("/auth/refresh", "", sessao);
        assertEquals(200, renovado.getStatus());
        assertEquals(SITE, renovado.getHeader("Access-Control-Allow-Origin"));
        assertEquals("true", renovado.getHeader("Access-Control-Allow-Credentials"));
        assertEquals(200, pedirUsuario(token(renovado)).getStatus());

        assertEquals(204, enviar("/auth/signout", "", sessao).getStatus());
        assertEquals(401, enviar("/auth/refresh", "", sessao).getStatus());
        assertEquals(401, enviar("/auth/refresh", "").getStatus());
    }

    @Test
    void oQuartoAparelhoDesconectaOMaisAntigo() throws Exception {
        Cookie primeiro = entrar(true).getCookie(COOKIE);
        Cookie segundo = entrar(true).getCookie(COOKIE);
        entrar(true);
        entrar(true);
        assertEquals(3, sessoes.count());
        assertEquals(401, enviar("/auth/refresh", "", primeiro).getStatus());
        assertEquals(200, enviar("/auth/refresh", "", segundo).getStatus());
    }

    @Test
    void tokenInvalidoDa401ComCors() throws Exception {
        assertEquals(401, pedirUsuario("abc.def.ghi").getStatus());
        MockHttpServletResponse simulados = mvc.perform(get("/simulados").header("Origin", SITE)
                .header("Authorization", "Bearer vencido")).andReturn().getResponse();
        assertEquals(401, simulados.getStatus());
        assertEquals(SITE, simulados.getHeader("Access-Control-Allow-Origin"));
        // A rota pública continua aberta para quem chega com token vencido
        assertEquals(200, mvc.perform(get("/questoes").header("Authorization", "Bearer vencido")).andReturn().getResponse().getStatus());
        assertEquals(200, mvc.perform(options("/simulados").header("Origin", SITE)
                .header("Access-Control-Request-Method", "GET")
                .header("Access-Control-Request-Headers", "authorization")).andReturn().getResponse().getStatus());
    }

    @Test
    void soOAdministradorRecebeOTokenLongoForaDoSite() throws Exception {
        MockHttpServletResponse comum = enviar("/auth/signin", "{\"email\":\"ana@teste.com\",\"senha\":\"senha-da-ana\"}");
        assertNotNull(comum.getCookie(COOKIE));

        Usuario ana = usuarios.findByEmail("ana@teste.com").orElseThrow();
        ana.setRole("ADMIN");
        usuarios.save(ana);
        MockHttpServletResponse admin = enviar("/auth/signin", "{\"email\":\"ana@teste.com\",\"senha\":\"senha-da-ana\"}");
        assertNull(admin.getCookie(COOKIE));
        assertTrue(validade(token(admin)) > 7 * 60 && validade(token(comum)) <= 15);

        assertEquals(401, enviar("/auth/signin", "{\"email\":\"ana@teste.com\",\"senha\":\"errada\"}").getStatus());
        assertEquals(401, enviar("/auth/signin", "{\"email\":\"ana@teste.com\"}").getStatus());
    }

    @Test
    void googleCriaAContaEEntraDeNovoNaMesma() throws Exception {
        usuarios.deleteAll();
        MockHttpServletResponse novo = enviar("/auth/google", "{\"credencial\":\"c\",\"manterConectado\":true}");
        assertEquals(200, novo.getStatus());
        assertEquals(200, pedirUsuario(token(novo)).getStatus()); // Conta sem senha também passa pelo filtro
        assertTrue(novo.getContentAsString().contains("\"contaNova\":true"));
        MockHttpServletResponse deNovo = enviar("/auth/google", "{\"credencial\":\"c\"}");
        assertTrue(deNovo.getContentAsString().contains("\"contaNova\":false"));
        assertEquals(1, usuarios.count());
        assertEquals(401, enviar("/auth/signin", "{\"email\":\"ana@teste.com\",\"senha\":\"\"}").getStatus());
    }

    @Test
    void googleSoLigaAContaComSenhaDepoisDeConferir() throws Exception {
        Cookie outro = entrar(true).getCookie(COOKIE);
        assertEquals(409, enviar("/auth/google", "{\"credencial\":\"c\"}").getStatus());
        assertEquals(401, enviar("/auth/google", "{\"credencial\":\"c\",\"senha\":\"errada\"}").getStatus());
        assertNull(usuarios.findByEmail("ana@teste.com").orElseThrow().getGoogleId());

        assertEquals(200, enviar("/auth/google", "{\"credencial\":\"c\",\"senha\":\"senha-da-ana\"}").getStatus());
        assertEquals(200, entrar(false).getStatus()); // A senha continua valendo
        assertEquals(200, enviar("/auth/refresh", "", outro).getStatus());
    }

    @Test
    void googleSemASenhaApagaASenhaEDesconectaOsAparelhos() throws Exception {
        Cookie outro = entrar(true).getCookie(COOKIE);
        assertEquals(200, enviar("/auth/google", "{\"credencial\":\"c\",\"apagarSenha\":true}").getStatus());
        assertEquals(401, enviar("/auth/refresh", "", outro).getStatus());
        assertEquals(401, entrar(false).getStatus());
        assertFalse(usuarios.findByGoogleId("g-1").isEmpty());
    }

    private MockHttpServletResponse entrar(boolean manter) throws Exception {
        return enviar("/auth/signin", "{\"email\":\"ana@teste.com\",\"senha\":\"senha-da-ana\",\"manterConectado\":" + manter + "}");
    }

    private MockHttpServletResponse enviar(String rota, String corpo, Cookie... cookies) throws Exception {
        var pedido = post(rota).header("Origin", SITE).contentType(MediaType.APPLICATION_JSON).content(corpo);
        if (cookies.length > 0) pedido.cookie(cookies);
        return mvc.perform(pedido).andReturn().getResponse();
    }

    private MockHttpServletResponse pedirUsuario(String token) throws Exception {
        return mvc.perform(get("/user").header("Origin", SITE).header("Authorization", "Bearer " + token)).andReturn().getResponse();
    }

    private static String token(MockHttpServletResponse resposta) throws Exception {
        return resposta.getContentAsString().replaceAll(".*\"token\":\"([^\"]+)\".*", "$1");
    }

    /** Minutos até o token vencer. */
    private static long validade(String token) {
        String dados = new String(java.util.Base64.getUrlDecoder().decode(token.split("\\.")[1]));
        long exp = Long.parseLong(dados.replaceAll(".*\"exp\":(\\d+).*", "$1"));
        return (exp * 1000 - new Date().getTime()) / 60_000;
    }
}
