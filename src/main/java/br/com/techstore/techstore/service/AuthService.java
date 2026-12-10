package br.com.techstore.techstore.service;

import br.com.techstore.techstore.dto.AuthResponse;
import br.com.techstore.techstore.dto.LoginRequest;
import br.com.techstore.techstore.dto.RegisterRequest;
import br.com.techstore.techstore.dto.UsuarioResponse;
import br.com.techstore.techstore.exception.BusinessException;
import br.com.techstore.techstore.exception.ConflictException;
import br.com.techstore.techstore.exception.UnauthorizedException;
import br.com.techstore.techstore.model.PerfilUsuario;
import br.com.techstore.techstore.model.Usuario;
import br.com.techstore.techstore.repository.UsuarioRepository;
import br.com.techstore.techstore.security.JwtService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(UsuarioRepository usuarioRepository,
                       PasswordEncoder passwordEncoder,
                       JwtService jwtService) {
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    @Transactional
    public UsuarioResponse cadastrarCliente(RegisterRequest request) {
        String emailNormalizado = request.email().trim().toLowerCase();
        String cpfLimpo = request.cpf().trim();

        if (usuarioRepository.existsByEmail(emailNormalizado) || usuarioRepository.existsByCpf(cpfLimpo)) {
            throw new ConflictException("E-mail ou CPF já cadastrado no sistema.");
        }

        Usuario novoCliente = new Usuario(
                request.nome().trim(),
                emailNormalizado,
                cpfLimpo,
                passwordEncoder.encode(request.senha()),
                PerfilUsuario.CLIENTE
        );

        Usuario salvo = usuarioRepository.save(novoCliente);
        return UsuarioResponse.from(salvo, "Cliente cadastrado com sucesso!");
    }

    public AuthResponse login(LoginRequest request) {
        if (request == null || isVazio(request.email()) || isVazio(request.senha())) {
            throw new BusinessException("Informe e-mail e senha para entrar.");
        }

        String emailNormalizado = request.email().trim().toLowerCase();
        Usuario usuario = usuarioRepository.findByEmail(emailNormalizado)
                .orElseThrow(() -> new UnauthorizedException("E-mail ou senha inválidos."));

        if (!passwordEncoder.matches(request.senha(), usuario.getSenha())) {
            throw new UnauthorizedException("E-mail ou senha inválidos.");
        }

        String token = jwtService.gerarToken(usuario);
        return new AuthResponse(
                token,
                "Bearer",
                usuario.getId(),
                usuario.getNome(),
                usuario.getEmail(),
                usuario.getPerfil(),
                "Login realizado com sucesso!"
        );
    }

    private boolean isVazio(String valor) {
        return valor == null || valor.trim().isEmpty();
    }
}