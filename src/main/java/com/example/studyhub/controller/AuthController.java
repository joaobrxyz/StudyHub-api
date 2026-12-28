package com.example.studyhub.controller;

import com.example.studyhub.dto.EmailRequest;
import com.example.studyhub.dto.LoginDTO;
import com.example.studyhub.dto.LoginGoogleDTO;
import com.example.studyhub.dto.ResetPasswordRequest;
import com.example.studyhub.dto.TokenResponseDTO;
import com.example.studyhub.repository.UsuarioRepository;
import com.example.studyhub.service.AuthService;
import com.example.studyhub.service.JwtService;
import com.example.studyhub.service.SessaoService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.studyhub.model.Usuario;

import java.time.Duration;
import java.util.Collections;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/auth")
public class AuthController {
    private static final String COOKIE = "studyhub_sessao";

    @Autowired
    private AuthService service;

    @Autowired
    private SessaoService sessaoService;

    @Autowired
    private UsuarioRepository usuarios;

    @Autowired
    private JwtService jwtService;

    @Value("${app.cookie.secure:true}")
    private boolean cookieSeguro;

    @PostMapping("/signin")
    public ResponseEntity<?> login(@RequestBody LoginDTO dto, @RequestHeader(value = "User-Agent", required = false) String aparelho) {
        Optional<Usuario> encontrado = service.autenticar(dto.email(), dto.senha());
        if (encontrado.isEmpty()) {
            Map<String, String> erro = Collections.singletonMap("error", "E-mail ou senha incorretos.");
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(erro);
        }

        Usuario usuario = encontrado.get();
        // O administrador usa a API pelo Postman, que não renova o acesso sozinho
        if (dto.manterConectado() == null && "ADMIN".equalsIgnoreCase(usuario.getRole())) {
            return ResponseEntity.ok(new TokenResponseDTO(jwtService.generateToken(usuario.getEmail()), "Bearer"));
        }
        return conectar(usuario, Boolean.TRUE.equals(dto.manterConectado()), aparelho, false);
    }

    @PostMapping("/google")
    public ResponseEntity<TokenResponseDTO> google(@RequestBody LoginGoogleDTO dto,
                                                   @RequestHeader(value = "User-Agent", required = false) String aparelho) {
        AuthService.EntradaGoogle entrada = service.entrarComGoogle(dto);
        return conectar(entrada.usuario(), dto.manterConectado(), aparelho, entrada.contaNova());
    }

    /** Troca o cookie da sessão por um novo token de acesso. */
    @PostMapping("/refresh")
    public ResponseEntity<TokenResponseDTO> renovar(@CookieValue(value = COOKIE, required = false) String codigo) {
        return sessaoService.renovar(codigo)
                .flatMap(sessao -> usuarios.findById(sessao.usuarioId())
                        .map(usuario -> comCookie(usuario, codigo, sessao.prazo(), false)))
                .orElseGet(() -> ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .header(HttpHeaders.SET_COOKIE, cookie("", Duration.ZERO)).build());
    }

    @PostMapping("/signout")
    public ResponseEntity<Void> sair(@CookieValue(value = COOKIE, required = false) String codigo) {
        sessaoService.encerrar(codigo);
        return ResponseEntity.noContent().header(HttpHeaders.SET_COOKIE, cookie("", Duration.ZERO)).build();
    }

    private ResponseEntity<TokenResponseDTO> conectar(Usuario usuario, boolean manterConectado, String aparelho, boolean contaNova) {
        SessaoService.Aberta sessao = sessaoService.abrir(usuario.getId(), manterConectado, aparelho);
        return comCookie(usuario, sessao.codigo(), sessao.prazo(), contaNova);
    }

    private ResponseEntity<TokenResponseDTO> comCookie(Usuario usuario, String codigo, Duration prazo, boolean contaNova) {
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, cookie(codigo, prazo))
                .body(new TokenResponseDTO(jwtService.gerarAcesso(usuario.getEmail()), "Bearer", contaNova));
    }

    // HttpOnly: nenhum script da página lê o código. Só vai para /auth, e só a partir do próprio site
    private String cookie(String codigo, Duration prazo) {
        return ResponseCookie.from(COOKIE, codigo).httpOnly(true).secure(cookieSeguro).sameSite("Strict")
                .path("/auth").maxAge(prazo).build().toString();
    }

    // Criar um novo usuário
    @PostMapping("/signup")
    public ResponseEntity<Map<String, String>> criar(@RequestBody Usuario usuario) {
        // 1. Chama o serviço para salvar o usuário (com criptografia)
        service.criar(usuario);

        // 2. Cria o JSON de resposta
        Map<String, String> response = Collections.singletonMap("message", "Cadastro realizado com sucesso.");

        // 3. Retorna a resposta com o status HTTP 201 Created
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PostMapping("/forgot-password")
    public ResponseEntity<String> requestPasswordReset(@RequestBody EmailRequest emailRequest) {
        service.createPasswordResetToken(emailRequest.email());
        return ResponseEntity.ok("Se o e-mail estiver cadastrado, você receberá um link de redefinição.");
    }

    @PostMapping("/reset-password")
    public ResponseEntity<String> resetPassword(@RequestBody ResetPasswordRequest request) {

        if (request.newPassword() == null || request.newPassword().length() < 8) {
            return ResponseEntity.badRequest().body("A nova senha deve ter pelo menos 8 caracteres.");
        }
        boolean success = service.resetPassword(request.token(), request.newPassword());

        if (success) {
            return ResponseEntity.ok("Senha redefinida com sucesso! Você já pode fazer login.");
        } else {
            return ResponseEntity.badRequest().body("Link de redefinição inválido ou expirado. Por favor, solicite um novo.");
        }
    }

}
