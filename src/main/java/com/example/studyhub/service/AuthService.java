package com.example.studyhub.service;

import com.example.studyhub.dto.LoginGoogleDTO;
import com.example.studyhub.model.Usuario;
import com.example.studyhub.repository.UsuarioRepository;
import com.example.studyhub.service.GoogleService.ContaGoogle;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

@Service
public class AuthService {
    @Autowired
    private UsuarioRepository repository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private EmailService emailService;

    @Autowired
    private SessaoService sessaoService;

    @Autowired
    private GoogleService googleService;

    // Lógica para autenticar o usuário
    public Optional<Usuario> autenticar(String email, String senha) {

        // 1. Busca o usuário pelo email
        Optional<Usuario> usuarioOptional = repository.findByEmail(email);

        if (usuarioOptional.isPresent()) {
            Usuario usuario = usuarioOptional.get();

            // 2. Compara a senha informada (texto puro) com o hash (do banco)
            if (senhaConfere(senha, usuario)) return usuarioOptional;
        }

        // Usuário não encontrado ou senha incorreta
        return Optional.empty();
    }

    // Quem só entra com o Google não tem senha
    private boolean senhaConfere(String senha, Usuario usuario) {
        return senha != null && usuario.getSenha() != null && passwordEncoder.matches(senha, usuario.getSenha());
    }

    public record EntradaGoogle(Usuario usuario, boolean contaNova) {}

    /** Entra com o Google, criando a conta se o e-mail for novo. */
    public EntradaGoogle entrarComGoogle(LoginGoogleDTO dto) {
        ContaGoogle google = googleService.conferir(dto.credencial());
        Optional<Usuario> ligado = repository.findByGoogleId(google.id());
        if (ligado.isPresent()) return new EntradaGoogle(ligado.get(), false);

        Usuario usuario = repository.findFirstByEmailIgnoreCase(google.email())
                .orElseGet(() -> new Usuario(google.nome(), google.email(), null));
        // O cadastro com senha não confirma o e-mail, então a conta pode ter sido criada por outra pessoa.
        // Só liga ao Google com a senha dela; ou apaga a senha e desconecta todos os aparelhos.
        if (usuario.getSenha() != null && !senhaConfere(dto.senha(), usuario)) {
            if (dto.apagarSenha()) {
                usuario.setSenha(null);
                sessaoService.encerrarTodas(usuario.getId());
            } else if (dto.senha() != null) {
                throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Senha incorreta.");
            } else {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Já existe uma conta com este e-mail e uma senha.");
            }
        }
        boolean contaNova = usuario.getId() == null;
        usuario.setGoogleId(google.id());
        return new EntradaGoogle(repository.save(usuario), contaNova);
    }


    public Usuario criar(Usuario dados) {
        boolean emailEmUso = repository.findByEmail(dados.getEmail()).isPresent();
        if (emailEmUso) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Este e-mail já está em uso.");
        }
        // Copia só os campos do cadastro: id, premium e role não podem vir da requisição
        Usuario usuario = new Usuario(dados.getNome(), dados.getEmail(), passwordEncoder.encode(dados.getSenha()));
        usuario.setCurso(dados.getCurso());
        return repository.save(usuario);
    }

    public Usuario buscarPorId(String id) {
        return repository.findById(id).orElse(null);
    }

    // --- Lógica para Solicitar a Recuperação (Gera Token e Envia Email) ---
    public void createPasswordResetToken(String email) {

        Optional<Usuario> usuarioOptional = repository.findByEmail(email);

        if (usuarioOptional.isEmpty()) {
            return;
        }

        Usuario usuario = usuarioOptional.get();

        // Pedidos seguidos não mandam outro e-mail: o limite diário de envios é um só para o site
        LocalDateTime prazoAtual = usuario.getTokenExpiryDate();
        if (prazoAtual != null && prazoAtual.isAfter(LocalDateTime.now().plusMinutes(58))) return;

        // Gera Token e Define Expiração (60 minutos)
        String token = UUID.randomUUID().toString();
        LocalDateTime expiryDate = LocalDateTime.now().plusMinutes(60);

        // Salva no MongoDB
        usuario.setResetToken(token);
        usuario.setTokenExpiryDate(expiryDate);
        repository.save(usuario);

        emailService.sendPasswordResetEmail(usuario.getEmail(), token);
    }

    // --- Lógica para Redefinir a Senha (Valida Token e Atualiza Senha) ---
    public boolean resetPassword(String token, String newPassword) {

        Optional<Usuario> usuarioOptional = repository.findByResetToken(token);

        // 1. Validação do Token e Expiração
        if (usuarioOptional.isEmpty()) {
            return false; // Token não encontrado
        }

        Usuario usuario = usuarioOptional.get();

        if (usuario.getTokenExpiryDate() != null && usuario.getTokenExpiryDate().isBefore(LocalDateTime.now())) {
            // Token expirado
            usuario.setResetToken(null);
            usuario.setTokenExpiryDate(null);
            repository.save(usuario);
            return false;
        }

        // 2. Hash da nova senha e atualização
        String encodedPassword = passwordEncoder.encode(newPassword);
        usuario.setSenha(encodedPassword); // Usa setSenha()

        // 3. Invalida o token
        usuario.setResetToken(null);
        usuario.setTokenExpiryDate(null);
        repository.save(usuario); // Atualiza o documento no MongoDB
        sessaoService.encerrarTodas(usuario.getId()); // Quem estava com a senha antiga sai

        return true;
    }
}
