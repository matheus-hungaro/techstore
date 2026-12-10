package br.com.techstore.techstore.controller;

import br.com.techstore.techstore.dto.AdicionarItemCarrinhoRequest;
import br.com.techstore.techstore.dto.AtualizarItemCarrinhoRequest;
import br.com.techstore.techstore.dto.CarrinhoResponse;
import br.com.techstore.techstore.model.Usuario;
import br.com.techstore.techstore.service.CarrinhoService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/carrinho")
public class CarrinhoController {

    private final CarrinhoService carrinhoService;

    public CarrinhoController(CarrinhoService carrinhoService) {
        this.carrinhoService = carrinhoService;
    }

    @GetMapping
    public ResponseEntity<CarrinhoResponse> consultar(@AuthenticationPrincipal Usuario usuario) {
        return ResponseEntity.ok(carrinhoService.consultarCarrinho(usuario));
    }

    @PostMapping("/itens")
    public ResponseEntity<CarrinhoResponse> adicionarItem(
            @AuthenticationPrincipal Usuario usuario,
            @Valid @RequestBody AdicionarItemCarrinhoRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(carrinhoService.adicionarItem(usuario, request));
    }

    @PutMapping("/itens/{itemId}")
    public ResponseEntity<CarrinhoResponse> atualizarQuantidade(
            @AuthenticationPrincipal Usuario usuario,
            @PathVariable Long itemId,
            @Valid @RequestBody AtualizarItemCarrinhoRequest request) {
        return ResponseEntity.ok(carrinhoService.atualizarQuantidade(usuario, itemId, request));
    }

    @DeleteMapping("/itens/{itemId}")
    public ResponseEntity<CarrinhoResponse> removerItem(
            @AuthenticationPrincipal Usuario usuario,
            @PathVariable Long itemId) {
        return ResponseEntity.ok(carrinhoService.removerItem(usuario, itemId));
    }
}