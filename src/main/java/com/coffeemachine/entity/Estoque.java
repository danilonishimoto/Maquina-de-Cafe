package com.coffeemachine.entity;

import jakarta.persistence.*;
import lombok.*;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name="estoque")
public class Estoque {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @Column(name="item")
    private String item;

    @Column(name = "quantidade_atual")
    private Integer quantidadeAtual;

    @Column(name = "capacidade_maxima")
    private Integer capacidadeMaxima;

    @Column(name = "limiar")
    private Integer limiar;

    public boolean isNivelBaixo() {
        return this.quantidadeAtual < this.limiar;
    }

    public boolean temQuantidadeSuficiente(int quantidadeNecessaria) {
        return this.quantidadeAtual >= quantidadeNecessaria;
    }

    public void consumir(int quantidade) {
        quantidadeAtual -= quantidade;
    }

    public void reabastecer(int quantidade) {
        if (quantidade <= 0) {
//          throw new BusinessException("A quantidade para reabastecimento deve ser maior que zero."); lançar exceção
            System.out.println("A quantidade para reabastecimento deve ser maior que zero.");
        }
        if (this.quantidadeAtual + quantidade > this.capacidadeMaxima) {
//          throw new CapacidadeExcedidaException("Reabastecimento ultrapassa a capacidade máxima do reservatório."); lançar exceção
            System.out.println("Reabastecimento ultrapassa a capacidade máxima do reservatório.");
        }
        this.quantidadeAtual += quantidade;
    }
}
