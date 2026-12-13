package com.coffeemachine.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;

import java.math.BigDecimal;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TrocoResponse {

    @Schema(description = "Valor devolvido ao usuário em reais", example = "3.50")
    private BigDecimal valorDevolvido;

    @Schema(description = "Saldo de crédito restante na máquina após a devolução", example = "0.00")
    private BigDecimal credito;
}
