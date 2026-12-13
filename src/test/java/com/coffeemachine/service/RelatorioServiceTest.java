package com.coffeemachine.service;

import com.coffeemachine.dto.response.RelatorioResponse;
import com.coffeemachine.entity.Cardapio;
import com.coffeemachine.entity.Pedido;
import com.coffeemachine.entity.enums.StatusPedido;
import com.coffeemachine.exception.BusinessException;
import com.coffeemachine.repository.PedidoRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RelatorioServiceTest {

    @Mock
    private PedidoRepository pedidoRepository;

    @Mock
    private MaquinaService maquinaService;

    @InjectMocks
    private RelatorioService relatorioService;

    @Test
    void deveConsolidarQuantidadeEFaturamentoApenasDePedidosConcluidos() {
        LocalDateTime inicio = LocalDateTime.of(2026, 12, 1, 0, 0);
        LocalDateTime fim = LocalDateTime.of(2026, 12, 13, 23, 59);

        Cardapio expresso = Cardapio.builder().id(1L).bebida("Expresso").build();
        Cardapio capuccino = Cardapio.builder().id(2L).bebida("Capuccino").build();

        Pedido p1 = Pedido.builder().cardapio(expresso).valorCobrado(new BigDecimal("4.50")).status(StatusPedido.CONCLUIDO).build();
        Pedido p2 = Pedido.builder().cardapio(expresso).valorCobrado(new BigDecimal("4.50")).status(StatusPedido.CONCLUIDO).build();
        Pedido p3 = Pedido.builder().cardapio(capuccino).valorCobrado(new BigDecimal("6.00")).status(StatusPedido.CONCLUIDO).build();

        when(pedidoRepository.findByStatusAndCriadoEmBetween(StatusPedido.CONCLUIDO, inicio, fim))
                .thenReturn(List.of(p1, p2, p3));

        RelatorioResponse response = relatorioService.gerarRelatorio(inicio, fim);

        assertEquals(3L, response.getQuantidadeTotalVendida());
        assertEquals(new BigDecimal("15.00"), response.getFaturamentoTotal());
        assertEquals(2, response.getVendasPorBebida().size());
        assertEquals(2L, response.getVendasPorBebida().get(0).getQuantidadeVendida());
        assertEquals(new BigDecimal("9.00"), response.getVendasPorBebida().get(0).getFaturamento());
        assertEquals(1L, response.getVendasPorBebida().get(1).getQuantidadeVendida());
        assertEquals(new BigDecimal("6.00"), response.getVendasPorBebida().get(1).getFaturamento());
        verify(pedidoRepository).findByStatusAndCriadoEmBetween(StatusPedido.CONCLUIDO, inicio, fim);
    }

    @Test
    void deveRetornarRelatorioVazioQuandoNaoHaVendasNoPeriodo() {
        LocalDateTime inicio = LocalDateTime.of(2026, 12, 1, 0, 0);
        LocalDateTime fim = LocalDateTime.of(2026, 12, 1, 23, 59);

        when(pedidoRepository.findByStatusAndCriadoEmBetween(StatusPedido.CONCLUIDO, inicio, fim))
                .thenReturn(List.of());

        RelatorioResponse response = relatorioService.gerarRelatorio(inicio, fim);

        assertEquals(0L, response.getQuantidadeTotalVendida());
        assertEquals(new BigDecimal("0.00"), response.getFaturamentoTotal());
        assertTrue(response.getVendasPorBebida().isEmpty());
    }

    @Test
    void deveLancarExcecaoQuandoPeriodoInvalido() {
        LocalDateTime inicio = LocalDateTime.of(2026, 12, 13, 0, 0);
        LocalDateTime fim = LocalDateTime.of(2026, 12, 1, 0, 0);

        assertThrows(BusinessException.class, () -> relatorioService.gerarRelatorio(inicio, fim));
    }
}
