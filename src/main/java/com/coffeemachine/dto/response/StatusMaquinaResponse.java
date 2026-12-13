package com.coffeemachine.dto.response;

import com.coffeemachine.entity.enums.EstadoMaquina;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;

import java.math.BigDecimal;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StatusMaquinaResponse {

    @Schema(description = "Estado atual da máquina", example = "PRONTA")
    private EstadoMaquina estado;

    @Schema(description = "Crédito disponível na máquina em reais", example = "10.00")
    private BigDecimal creditoAtual;
}
