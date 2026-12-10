package br.com.techstore.techstore.repository;

import br.com.techstore.techstore.model.Pedido;
import br.com.techstore.techstore.model.StatusPedido;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PedidoRepository extends JpaRepository<Pedido, Long> {
    List<Pedido> findByClienteIdOrderByDataPedidoDesc(Long clienteId);
    List<Pedido> findAllByOrderByDataPedidoDesc();
    List<Pedido> findByStatusInOrderByDataPedidoDesc(List<StatusPedido> statuses);
}