package com.coffeemachine.entity;

import com.coffeemachine.exception.BusinessException;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name="cardapio")
public class Cardapio {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @Column(name="bebida")
    private String bebida;

    @Column(name = "quantidade_agua")
    private Integer quantidadeAgua;

    @Column(name = "quantidade_cafe")
    private Integer quantidadeCafe;

    @Column(name = "quantidade_leite")
    private Integer quantidadeLeite;

    @Column(name = "quantidade_chocolate")
    private Integer quantidadeChocolate;

    @Column(name = "tempo_preparo")
    private Integer tempoPreparo;

    @Column(name = "preco")
    private BigDecimal preco;

    public void atualizaPreco(BigDecimal novoPreco) {
        if (novoPreco == null || novoPreco.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessException("O novo preço deve ser maior que zero.");
        }
        setPreco(novoPreco);
    }
}
