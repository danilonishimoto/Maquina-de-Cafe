package com.coffeemachine.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.math.BigDecimal;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreditoRequest {

    @NotNull(message = "O valor do crédito é obrigatório")
    @Schema(description = "Valor monetário a ser inserido na máquina (aceitos: 0.50, 1.00, 2.00, 5.00, 10.00, 20.00)", example = "5.00")
    private BigDecimal valor;
}
