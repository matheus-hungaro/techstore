package br.com.techstore.techstore.service;

import br.com.techstore.techstore.dto.AtualizarStatusPedidoRequest;
import br.com.techstore.techstore.dto.PedidoResponse;
import br.com.techstore.techstore.exception.BusinessException;
import br.com.techstore.techstore.model.*;
import br.com.techstore.techstore.repository.CarrinhoRepository;
import br.com.techstore.techstore.repository.PedidoRepository;
import br.com.techstore.techstore.repository.ProdutoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PedidoServiceTest {

    @Mock
    private PedidoRepository pedidoRepository;

    @Mock
    private CarrinhoRepository carrinhoRepository;

    @Mock
    private ProdutoRepository produtoRepository;

    @InjectMocks
    private PedidoService pedidoService;

    private Usuario cliente;

    @BeforeEach
    void setUp() {
        cliente = new Usuario("Cliente 1", "c1@email.com", "11122233344", "hash", PerfilUsuario.CLIENTE);
        cliente.setId(1L);
    }

    @Test
    @DisplayName("Unitário - RN002: Deve finalizar compra, abater estoque e confirmar pedido")
    void deveFinalizarCompraEAbaterEstoque() {
        Produto notebook = new Produto("Notebook", "Desc", "Notebooks", new BigDecimal("4500.00"), 5, true);
        notebook.setId(1L);
        Carrinho carrinho = new Carrinho(cliente);
        carrinho.getItens().add(new ItemCarrinho(carrinho, notebook, 2));

        when(carrinhoRepository.findByUsuarioId(1L)).thenReturn(Optional.of(carrinho));
        when(produtoRepository.findById(1L)).thenReturn(Optional.of(notebook));
        when(pedidoRepository.save(any(Pedido.class))).thenAnswer(inv -> {
            Pedido p = inv.getArgument(0);
            p.setId(100L);
            return p;
        });

        PedidoResponse resp = pedidoService.finalizarCompra(cliente);

        assertEquals(StatusPedido.CONFIRMADO, resp.status());
        assertEquals(new BigDecimal("9000.00"), resp.valorTotal());
        assertEquals(3, notebook.getEstoque());
        assertTrue(carrinho.getItens().isEmpty());
    }

    @Test
    @DisplayName("Unitário - Deve impedir checkout com carrinho vazio")
    void deveImpedirCheckoutCarrinhoVazio() {
        when(carrinhoRepository.findByUsuarioId(1L)).thenReturn(Optional.of(new Carrinho(cliente)));

        BusinessException ex = assertThrows(BusinessException.class, () -> pedidoService.finalizarCompra(cliente));
        assertEquals("Seu carrinho está vazio.", ex.getMessage());
    }

    @Test
    @DisplayName("Unitário - RN003: Deve lançar exceção para rollback quando segundo item não tiver estoque")
    void deveFalharQuandoSegundoItemSemEstoque() {
        Produto p1 = new Produto("Notebook", "Desc", "Notebooks", new BigDecimal("4500.00"), 5, true);
        p1.setId(1L);
        Produto p2 = new Produto("Mouse", "Desc", "Periféricos", new BigDecimal("150.00"), 1, true);
        p2.setId(2L);

        Carrinho carrinho = new Carrinho(cliente);
        carrinho.getItens().add(new ItemCarrinho(carrinho, p1, 1));
        carrinho.getItens().add(new ItemCarrinho(carrinho, p2, 3));

        when(carrinhoRepository.findByUsuarioId(1L)).thenReturn(Optional.of(carrinho));
        when(produtoRepository.findById(1L)).thenReturn(Optional.of(p1));
        when(produtoRepository.findById(2L)).thenReturn(Optional.of(p2));

        BusinessException ex = assertThrows(BusinessException.class, () -> pedidoService.finalizarCompra(cliente));
        assertTrue(ex.getMessage().contains("estoque insuficiente para o produto Mouse"));
        verify(pedidoRepository, never()).save(any());
    }

    @Test
    @DisplayName("Unitário - RN008: Deve cancelar pedido CONFIRMADO e repor estoque")
    void deveCancelarPedidoConfirmadoEReporEstoque() {
        Produto notebook = new Produto("Notebook", "Desc", "Notebooks", new BigDecimal("4500.00"), 4, true);
        notebook.setId(1L);

        Pedido pedido = new Pedido(cliente, new BigDecimal("4500.00"));
        pedido.setId(50L);
        pedido.adicionarItem(new ItemPedido(notebook, 1, new BigDecimal("4500.00")));

        when(pedidoRepository.findById(50L)).thenReturn(Optional.of(pedido));
        when(produtoRepository.findById(1L)).thenReturn(Optional.of(notebook));
        when(pedidoRepository.save(any(Pedido.class))).thenAnswer(inv -> inv.getArgument(0));

        PedidoResponse resp = pedidoService.cancelarPedido(cliente, 50L);

        assertEquals(StatusPedido.CANCELADO, resp.status());
        assertEquals(5, notebook.getEstoque());
    }

    @Test
    @DisplayName("Unitário - Deve impedir transição inválida de status de pedido CANCELADO")
    void deveImpedirTransicaoInvalidaDeStatus() {
        Pedido pedido = new Pedido(cliente, new BigDecimal("150.00"));
        pedido.setId(60L);
        pedido.setStatus(StatusPedido.CANCELADO);

        when(pedidoRepository.findById(60L)).thenReturn(Optional.of(pedido));

        BusinessException ex = assertThrows(BusinessException.class,
                () -> pedidoService.atualizarStatusAdmin(60L, new AtualizarStatusPedidoRequest(StatusPedido.ENVIADO)));
        assertEquals("Transição de status não permitida para este pedido.", ex.getMessage());
    }
}