package com.coffeemachine.repository;

import com.coffeemachine.entity.Pedido;
import com.coffeemachine.entity.enums.StatusPedido;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface PedidoRepository extends JpaRepository<Pedido, Long> {
    
    List<Pedido> findByStatusAndCriadoEmBetween(StatusPedido status, LocalDateTime inicio, LocalDateTime fim);
}
