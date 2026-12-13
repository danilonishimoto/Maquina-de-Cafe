package com.coffeemachine.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;

import java.math.BigDecimal;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreditoResponse {

    @Schema(description = "Crédito acumulado disponível na máquina em reais", example = "15.00")
    private BigDecimal credito;
}
