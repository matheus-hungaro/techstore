package br.com.techstore.techstore.repository;

import br.com.techstore.techstore.model.Produto;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ProdutoRepository extends JpaRepository<Produto, Long> {

    List<Produto> findByAtivoTrue();

    Optional<Produto> findByIdAndAtivoTrue(Long id);

    @Query("""
        SELECT p FROM Produto p
        WHERE p.ativo = true
          AND (:nome IS NULL OR :nome = '' OR LOWER(p.nome) LIKE LOWER(CONCAT('%', :nome, '%')))
          AND (:categoria IS NULL OR :categoria = '' OR LOWER(p.categoria) = LOWER(:categoria))
        ORDER BY p.id ASC
    """)
    List<Produto> buscarAtivosComFiltros(@Param("nome") String nome, @Param("categoria") String categoria);

    @Query("""
        SELECT p FROM Produto p
        WHERE (:nome IS NULL OR :nome = '' OR LOWER(p.nome) LIKE LOWER(CONCAT('%', :nome, '%')))
          AND (:categoria IS NULL OR :categoria = '' OR LOWER(p.categoria) = LOWER(:categoria))
          AND (:ativo IS NULL OR p.ativo = :ativo)
        ORDER BY p.id ASC
    """)
    List<Produto> buscarAdminComFiltros(@Param("nome") String nome,
                                        @Param("categoria") String categoria,
                                        @Param("ativo") Boolean ativo);
}