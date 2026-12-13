package com.coffeemachine.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;

import java.math.BigDecimal;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CardapioResponse {

    @Schema(description = "Identificador do item do cardápio", example = "1")
    private Long id;

    @Schema(description = "Nome da bebida", example = "Café expresso")
    private String nome;

    @Schema(description = "Preço da bebida em reais", example = "4.00")
    private BigDecimal preco;

    @Schema(description = "Tempo de preparo em segundos", example = "5")
    private Integer tempoPreparoSegundos;

    @Schema(description = "Indica se a bebida está disponível considerando o estoque atual", example = "true")
    private Boolean disponivel;
}
