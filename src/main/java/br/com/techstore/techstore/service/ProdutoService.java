package br.com.techstore.techstore.service;

import br.com.techstore.techstore.dto.EstoqueRequest;
import br.com.techstore.techstore.dto.ProdutoRequest;
import br.com.techstore.techstore.dto.ProdutoResponse;
import br.com.techstore.techstore.exception.BusinessException;
import br.com.techstore.techstore.exception.ResourceNotFoundException;
import br.com.techstore.techstore.model.Produto;
import br.com.techstore.techstore.repository.ProdutoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ProdutoService {

    private final ProdutoRepository produtoRepository;

    public ProdutoService(ProdutoRepository produtoRepository) {
        this.produtoRepository = produtoRepository;
    }

    // --- ÁREA DO CLIENTE (SOMENTE PRODUTOS ATIVOS) ---

    public List<ProdutoResponse> listarAtivos(String nome, String categoria) {
        return produtoRepository.buscarAtivosComFiltros(normalizar(nome), normalizar(categoria))
                .stream()
                .map(ProdutoResponse::from)
                .toList();
    }

    public ProdutoResponse buscarAtivoPorId(Long id) {
        Produto produto = produtoRepository.findByIdAndAtivoTrue(id)
                .orElseThrow(() -> new ResourceNotFoundException("Produto indisponível ou não encontrado."));
        return ProdutoResponse.from(produto);
    }

    // --- ÁREA ADMINISTRATIVA (TODOS OS PRODUTOS) ---

    public List<ProdutoResponse> listarAdmin(String nome, String categoria, Boolean ativo) {
        return produtoRepository.buscarAdminComFiltros(normalizar(nome), normalizar(categoria), ativo)
                .stream()
                .map(ProdutoResponse::from)
                .toList();
    }

    public ProdutoResponse buscarAdminPorId(Long id) {
        Produto produto = buscarEntidadePorId(id);
        return ProdutoResponse.from(produto);
    }

    @Transactional
    public ProdutoResponse cadastrar(ProdutoRequest request) {
        Produto novo = new Produto(
                request.nome().trim(),
                request.descricao().trim(),
                request.categoria().trim(),
                request.preco(),
                request.estoque(),
                true,
                normalizar(request.imagemUrl())
        );
        Produto salvo = produtoRepository.save(novo);
        return ProdutoResponse.from(salvo, "Produto cadastrado com sucesso!");
    }

    @Transactional
    public ProdutoResponse editar(Long id, ProdutoRequest request) {
        Produto produto = buscarEntidadePorId(id);
        produto.setNome(request.nome().trim());
        produto.setDescricao(request.descricao().trim());
        produto.setCategoria(request.categoria().trim());
        produto.setPreco(request.preco());
        produto.setEstoque(request.estoque());
        produto.setImagemUrl(normalizar(request.imagemUrl()));

        Produto atualizado = produtoRepository.save(produto);
        return ProdutoResponse.from(atualizado, "Produto atualizado com sucesso!");
    }

    @Transactional
    public ProdutoResponse atualizarEstoque(Long id, EstoqueRequest request) {
        if (request == null || request.estoque() == null || request.estoque() < 0) {
            throw new BusinessException("A quantidade em estoque não pode ser negativa.");
        }
        Produto produto = buscarEntidadePorId(id);
        produto.setEstoque(request.estoque());

        Produto atualizado = produtoRepository.save(produto);
        return ProdutoResponse.from(atualizado, "Estoque atualizado com sucesso!");
    }

    @Transactional
    public ProdutoResponse inativar(Long id) {
        Produto produto = buscarEntidadePorId(id);
        produto.setAtivo(false);

        Produto inativado = produtoRepository.save(produto);
        return ProdutoResponse.from(inativado, "Produto inativado com sucesso!");
    }

    @Transactional
    public ProdutoResponse reativar(Long id) {
        Produto produto = buscarEntidadePorId(id);
        produto.setAtivo(true);

        Produto reativado = produtoRepository.save(produto);
        return ProdutoResponse.from(reativado, "Produto reativado com sucesso!");
    }

    private Produto buscarEntidadePorId(Long id) {
        return produtoRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Produto não encontrado."));
    }

    private String normalizar(String valor) {
        return (valor == null || valor.trim().isEmpty()) ? null : valor.trim();
    }
}