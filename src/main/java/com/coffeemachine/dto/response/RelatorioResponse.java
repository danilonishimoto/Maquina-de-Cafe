package com.coffeemachine.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RelatorioResponse {

    @Schema(description = "Data e hora de início do período consultado", example = "2026-12-01T00:00:00")
    private LocalDateTime periodoInicio;

    @Schema(description = "Data e hora de término do período consultado", example = "2026-12-13T23:59:59")
    private LocalDateTime periodoFim;

    @Schema(description = "Quantidade total de bebidas vendidas no período", example = "45")
    private Long quantidadeTotalVendida;

    @Schema(description = "Faturamento total acumulado no período em reais", example = "245.50")
    private BigDecimal faturamentoTotal;

    @Schema(description = "Lista de vendas agrupadas por bebida no período")
    private List<RelatorioBebidaItemResponse> vendasPorBebida;
}
