package br.com.techstore.techstore.controller;

import br.com.techstore.techstore.dto.AuthResponse;
import br.com.techstore.techstore.dto.LoginRequest;
import br.com.techstore.techstore.dto.RegisterRequest;
import br.com.techstore.techstore.dto.UsuarioResponse;
import br.com.techstore.techstore.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register")
    public ResponseEntity<UsuarioResponse> cadastrar(@Valid @RequestBody RegisterRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(authService.cadastrarCliente(request));
    }

    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@RequestBody LoginRequest request) {
        return ResponseEntity.ok(authService.login(request));
    }
}