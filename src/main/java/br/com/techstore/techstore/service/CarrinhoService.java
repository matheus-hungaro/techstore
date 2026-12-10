package br.com.techstore.techstore.service;

import br.com.techstore.techstore.dto.AdicionarItemCarrinhoRequest;
import br.com.techstore.techstore.dto.AtualizarItemCarrinhoRequest;
import br.com.techstore.techstore.dto.CarrinhoResponse;
import br.com.techstore.techstore.exception.BusinessException;
import br.com.techstore.techstore.exception.ResourceNotFoundException;
import br.com.techstore.techstore.model.Carrinho;
import br.com.techstore.techstore.model.ItemCarrinho;
import br.com.techstore.techstore.model.Produto;
import br.com.techstore.techstore.model.Usuario;
import br.com.techstore.techstore.repository.CarrinhoRepository;
import br.com.techstore.techstore.repository.ProdutoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CarrinhoService {

    private final CarrinhoRepository carrinhoRepository;
    private final ProdutoRepository produtoRepository;

    public CarrinhoService(CarrinhoRepository carrinhoRepository, ProdutoRepository produtoRepository) {
        this.carrinhoRepository = carrinhoRepository;
        this.produtoRepository = produtoRepository;
    }

    @Transactional
    public CarrinhoResponse consultarCarrinho(Usuario usuario) {
        Carrinho carrinho = obterOuCriarCarrinho(usuario);
        return CarrinhoResponse.from(carrinho, null);
    }

    @Transactional
    public CarrinhoResponse adicionarItem(Usuario usuario, AdicionarItemCarrinhoRequest request) {
        if (request == null || request.quantidade() == null || request.quantidade() <= 0) {
            throw new BusinessException("A quantidade deve ser maior que zero.");
        }

        Produto produto = produtoRepository.findById(request.produtoId())
                .orElseThrow(() -> new BusinessException("Produto indisponível para compra."));

        if (!Boolean.TRUE.equals(produto.getAtivo()) || produto.getEstoque() <= 0) {
            throw new BusinessException("Produto indisponível para compra.");
        }

        Carrinho carrinho = obterOuCriarCarrinho(usuario);

        ItemCarrinho itemExistente = carrinho.getItens().stream()
                .filter(i -> i.getProduto().getId().equals(produto.getId()))
                .findFirst()
                .orElse(null);

        int novaQuantidade = (itemExistente != null ? itemExistente.getQuantidade() : 0) + request.quantidade();

        if (novaQuantidade > produto.getEstoque()) {
            throw new BusinessException("Quantidade solicitada excede o estoque disponível.");
        }

        if (itemExistente != null) {
            itemExistente.setQuantidade(novaQuantidade);
        } else {
            carrinho.getItens().add(new ItemCarrinho(carrinho, produto, novaQuantidade));
        }

        Carrinho salvo = carrinhoRepository.saveAndFlush(carrinho);
        return CarrinhoResponse.from(salvo, "Produto adicionado ao carrinho!");
    }

    @Transactional
    public CarrinhoResponse atualizarQuantidade(Usuario usuario, Long itemId, AtualizarItemCarrinhoRequest request) {
        if (request == null || request.quantidade() == null || request.quantidade() <= 0) {
            throw new BusinessException("A quantidade deve ser maior que zero.");
        }

        Carrinho carrinho = obterOuCriarCarrinho(usuario);
        ItemCarrinho item = carrinho.getItens().stream()
                .filter(i -> i.getId().equals(itemId))
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Item não encontrado no carrinho."));

        Produto produto = produtoRepository.findById(item.getProduto().getId())
                .orElseThrow(() -> new BusinessException("Produto indisponível para compra."));

        if (!Boolean.TRUE.equals(produto.getAtivo()) || produto.getEstoque() <= 0) {
            throw new BusinessException("Produto indisponível para compra.");
        }

        if (request.quantidade() > produto.getEstoque()) {
            throw new BusinessException("Quantidade solicitada excede o estoque disponível.");
        }

        item.setQuantidade(request.quantidade());
        Carrinho salvo = carrinhoRepository.saveAndFlush(carrinho);
        return CarrinhoResponse.from(salvo, "Quantidade atualizada com sucesso!");
    }

    @Transactional
    public CarrinhoResponse removerItem(Usuario usuario, Long itemId) {
        Carrinho carrinho = obterOuCriarCarrinho(usuario);
        boolean removido = carrinho.getItens().removeIf(i -> i.getId().equals(itemId));
        if (!removido) {
            throw new ResourceNotFoundException("Item não encontrado no carrinho.");
        }

        Carrinho salvo = carrinhoRepository.saveAndFlush(carrinho);
        return CarrinhoResponse.from(salvo, "Item removido do carrinho.");
    }

    private Carrinho obterOuCriarCarrinho(Usuario usuario) {
        return carrinhoRepository.findByUsuarioId(usuario.getId())
                .orElseGet(() -> carrinhoRepository.save(new Carrinho(usuario)));
    }
}