package br.com.techstore.techstore.service;

import br.com.techstore.techstore.dto.EstoqueRequest;
import br.com.techstore.techstore.dto.ProdutoRequest;
import br.com.techstore.techstore.dto.ProdutoResponse;
import br.com.techstore.techstore.exception.BusinessException;
import br.com.techstore.techstore.exception.ResourceNotFoundException;
import br.com.techstore.techstore.model.Produto;
import br.com.techstore.techstore.repository.ProdutoRepository;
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
class ProdutoServiceTest {

    @Mock
    private ProdutoRepository produtoRepository;

    @InjectMocks
    private ProdutoService produtoService;

    @Test
    @DisplayName("Unitário - Deve cadastrar produto inicialmente ativo")
    void deveCadastrarProdutoAtivo() {
        ProdutoRequest req = new ProdutoRequest("SSD NVMe 1TB", "PCIe 4.0", "Armazenamento", new BigDecimal("489.90"), 15);
        when(produtoRepository.save(any(Produto.class))).thenAnswer(inv -> {
            Produto p = inv.getArgument(0);
            p.setId(10L);
            return p;
        });

        ProdutoResponse resp = produtoService.cadastrar(req);

        assertTrue(resp.ativo());
        assertEquals(15, resp.estoque());
        assertEquals("Produto cadastrado com sucesso!", resp.mensagem());
    }

    @Test
    @DisplayName("Unitário - Deve realizar exclusão lógica (inativação) preservando registro")
    void deveInativarProdutoLogicamente() {
        Produto produto = new Produto("Mouse RGB", "Desc", "Periféricos", new BigDecimal("149.90"), 10, true);
        produto.setId(2L);
        when(produtoRepository.findById(2L)).thenReturn(Optional.of(produto));
        when(produtoRepository.save(any(Produto.class))).thenAnswer(inv -> inv.getArgument(0));

        ProdutoResponse resp = produtoService.inativar(2L);

        assertFalse(resp.ativo());
        assertEquals("Produto inativado com sucesso!", resp.mensagem());
        verify(produtoRepository, never()).delete(any());
    }

    @Test
    @DisplayName("Unitário - Deve bloquear atualização de estoque negativo")
    void deveBloquearEstoqueNegativo() {
        BusinessException ex = assertThrows(BusinessException.class,
                () -> produtoService.atualizarEstoque(1L, new EstoqueRequest(-3)));
        assertEquals("A quantidade em estoque não pode ser negativa.", ex.getMessage());
    }

    @Test
    @DisplayName("Unitário - Deve lançar exceção ao consultar produto inativo na área do cliente")
    void deveBloquearConsultaProdutoInativoNaLoja() {
        when(produtoRepository.findByIdAndAtivoTrue(4L)).thenReturn(Optional.empty());

        ResourceNotFoundException ex = assertThrows(ResourceNotFoundException.class,
                () -> produtoService.buscarAtivoPorId(4L));
        assertEquals("Produto indisponível ou não encontrado.", ex.getMessage());
    }
}