package br.com.techstore.techstore.service;

import br.com.techstore.techstore.dto.AtualizarStatusPedidoRequest;
import br.com.techstore.techstore.dto.PedidoResponse;
import br.com.techstore.techstore.dto.VendasResumoResponse;
import br.com.techstore.techstore.exception.BusinessException;
import br.com.techstore.techstore.exception.ForbiddenException;
import br.com.techstore.techstore.exception.ResourceNotFoundException;
import br.com.techstore.techstore.model.*;
import br.com.techstore.techstore.repository.CarrinhoRepository;
import br.com.techstore.techstore.repository.PedidoRepository;
import br.com.techstore.techstore.repository.ProdutoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
public class PedidoService {

    private final PedidoRepository pedidoRepository;
    private final CarrinhoRepository carrinhoRepository;
    private final ProdutoRepository produtoRepository;

    public PedidoService(PedidoRepository pedidoRepository,
                         CarrinhoRepository carrinhoRepository,
                         ProdutoRepository produtoRepository) {
        this.pedidoRepository = pedidoRepository;
        this.carrinhoRepository = carrinhoRepository;
        this.produtoRepository = produtoRepository;
    }

    // --- ÁREA DO CLIENTE ---

    @Transactional
    public PedidoResponse finalizarCompra(Usuario cliente) {
        Carrinho carrinho = carrinhoRepository.findByUsuarioId(cliente.getId())
                .orElse(null);

        if (carrinho == null || carrinho.getItens().isEmpty()) {
            throw new BusinessException("Seu carrinho está vazio.");
        }

        Pedido pedido = new Pedido(cliente, BigDecimal.ZERO);
        BigDecimal total = BigDecimal.ZERO;

        for (ItemCarrinho itemCarrinho : carrinho.getItens()) {
            Produto produto = produtoRepository.findById(itemCarrinho.getProduto().getId())
                    .orElseThrow(() -> new BusinessException("Compra não concluída: existe produto inativo no carrinho."));

            if (!Boolean.TRUE.equals(produto.getAtivo())) {
                throw new BusinessException("Compra não concluída: existe produto inativo no carrinho.");
            }

            if (itemCarrinho.getQuantidade() <= 0) {
                throw new BusinessException("A quantidade deve ser maior que zero.");
            }

            if (produto.getEstoque() < itemCarrinho.getQuantidade()) {
                throw new BusinessException(
                        "Compra não concluída: estoque insuficiente para o produto " + produto.getNome() + "."
                );
            }

            produto.setEstoque(produto.getEstoque() - itemCarrinho.getQuantidade());
            produtoRepository.save(produto);

            ItemPedido itemPedido = new ItemPedido(produto, itemCarrinho.getQuantidade(), produto.getPreco());
            pedido.adicionarItem(itemPedido);
            total = total.add(itemPedido.getSubtotal());
        }

        pedido.setValorTotal(total);
        pedido.setStatus(StatusPedido.CONFIRMADO);
        Pedido pedidoSalvo = pedidoRepository.save(pedido);

        carrinho.getItens().clear();
        carrinhoRepository.saveAndFlush(carrinho);

        return PedidoResponse.from(pedidoSalvo, "Pedido confirmado com sucesso!");
    }

    public List<PedidoResponse> listarPedidosDoCliente(Usuario cliente) {
        return pedidoRepository.findByClienteIdOrderByDataPedidoDesc(cliente.getId())
                .stream()
                .map(PedidoResponse::from)
                .toList();
    }

    public PedidoResponse buscarPedidoDoCliente(Usuario cliente, Long pedidoId) {
        Pedido pedido = pedidoRepository.findById(pedidoId)
                .orElseThrow(() -> new ResourceNotFoundException("Pedido não encontrado."));

        if (!pedido.getCliente().getId().equals(cliente.getId())) {
            throw new ForbiddenException("Acesso negado: você só pode consultar seus próprios pedidos.");
        }

        return PedidoResponse.from(pedido);
    }

    @Transactional
    public PedidoResponse cancelarPedido(Usuario cliente, Long pedidoId) {
        Pedido pedido = pedidoRepository.findById(pedidoId)
                .orElseThrow(() -> new ResourceNotFoundException("Pedido não encontrado."));

        if (!pedido.getCliente().getId().equals(cliente.getId())) {
            throw new ForbiddenException("Acesso negado: não é permitido cancelar pedidos de outros clientes.");
        }

        if (pedido.getStatus() != StatusPedido.CONFIRMADO) {
            throw new BusinessException("Não é possível cancelar um pedido com status " + pedido.getStatus() + ".");
        }

        for (ItemPedido item : pedido.getItens()) {
            Produto produto = produtoRepository.findById(item.getProduto().getId())
                    .orElseThrow(() -> new ResourceNotFoundException("Produto não encontrado."));
            produto.setEstoque(produto.getEstoque() + item.getQuantidade());
            produtoRepository.save(produto);
        }

        pedido.setStatus(StatusPedido.CANCELADO);
        Pedido atualizado = pedidoRepository.save(pedido);
        return PedidoResponse.from(atualizado, "Pedido cancelado com sucesso e estoque atualizado.");
    }

    // --- ÁREA ADMINISTRATIVA ---

    public List<PedidoResponse> listarTodosPedidosAdmin() {
        return pedidoRepository.findAllByOrderByDataPedidoDesc()
                .stream()
                .map(PedidoResponse::from)
                .toList();
    }

    public PedidoResponse buscarPedidoAdmin(Long pedidoId) {
        Pedido pedido = pedidoRepository.findById(pedidoId)
                .orElseThrow(() -> new ResourceNotFoundException("Pedido não encontrado."));
        return PedidoResponse.from(pedido);
    }

    @Transactional
    public PedidoResponse atualizarStatusAdmin(Long pedidoId, AtualizarStatusPedidoRequest request) {
        Pedido pedido = pedidoRepository.findById(pedidoId)
                .orElseThrow(() -> new ResourceNotFoundException("Pedido não encontrado."));

        StatusPedido atual = pedido.getStatus();
        StatusPedido novo = request.status();

        boolean transicaoValida =
                (atual == StatusPedido.CONFIRMADO && novo == StatusPedido.ENVIADO) ||
                (atual == StatusPedido.ENVIADO && novo == StatusPedido.ENTREGUE);

        if (!transicaoValida) {
            throw new BusinessException("Transição de status não permitida para este pedido.");
        }

        pedido.setStatus(novo);
        Pedido atualizado = pedidoRepository.save(pedido);
        return PedidoResponse.from(atualizado, "Status do pedido atualizado com sucesso!");
    }

    public VendasResumoResponse consultarVendasRealizadas() {
        List<StatusPedido> statusEfetivos = List.of(
                StatusPedido.CONFIRMADO,
                StatusPedido.ENVIADO,
                StatusPedido.ENTREGUE
        );

        List<PedidoResponse> vendas = pedidoRepository.findByStatusInOrderByDataPedidoDesc(statusEfetivos)
                .stream()
                .map(PedidoResponse::from)
                .toList();

        BigDecimal totalFaturado = vendas.stream()
                .map(PedidoResponse::valorTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        return new VendasResumoResponse(vendas.size(), totalFaturado, vendas);
    }
}