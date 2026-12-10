package br.com.techstore.techstore.service;

import br.com.techstore.techstore.dto.AuthResponse;
import br.com.techstore.techstore.dto.LoginRequest;
import br.com.techstore.techstore.dto.RegisterRequest;
import br.com.techstore.techstore.dto.UsuarioResponse;
import br.com.techstore.techstore.exception.ConflictException;
import br.com.techstore.techstore.exception.UnauthorizedException;
import br.com.techstore.techstore.model.PerfilUsuario;
import br.com.techstore.techstore.model.Usuario;
import br.com.techstore.techstore.repository.UsuarioRepository;
import br.com.techstore.techstore.security.JwtService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtService jwtService;

    @InjectMocks
    private AuthService authService;

    @Test
    @DisplayName("Unitário - Deve cadastrar cliente com senha criptografada em BCrypt")
    void deveCadastrarClienteComSenhaCriptografada() {
        RegisterRequest req = new RegisterRequest("João Silva", "joao@email.com", "12345678901", "Senha@123");
        when(usuarioRepository.existsByEmail("joao@email.com")).thenReturn(false);
        when(usuarioRepository.existsByCpf("12345678901")).thenReturn(false);
        when(passwordEncoder.encode("Senha@123")).thenReturn("$2a$10$hashSimulado");
        when(usuarioRepository.save(any(Usuario.class))).thenAnswer(inv -> {
            Usuario u = inv.getArgument(0);
            u.setId(1L);
            return u;
        });

        UsuarioResponse resp = authService.cadastrarCliente(req);

        assertEquals("João Silva", resp.nome());
        assertEquals(PerfilUsuario.CLIENTE, resp.perfil());
        assertEquals("Cliente cadastrado com sucesso!", resp.mensagem());
        verify(passwordEncoder).encode("Senha@123");
    }

    @Test
    @DisplayName("Unitário - Deve impedir cadastro com e-mail ou CPF já existente")
    void deveImpedirCadastroDuplicado() {
        RegisterRequest req = new RegisterRequest("João", "cliente1@techstore.com", "11122233344", "Senha@123");
        when(usuarioRepository.existsByEmail("cliente1@techstore.com")).thenReturn(true);

        ConflictException ex = assertThrows(ConflictException.class, () -> authService.cadastrarCliente(req));
        assertEquals("E-mail ou CPF já cadastrado no sistema.", ex.getMessage());
        verify(usuarioRepository, never()).save(any());
    }

    @Test
    @DisplayName("Unitário - Deve autenticar usuário válido e gerar token JWT")
    void deveAutenticarUsuarioValido() {
        Usuario cliente = new Usuario("Cliente 1", "cliente1@techstore.com", "11122233344", "$2a$10$hash", PerfilUsuario.CLIENTE);
        cliente.setId(2L);

        when(usuarioRepository.findByEmail("cliente1@techstore.com")).thenReturn(Optional.of(cliente));
        when(passwordEncoder.matches("Cliente@123", "$2a$10$hash")).thenReturn(true);
        when(jwtService.gerarToken(cliente)).thenReturn("jwt-token-valido");

        AuthResponse resp = authService.login(new LoginRequest("cliente1@techstore.com", "Cliente@123"));

        assertEquals("jwt-token-valido", resp.token());
        assertEquals(PerfilUsuario.CLIENTE, resp.perfil());
    }

    @Test
    @DisplayName("Unitário - Deve rejeitar login quando a senha estiver incorreta")
    void deveRejeitarSenhaIncorreta() {
        Usuario cliente = new Usuario("Cliente 1", "cliente1@techstore.com", "11122233344", "$2a$10$hash", PerfilUsuario.CLIENTE);
        when(usuarioRepository.findByEmail("cliente1@techstore.com")).thenReturn(Optional.of(cliente));
        when(passwordEncoder.matches("Errada", "$2a$10$hash")).thenReturn(false);

        UnauthorizedException ex = assertThrows(UnauthorizedException.class,
                () -> authService.login(new LoginRequest("cliente1@techstore.com", "Errada")));
        assertEquals("E-mail ou senha inválidos.", ex.getMessage());
    }
}