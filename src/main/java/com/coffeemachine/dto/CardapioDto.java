package com.coffeemachine.dto;

import java.math.BigDecimal;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CardapioDto {

    @Schema(description = "Identificador do item do cardápio")
    private Integer id;

    @Schema(description = "Nome do produto")
    private String nome;

    @Schema(description = "Preço do produto")
    private BigDecimal preco;

    @Schema(description = "Tempo de preparo em segundos")
    private Integer tempoPreparoSegundos;
}