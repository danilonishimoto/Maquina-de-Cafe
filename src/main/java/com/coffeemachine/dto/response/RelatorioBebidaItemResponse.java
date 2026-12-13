package com.coffeemachine.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;

import java.math.BigDecimal;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RelatorioBebidaItemResponse {

    @Schema(description = "Identificador da bebida no cardápio", example = "1")
    private Long cardapioId;

    @Schema(description = "Nome da bebida", example = "Café expresso")
    private String bebida;

    @Schema(description = "Quantidade total vendida da bebida no período", example = "12")
    private Long quantidadeVendida;

    @Schema(description = "Faturamento total obtido com a bebida no período em reais", example = "48.00")
    private BigDecimal faturamento;
}
