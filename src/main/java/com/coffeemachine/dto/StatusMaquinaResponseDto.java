package com.coffeemachine.dto;

import java.math.BigDecimal;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;

import com.coffeemachine.enums.EstadoMaquina;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StatusMaquinaResponseDto {

    @Schema(description = "Estado atual da máquina")
    private EstadoMaquina estado;

    @Schema(description = "Crédito disponível na máquina")
    private BigDecimal creditoAtual;
}