package com.coffeemachine.service;

import com.coffeemachine.dto.request.PedidoRequest;
import com.coffeemachine.dto.response.CardapioResponse;
import com.coffeemachine.dto.response.PedidoResponse;
import com.coffeemachine.entity.Cardapio;
import com.coffeemachine.entity.MaquinaStatus;
import com.coffeemachine.entity.Pedido;
import com.coffeemachine.entity.enums.EstadoMaquina;
import com.coffeemachine.entity.enums.StatusPedido;
import com.coffeemachine.exception.BusinessException;
import com.coffeemachine.exception.ConflitoOperacaoException;
import com.coffeemachine.exception.CreditoInsuficienteException;
import com.coffeemachine.exception.MaquinaIndisponivelException;
import com.coffeemachine.exception.RecursoNaoEncontradoException;
import com.coffeemachine.repository.CardapioRepository;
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
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PedidoServiceTest {

    @Mock
    private PedidoRepository pedidoRepository;

    @Mock
    private CardapioRepository cardapioRepository;

    @Mock
    private MaquinaService maquinaService;

    @Mock
    private EstoqueService estoqueService;

    @Mock
    private CardapioService cardapioService;

    @InjectMocks
    private PedidoService pedidoService;

    private Cardapio criarCardapio() {
        return Cardapio.builder()
                .id(1L)
                .bebida("Expresso")
                .preco(new BigDecimal("4.50"))
                .tempoPreparo(15)
                .quantidadeAgua(50)
                .quantidadeCafe(10)
                .quantidadeLeite(0)
                .quantidadeChocolate(0)
                .build();
    }

    private MaquinaStatus criarMaquina(EstadoMaquina estado, BigDecimal credito) {
        return MaquinaStatus.builder()
                .id(1L)
                .estado(estado)
                .creditoAtual(credito)
                .preparosDesdeUltimaLimpeza(0)
                .build();
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 2, 3})
    void deveCriarPedidoValidoDebitandoCreditoEConsumindoIngredientes(int acucar) {
        MaquinaStatus maquina = criarMaquina(EstadoMaquina.PRONTA, new BigDecimal("10.00"));
        Cardapio cardapio = criarCardapio();

        when(maquinaService.obterEstadoAtualizado()).thenReturn(maquina);
        when(cardapioRepository.findById(1L)).thenReturn(Optional.of(cardapio));
        when(estoqueService.temIngredientesSuficientes(cardapio, acucar)).thenReturn(true);
        when(pedidoRepository.save(any(Pedido.class))).thenAnswer(inv -> {
            Pedido p = inv.getArgument(0);
            p.setId(99L);
            return p;
        });
        when(maquinaService.salvar(any(MaquinaStatus.class))).thenAnswer(inv -> inv.getArgument(0));
        when(cardapioService.toResponse(cardapio)).thenReturn(
                CardapioResponse.builder().id(1L).nome("Expresso").preco(new BigDecimal("4.50")).build()
        );

        PedidoResponse response = pedidoService.criarPedido(
                PedidoRequest.builder().cardapioId(1L).acucar(acucar).build()
        );

        assertEquals(99L, response.getId());
        assertEquals(StatusPedido.EM_PREPARO, response.getStatus());
        assertEquals(new BigDecimal("5.50"), response.getCreditoRestante());
        assertEquals(EstadoMaquina.PREPARANDO, maquina.getEstado());
        assertEquals(99L, maquina.getPedidoAtualId());
        verify(estoqueService).consumirIngredientes(cardapio, acucar);
    }

    @Test
    void deveLancar404QuandoBebidaNaoExiste() {
        MaquinaStatus maquina = criarMaquina(EstadoMaquina.PRONTA, new BigDecimal("10.00"));
        when(maquinaService.obterEstadoAtualizado()).thenReturn(maquina);
        when(cardapioRepository.findById(999L)).thenReturn(Optional.empty());

        PedidoRequest request = PedidoRequest.builder().cardapioId(999L).acucar(1).build();

        assertThrows(RecursoNaoEncontradoException.class, () -> pedidoService.criarPedido(request));
    }

    @ParameterizedTest
    @ValueSource(ints = {-1, 4})
    void deveLancar400QuandoAcucarForaDoLimite(int acucarInvalido) {
        MaquinaStatus maquina = criarMaquina(EstadoMaquina.PRONTA, new BigDecimal("10.00"));
        when(maquinaService.obterEstadoAtualizado()).thenReturn(maquina);
        when(cardapioRepository.findById(1L)).thenReturn(Optional.of(criarCardapio()));

        PedidoRequest request = PedidoRequest.builder().cardapioId(1L).acucar(acucarInvalido).build();

        assertThrows(BusinessException.class, () -> pedidoService.criarPedido(request));
    }

    @Test
    void deveLancar402QuandoCreditoInsuficiente() {
        MaquinaStatus maquina = criarMaquina(EstadoMaquina.PRONTA, new BigDecimal("2.00"));
        when(maquinaService.obterEstadoAtualizado()).thenReturn(maquina);
        when(cardapioRepository.findById(1L)).thenReturn(Optional.of(criarCardapio()));

        PedidoRequest request = PedidoRequest.builder().cardapioId(1L).acucar(1).build();

        assertThrows(CreditoInsuficienteException.class, () -> pedidoService.criarPedido(request));
    }

    @Test
    void deveLancar409QuandoEstoqueOuCopoInsuficiente() {
        MaquinaStatus maquina = criarMaquina(EstadoMaquina.PRONTA, new BigDecimal("10.00"));
        Cardapio cardapio = criarCardapio();
        when(maquinaService.obterEstadoAtualizado()).thenReturn(maquina);
        when(cardapioRepository.findById(1L)).thenReturn(Optional.of(cardapio));
        when(estoqueService.temIngredientesSuficientes(cardapio, 1)).thenReturn(false);

        PedidoRequest request = PedidoRequest.builder().cardapioId(1L).acucar(1).build();

        assertThrows(ConflitoOperacaoException.class, () -> pedidoService.criarPedido(request));
    }

    @Test
    void deveLancar409QuandoMaquinaEstaPreparando() {
        MaquinaStatus maquina = criarMaquina(EstadoMaquina.PREPARANDO, new BigDecimal("10.00"));
        when(maquinaService.obterEstadoAtualizado()).thenReturn(maquina);
        when(cardapioRepository.findById(1L)).thenReturn(Optional.of(criarCardapio()));

        PedidoRequest request = PedidoRequest.builder().cardapioId(1L).acucar(1).build();

        assertThrows(ConflitoOperacaoException.class, () -> pedidoService.criarPedido(request));
    }

    @ParameterizedTest
    @ValueSource(strings = {"MANUTENCAO", "AGUARDANDO_LIMPEZA"})
    void deveLancar503QuandoMaquinaEstaIndisponivel(String estadoNome) {
        MaquinaStatus maquina = criarMaquina(EstadoMaquina.valueOf(estadoNome), new BigDecimal("10.00"));
        when(maquinaService.obterEstadoAtualizado()).thenReturn(maquina);
        when(cardapioRepository.findById(1L)).thenReturn(Optional.of(criarCardapio()));

        PedidoRequest request = PedidoRequest.builder().cardapioId(1L).acucar(1).build();

        assertThrows(MaquinaIndisponivelException.class, () -> pedidoService.criarPedido(request));
    }

    @Test
    void deveCancelarPedidoEmPreparoEstornandoCreditoSemReporEstoque() {
        MaquinaStatus maquina = criarMaquina(EstadoMaquina.PREPARANDO, new BigDecimal("5.50"));
        maquina.setPedidoAtualId(10L);
        Cardapio cardapio = criarCardapio();
        Pedido pedido = Pedido.builder()
                .id(10L)
                .cardapio(cardapio)
                .porcoesAcucar(2)
                .valorCobrado(new BigDecimal("4.50"))
                .status(StatusPedido.EM_PREPARO)
                .criadoEm(LocalDateTime.now())
                .previsaoTermino(LocalDateTime.now().plusSeconds(15))
                .build();

        when(maquinaService.obterEstadoAtualizado()).thenReturn(maquina);
        when(pedidoRepository.findById(10L)).thenReturn(Optional.of(pedido));
        when(pedidoRepository.save(any(Pedido.class))).thenAnswer(inv -> inv.getArgument(0));
        when(maquinaService.salvar(any(MaquinaStatus.class))).thenAnswer(inv -> inv.getArgument(0));
        when(cardapioService.toResponse(cardapio)).thenReturn(
                CardapioResponse.builder().id(1L).nome("Expresso").build()
        );

        PedidoResponse response = pedidoService.cancelarPedido(10L);

        assertEquals(StatusPedido.CANCELADO, response.getStatus());
        assertEquals(new BigDecimal("10.00"), response.getCreditoRestante());
        assertEquals(EstadoMaquina.PRONTA, maquina.getEstado());
        assertNull(maquina.getPedidoAtualId());
        verifyNoInteractions(estoqueService);
    }

    @ParameterizedTest
    @ValueSource(strings = {"CONCLUIDO", "CANCELADO"})
    void deveLancarErroAoCancelarPedidoJaConcluidoOuCancelado(String statusStr) {
        MaquinaStatus maquina = criarMaquina(EstadoMaquina.PRONTA, new BigDecimal("5.00"));
        Pedido pedido = Pedido.builder()
                .id(10L)
                .status(StatusPedido.valueOf(statusStr))
                .build();

        when(maquinaService.obterEstadoAtualizado()).thenReturn(maquina);
        when(pedidoRepository.findById(10L)).thenReturn(Optional.of(pedido));

        assertThrows(ConflitoOperacaoException.class, () -> pedidoService.cancelarPedido(10L));
    }
}
