package com.coffeemachine.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.*;

import java.math.BigDecimal;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AtualizarPrecoRequest {

    @NotNull(message = "O novo preço é obrigatório")
    @Positive(message = "O novo preço deve ser maior que zero")
    @Schema(description = "Novo preço da bebida em reais", example = "5.50")
    private BigDecimal novoPreco;
}
