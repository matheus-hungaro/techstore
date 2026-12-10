package br.com.techstore.techstore.controller;

import br.com.techstore.techstore.dto.AtualizarStatusPedidoRequest;
import br.com.techstore.techstore.dto.PedidoResponse;
import br.com.techstore.techstore.dto.VendasResumoResponse;
import br.com.techstore.techstore.service.PedidoService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin")
public class AdminPedidoController {

    private final PedidoService pedidoService;

    public AdminPedidoController(PedidoService pedidoService) {
        this.pedidoService = pedidoService;
    }

    @GetMapping("/pedidos")
    public ResponseEntity<List<PedidoResponse>> listarTodosPedidos() {
        return ResponseEntity.ok(pedidoService.listarTodosPedidosAdmin());
    }

    @GetMapping("/pedidos/{id}")
    public ResponseEntity<PedidoResponse> buscarPedido(@PathVariable Long id) {
        return ResponseEntity.ok(pedidoService.buscarPedidoAdmin(id));
    }

    @PatchMapping("/pedidos/{id}/status")
    public ResponseEntity<PedidoResponse> atualizarStatus(
            @PathVariable Long id,
            @Valid @RequestBody AtualizarStatusPedidoRequest request) {
        return ResponseEntity.ok(pedidoService.atualizarStatusAdmin(id, request));
    }

    @GetMapping("/vendas")
    public ResponseEntity<VendasResumoResponse> consultarVendas() {
        return ResponseEntity.ok(pedidoService.consultarVendasRealizadas());
    }
}