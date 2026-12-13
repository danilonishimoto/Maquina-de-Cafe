package com.coffeemachine.service;

import com.coffeemachine.dto.request.CreditoRequest;
import com.coffeemachine.dto.request.ManutencaoRequest;
import com.coffeemachine.dto.response.CreditoResponse;
import com.coffeemachine.dto.response.StatusMaquinaResponse;
import com.coffeemachine.dto.response.TrocoResponse;
import com.coffeemachine.entity.MaquinaStatus;
import com.coffeemachine.entity.Pedido;
import com.coffeemachine.entity.enums.EstadoMaquina;
import com.coffeemachine.entity.enums.StatusPedido;
import com.coffeemachine.exception.BusinessException;
import com.coffeemachine.exception.ConflitoOperacaoException;
import com.coffeemachine.repository.MaquinaStatusRepository;
import com.coffeemachine.repository.PedidoRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MaquinaServiceTest {

    @Mock
    private MaquinaStatusRepository maquinaStatusRepository;

    @Mock
    private PedidoRepository pedidoRepository;

    @InjectMocks
    private MaquinaService maquinaService;

    private MaquinaStatus criarMaquina(EstadoMaquina estado, BigDecimal credito, int preparos, Long pedidoAtualId) {
        return MaquinaStatus.builder()
                .id(1L)
                .estado(estado)
                .creditoAtual(credito)
                .preparosDesdeUltimaLimpeza(preparos)
                .pedidoAtualId(pedidoAtualId)
                .build();
    }

    @ParameterizedTest
    @ValueSource(strings = {"0.50", "1.00", "2.00", "5.00", "10.00", "20.00"})
    void deveInserirCadaNotaOuMoedaValida(String valorStr) {
        MaquinaStatus maquina = criarMaquina(EstadoMaquina.PRONTA, BigDecimal.ZERO.setScale(2), 0, null);
        when(maquinaStatusRepository.findById(1L)).thenReturn(Optional.of(maquina));

        BigDecimal valor = new BigDecimal(valorStr);
        CreditoResponse response = maquinaService.inserirCredito(CreditoRequest.builder().valor(valor).build());

        assertEquals(valor, response.getCredito());
        verify(maquinaStatusRepository).save(maquina);
    }

    @ParameterizedTest
    @ValueSource(strings = {"0.25", "3.00", "-5.00", "0.00", "100.00"})
    void deveRejeitarValorDeCreditoInvalido(String valorStr) {
        MaquinaStatus maquina = criarMaquina(EstadoMaquina.PRONTA, BigDecimal.ZERO.setScale(2), 0, null);
        when(maquinaStatusRepository.findById(1L)).thenReturn(Optional.of(maquina));

        CreditoRequest request = CreditoRequest.builder().valor(new BigDecimal(valorStr)).build();

        assertThrows(BusinessException.class, () -> maquinaService.inserirCredito(request));
        verify(maquinaStatusRepository, never()).save(any());
    }

    @Test
    void devePermitirAcumularCreditoAteExatos50Reais() {
        MaquinaStatus maquina = criarMaquina(EstadoMaquina.PRONTA, new BigDecimal("30.00"), 0, null);
        when(maquinaStatusRepository.findById(1L)).thenReturn(Optional.of(maquina));

        CreditoResponse response = maquinaService.inserirCredito(
                CreditoRequest.builder().valor(new BigDecimal("20.00")).build()
        );

        assertEquals(new BigDecimal("50.00"), response.getCredito());
        verify(maquinaStatusRepository).save(maquina);
    }

    @Test
    void deveBloquearCreditoAcimaDe50Reais() {
        MaquinaStatus maquina = criarMaquina(EstadoMaquina.PRONTA, new BigDecimal("40.00"), 0, null);
        when(maquinaStatusRepository.findById(1L)).thenReturn(Optional.of(maquina));

        CreditoRequest request = CreditoRequest.builder().valor(new BigDecimal("20.00")).build();

        assertThrows(BusinessException.class, () -> maquinaService.inserirCredito(request));
        verify(maquinaStatusRepository, never()).save(any());
    }

    @Test
    void deveDevolverTrocoEZerarCredito() {
        MaquinaStatus maquina = criarMaquina(EstadoMaquina.PRONTA, new BigDecimal("12.50"), 0, null);
        when(maquinaStatusRepository.findById(1L)).thenReturn(Optional.of(maquina));

        TrocoResponse response = maquinaService.devolverTroco();

        assertEquals(new BigDecimal("12.50"), response.getValorDevolvido());
        assertEquals(new BigDecimal("0.00"), response.getCredito());
        assertEquals(BigDecimal.ZERO, maquina.getCreditoAtual());
        verify(maquinaStatusRepository).save(maquina);
    }

    @Test
    void deveDevolverTrocoZeroQuandoSaldoJaEhZero() {
        MaquinaStatus maquina = criarMaquina(EstadoMaquina.PRONTA, new BigDecimal("0.00"), 0, null);
        when(maquinaStatusRepository.findById(1L)).thenReturn(Optional.of(maquina));

        TrocoResponse response = maquinaService.devolverTroco();

        assertEquals(new BigDecimal("0.00"), response.getValorDevolvido());
        assertEquals(new BigDecimal("0.00"), response.getCredito());
        verify(maquinaStatusRepository).save(maquina);
    }

    @Test
    void deveManterEstadoPreparandoQuandoPrevisaoTerminoEstaNoFuturo() {
        MaquinaStatus maquina = criarMaquina(EstadoMaquina.PREPARANDO, new BigDecimal("5.00"), 5, 10L);
        Pedido pedido = Pedido.builder()
                .id(10L)
                .status(StatusPedido.EM_PREPARO)
                .previsaoTermino(LocalDateTime.now().plusSeconds(20))
                .build();

        when(maquinaStatusRepository.findById(1L)).thenReturn(Optional.of(maquina));
        when(pedidoRepository.findById(10L)).thenReturn(Optional.of(pedido));

        StatusMaquinaResponse response = maquinaService.consultarStatus();

        assertEquals(EstadoMaquina.PREPARANDO, response.getEstado());
        assertEquals(StatusPedido.EM_PREPARO, pedido.getStatus());
        verify(pedidoRepository, never()).save(any());
    }

    @Test
    void deveConcluirPedidoEVoltarParaProntaAte29Preparos() {
        MaquinaStatus maquina = criarMaquina(EstadoMaquina.PREPARANDO, new BigDecimal("5.00"), 28, 10L);
        Pedido pedido = Pedido.builder()
                .id(10L)
                .status(StatusPedido.EM_PREPARO)
                .previsaoTermino(LocalDateTime.now().minusSeconds(1))
                .build();

        when(maquinaStatusRepository.findById(1L)).thenReturn(Optional.of(maquina));
        when(pedidoRepository.findById(10L)).thenReturn(Optional.of(pedido));
        when(maquinaStatusRepository.save(any(MaquinaStatus.class))).thenAnswer(inv -> inv.getArgument(0));

        StatusMaquinaResponse response = maquinaService.consultarStatus();

        assertEquals(StatusPedido.CONCLUIDO, pedido.getStatus());
        assertEquals(EstadoMaquina.PRONTA, response.getEstado());
        assertEquals(29, maquina.getPreparosDesdeUltimaLimpeza());
        assertNull(maquina.getPedidoAtualId());
        verify(pedidoRepository).save(pedido);
    }

    @Test
    void deveMudarParaAguardandoLimpezaAoAtingirTrigesimoPreparo() {
        MaquinaStatus maquina = criarMaquina(EstadoMaquina.PREPARANDO, new BigDecimal("5.00"), 29, 11L);
        Pedido pedido = Pedido.builder()
                .id(11L)
                .status(StatusPedido.EM_PREPARO)
                .previsaoTermino(LocalDateTime.now().minusSeconds(1))
                .build();

        when(maquinaStatusRepository.findById(1L)).thenReturn(Optional.of(maquina));
        when(pedidoRepository.findById(11L)).thenReturn(Optional.of(pedido));
        when(maquinaStatusRepository.save(any(MaquinaStatus.class))).thenAnswer(inv -> inv.getArgument(0));

        StatusMaquinaResponse response = maquinaService.consultarStatus();

        assertEquals(StatusPedido.CONCLUIDO, pedido.getStatus());
        assertEquals(EstadoMaquina.AGUARDANDO_LIMPEZA, response.getEstado());
        assertEquals(30, maquina.getPreparosDesdeUltimaLimpeza());
        assertNull(maquina.getPedidoAtualId());
    }

    @Test
    void deveRegistrarLimpezaEmManutencaoEZerarContador() {
        MaquinaStatus maquina = criarMaquina(EstadoMaquina.MANUTENCAO, BigDecimal.ZERO, 30, null);
        when(maquinaStatusRepository.findById(1L)).thenReturn(Optional.of(maquina));
        when(maquinaStatusRepository.save(any(MaquinaStatus.class))).thenAnswer(inv -> inv.getArgument(0));

        StatusMaquinaResponse response = maquinaService.registrarLimpeza();

        assertEquals(0, maquina.getPreparosDesdeUltimaLimpeza());
        assertEquals(EstadoMaquina.MANUTENCAO, response.getEstado());
        verify(maquinaStatusRepository).save(maquina);
    }

    @Test
    void deveFalharAoRegistrarLimpezaForaDeManutencao() {
        MaquinaStatus maquina = criarMaquina(EstadoMaquina.AGUARDANDO_LIMPEZA, BigDecimal.ZERO, 30, null);
        when(maquinaStatusRepository.findById(1L)).thenReturn(Optional.of(maquina));

        assertThrows(ConflitoOperacaoException.class, () -> maquinaService.registrarLimpeza());
        verify(maquinaStatusRepository, never()).save(any());
    }

    @Test
    void devePermitirEntrarEmManutencaoQuandoProntaOuAguardandoLimpeza() {
        MaquinaStatus pronta = criarMaquina(EstadoMaquina.PRONTA, BigDecimal.ZERO, 0, null);
        when(maquinaStatusRepository.findById(1L)).thenReturn(Optional.of(pronta));
        when(maquinaStatusRepository.save(any(MaquinaStatus.class))).thenAnswer(inv -> inv.getArgument(0));

        StatusMaquinaResponse respPronta = maquinaService.alterarManutencao(
                ManutencaoRequest.builder().ativo(true).build()
        );
        assertEquals(EstadoMaquina.MANUTENCAO, respPronta.getEstado());

        MaquinaStatus aguardando = criarMaquina(EstadoMaquina.AGUARDANDO_LIMPEZA, BigDecimal.ZERO, 30, null);
        when(maquinaStatusRepository.findById(1L)).thenReturn(Optional.of(aguardando));

        StatusMaquinaResponse respAguardando = maquinaService.alterarManutencao(
                ManutencaoRequest.builder().ativo(true).build()
        );
        assertEquals(EstadoMaquina.MANUTENCAO, respAguardando.getEstado());
    }

    @Test
    void deveBloquearEntradaEmManutencaoQuandoPreparando() {
        MaquinaStatus maquina = criarMaquina(EstadoMaquina.PREPARANDO, BigDecimal.ZERO, 0, 1L);
        Pedido pedidoEmAndamento = Pedido.builder()
                .id(1L)
                .status(StatusPedido.EM_PREPARO)
                .previsaoTermino(LocalDateTime.now().plusSeconds(30))
                .build();

        when(maquinaStatusRepository.findById(1L)).thenReturn(Optional.of(maquina));
        when(pedidoRepository.findById(1L)).thenReturn(Optional.of(pedidoEmAndamento));

        assertThrows(ConflitoOperacaoException.class, () ->
                maquinaService.alterarManutencao(ManutencaoRequest.builder().ativo(true).build())
        );
    }

    @Test
    void deveVoltarParaProntaAoSairDeManutencaoSeLimpo() {
        MaquinaStatus maquina = criarMaquina(EstadoMaquina.MANUTENCAO, BigDecimal.ZERO, 0, null);
        when(maquinaStatusRepository.findById(1L)).thenReturn(Optional.of(maquina));
        when(maquinaStatusRepository.save(any(MaquinaStatus.class))).thenAnswer(inv -> inv.getArgument(0));

        StatusMaquinaResponse response = maquinaService.alterarManutencao(
                ManutencaoRequest.builder().ativo(false).build()
        );

        assertEquals(EstadoMaquina.PRONTA, response.getEstado());
    }

    @Test
    void deveManterAguardandoLimpezaAoSairDeManutencaoSeAindaHouver30OuMaisPreparos() {
        MaquinaStatus maquina = criarMaquina(EstadoMaquina.MANUTENCAO, BigDecimal.ZERO, 30, null);
        when(maquinaStatusRepository.findById(1L)).thenReturn(Optional.of(maquina));
        when(maquinaStatusRepository.save(any(MaquinaStatus.class))).thenAnswer(inv -> inv.getArgument(0));

        StatusMaquinaResponse response = maquinaService.alterarManutencao(
                ManutencaoRequest.builder().ativo(false).build()
        );

        assertEquals(EstadoMaquina.AGUARDANDO_LIMPEZA, response.getEstado());
    }
}
