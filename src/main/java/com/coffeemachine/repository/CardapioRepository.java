package com.coffeemachine.repository;

import com.coffeemachine.entity.Cardapio;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface CardapioRepository extends JpaRepository<Cardapio, Long> {

    List<Cardapio> findAllByOrderByIdAsc();
}
