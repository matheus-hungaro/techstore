package br.com.techstore.techstore.service;

import br.com.techstore.techstore.dto.AdicionarItemCarrinhoRequest;
import br.com.techstore.techstore.dto.CarrinhoResponse;
import br.com.techstore.techstore.exception.BusinessException;
import br.com.techstore.techstore.model.Carrinho;
import br.com.techstore.techstore.model.PerfilUsuario;
import br.com.techstore.techstore.model.Produto;
import br.com.techstore.techstore.model.Usuario;
import br.com.techstore.techstore.repository.CarrinhoRepository;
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
class CarrinhoServiceTest {

    @Mock
    private CarrinhoRepository carrinhoRepository;

    @Mock
    private ProdutoRepository produtoRepository;

    @InjectMocks
    private CarrinhoService carrinhoService;

    private Usuario cliente;

    @BeforeEach
    void setUp() {
        cliente = new Usuario("Cliente 1", "c1@email.com", "11122233344", "hash", PerfilUsuario.CLIENTE);
        cliente.setId(1L);
    }

    @Test
    @DisplayName("Unitário - Deve adicionar item válido e calcular total do carrinho")
    void deveAdicionarItemValidoAoCarrinho() {
        Produto mouse = new Produto("Mouse RGB", "Desc", "Periféricos", new BigDecimal("150.00"), 10, true);
        mouse.setId(2L);
        Carrinho carrinho = new Carrinho(cliente);

        when(produtoRepository.findById(2L)).thenReturn(Optional.of(mouse));
        when(carrinhoRepository.findByUsuarioId(1L)).thenReturn(Optional.of(carrinho));
        when(carrinhoRepository.saveAndFlush(any(Carrinho.class))).thenAnswer(inv -> inv.getArgument(0));

        CarrinhoResponse resp = carrinhoService.adicionarItem(cliente, new AdicionarItemCarrinhoRequest(2L, 2));

        assertEquals(new BigDecimal("300.00"), resp.valorTotal());
        assertEquals("Produto adicionado ao carrinho!", resp.mensagem());
    }

    @Test
    @DisplayName("Unitário - RN001: Deve impedir adição quando quantidade exceder estoque")
    void deveImpedirQuantidadeMaiorQueEstoque() {
        Produto notebook = new Produto("Notebook", "Desc", "Notebooks", new BigDecimal("4500.00"), 5, true);
        notebook.setId(1L);
        when(produtoRepository.findById(1L)).thenReturn(Optional.of(notebook));
        when(carrinhoRepository.findByUsuarioId(1L)).thenReturn(Optional.of(new Carrinho(cliente)));

        BusinessException ex = assertThrows(BusinessException.class,
                () -> carrinhoService.adicionarItem(cliente, new AdicionarItemCarrinhoRequest(1L, 8)));
        assertEquals("Quantidade solicitada excede o estoque disponível.", ex.getMessage());
    }

    @Test
    @DisplayName("Unitário - RN007: Deve impedir adição de produto inativo ou com estoque zero")
    void deveImpedirProdutoInativoOuSemEstoque() {
        Produto inativo = new Produto("Monitor", "Desc", "Monitores", new BigDecimal("900.00"), 3, false);
        inativo.setId(4L);
        when(produtoRepository.findById(4L)).thenReturn(Optional.of(inativo));

        BusinessException ex = assertThrows(BusinessException.class,
                () -> carrinhoService.adicionarItem(cliente, new AdicionarItemCarrinhoRequest(4L, 1)));
        assertEquals("Produto indisponível para compra.", ex.getMessage());
    }

    @Test
    @DisplayName("Unitário - Deve impedir adição com quantidade menor ou igual a zero")
    void deveImpedirQuantidadeZeroOuNegativa() {
        BusinessException ex = assertThrows(BusinessException.class,
                () -> carrinhoService.adicionarItem(cliente, new AdicionarItemCarrinhoRequest(1L, 0)));
        assertEquals("A quantidade deve ser maior que zero.", ex.getMessage());
    }
}