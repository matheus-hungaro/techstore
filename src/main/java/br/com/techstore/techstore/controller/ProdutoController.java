package br.com.techstore.techstore.controller;

import br.com.techstore.techstore.dto.ProdutoResponse;
import br.com.techstore.techstore.service.ProdutoService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/produtos")
public class ProdutoController {

    private final ProdutoService produtoService;

    public ProdutoController(ProdutoService produtoService) {
        this.produtoService = produtoService;
    }

    @GetMapping
    public ResponseEntity<List<ProdutoResponse>> listarAtivos(
            @RequestParam(required = false) String nome,
            @RequestParam(required = false) String categoria) {
        return ResponseEntity.ok(produtoService.listarAtivos(nome, categoria));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ProdutoResponse> buscarDetalhes(@PathVariable Long id) {
        return ResponseEntity.ok(produtoService.buscarAtivoPorId(id));
    }
}