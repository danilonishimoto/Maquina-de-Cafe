package com.coffeemachine.service;

import com.coffeemachine.dto.response.RelatorioBebidaItemResponse;
import com.coffeemachine.dto.response.RelatorioResponse;
import com.coffeemachine.entity.Cardapio;
import com.coffeemachine.entity.Pedido;
import com.coffeemachine.entity.enums.StatusPedido;
import com.coffeemachine.exception.BusinessException;
import com.coffeemachine.repository.PedidoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class RelatorioService {

    private final PedidoRepository pedidoRepository;
    private final MaquinaService maquinaService;

    @Transactional
    public RelatorioResponse gerarRelatorio(LocalDateTime inicio, LocalDateTime fim) {
        maquinaService.obterEstadoAtualizado();

        if (inicio == null || fim == null || inicio.isAfter(fim)) {
            throw new BusinessException(
                    "Período inválido: a data de início deve ser anterior ou igual à data de fim."
            );
        }

        List<Pedido> pedidosConcluidos = pedidoRepository.findByStatusAndCriadoEmBetween(
                StatusPedido.CONCLUIDO, inicio, fim
        );

        Map<Long, List<Pedido>> pedidosPorBebida = new LinkedHashMap<>();
        for (Pedido pedido : pedidosConcluidos) {
            pedidosPorBebida
                    .computeIfAbsent(pedido.getCardapio().getId(), k -> new java.util.ArrayList<>())
                    .add(pedido);
        }

        List<RelatorioBebidaItemResponse> vendasPorBebida = pedidosPorBebida.values().stream()
                .map(lista -> {
                    Cardapio cardapio = lista.getFirst().getCardapio();
                    BigDecimal faturamentoBebida = lista.stream()
                            .map(Pedido::getValorCobrado)
                            .reduce(BigDecimal.ZERO, BigDecimal::add)
                            .setScale(2, RoundingMode.HALF_UP);

                    return RelatorioBebidaItemResponse.builder()
                            .cardapioId(cardapio.getId())
                            .bebida(cardapio.getBebida())
                            .quantidadeVendida((long) lista.size())
                            .faturamento(faturamentoBebida)
                            .build();
                })
                .sorted(Comparator.comparing(RelatorioBebidaItemResponse::getCardapioId))
                .toList();

        BigDecimal faturamentoTotal = pedidosConcluidos.stream()
                .map(Pedido::getValorCobrado)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);

        return RelatorioResponse.builder()
                .periodoInicio(inicio)
                .periodoFim(fim)
                .quantidadeTotalVendida((long) pedidosConcluidos.size())
                .faturamentoTotal(faturamentoTotal)
                .vendasPorBebida(vendasPorBebida)
                .build();
    }
}
