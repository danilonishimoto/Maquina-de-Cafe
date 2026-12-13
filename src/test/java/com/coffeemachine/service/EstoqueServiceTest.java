package com.coffeemachine.service;

import com.coffeemachine.dto.request.ReabastecerRequest;
import com.coffeemachine.dto.response.EstoqueItemResponse;
import com.coffeemachine.dto.response.EstoqueResponse;
import com.coffeemachine.entity.Cardapio;
import com.coffeemachine.entity.Estoque;
import com.coffeemachine.entity.MaquinaStatus;
import com.coffeemachine.entity.enums.EstadoMaquina;
import com.coffeemachine.entity.enums.ItemEstoque;
import com.coffeemachine.exception.BusinessException;
import com.coffeemachine.exception.CapacidadeExcedidaException;
import com.coffeemachine.exception.ConflitoOperacaoException;
import com.coffeemachine.repository.EstoqueRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EstoqueServiceTest {

    @Mock
    private EstoqueRepository estoqueRepository;

    @Mock
    private MaquinaService maquinaService;

    @InjectMocks
    private EstoqueService estoqueService;

    @Test
    void deveSinalizarNivelBaixoApenasQuandoAbaixoDoLimiar() {
        Estoque abaixo = Estoque.builder().id(1L).item("AGUA").quantidadeAtual(99).capacidadeMaxima(2000).limiar(100).build();
        Estoque noLimiar = Estoque.builder().id(2L).item("CAFE").quantidadeAtual(100).capacidadeMaxima(500).limiar(100).build();
        Estoque acima = Estoque.builder().id(3L).item("COPOS").quantidadeAtual(150).capacidadeMaxima(200).limiar(20).build();

        when(estoqueRepository.findAll()).thenReturn(List.of(abaixo, noLimiar, acima));

        EstoqueResponse response = estoqueService.consultarEstoque();

        assertEquals(3, response.getReservatorios().size());
        assertTrue(response.getReservatorios().get(0).getNivelBaixo());
        assertFalse(response.getReservatorios().get(1).getNivelBaixo());
        assertFalse(response.getReservatorios().get(2).getNivelBaixo());
    }

    @Test
    void deveReabastecerAteOTetoQuandoEmManutencao() {
        MaquinaStatus maquina = MaquinaStatus.builder().id(1L).estado(EstadoMaquina.MANUTENCAO).build();
        Estoque agua = Estoque.builder().id(1L).item("AGUA").quantidadeAtual(1500).capacidadeMaxima(2000).limiar(200).build();

        when(maquinaService.obterEstadoAtualizado()).thenReturn(maquina);
        when(estoqueRepository.findByItem("AGUA")).thenReturn(Optional.of(agua));
        when(estoqueRepository.save(any(Estoque.class))).thenAnswer(inv -> inv.getArgument(0));

        EstoqueItemResponse response = estoqueService.reabastecer(
                ReabastecerRequest.builder().item(ItemEstoque.AGUA).quantidade(500).build()
        );

        assertEquals(2000, response.getAtual());
        verify(estoqueRepository).save(agua);
    }

    @Test
    void deveBloquearReabastecimentoForaDeManutencao() {
        MaquinaStatus maquina = MaquinaStatus.builder().id(1L).estado(EstadoMaquina.PRONTA).build();
        when(maquinaService.obterEstadoAtualizado()).thenReturn(maquina);

        ReabastecerRequest request = ReabastecerRequest.builder().item(ItemEstoque.AGUA).quantidade(100).build();

        assertThrows(ConflitoOperacaoException.class, () -> estoqueService.reabastecer(request));
    }

    @Test
    void deveBloquearReabastecimentoAcimaDaCapacidadeMaxima() {
        MaquinaStatus maquina = MaquinaStatus.builder().id(1L).estado(EstadoMaquina.MANUTENCAO).build();
        Estoque agua = Estoque.builder().id(1L).item("AGUA").quantidadeAtual(1800).capacidadeMaxima(2000).limiar(200).build();

        when(maquinaService.obterEstadoAtualizado()).thenReturn(maquina);
        when(estoqueRepository.findByItem("AGUA")).thenReturn(Optional.of(agua));

        ReabastecerRequest request = ReabastecerRequest.builder().item(ItemEstoque.AGUA).quantidade(201).build();

        assertThrows(CapacidadeExcedidaException.class, () -> estoqueService.reabastecer(request));
    }

    @Test
    void deveRejeitarReabastecimentoComQuantidadeNaoPositiva() {
        MaquinaStatus maquina = MaquinaStatus.builder().id(1L).estado(EstadoMaquina.MANUTENCAO).build();
        when(maquinaService.obterEstadoAtualizado()).thenReturn(maquina);

        ReabastecerRequest request = ReabastecerRequest.builder().item(ItemEstoque.AGUA).quantidade(0).build();

        assertThrows(BusinessException.class, () -> estoqueService.reabastecer(request));
    }

    @Test
    void deveConsumirIngredientesMaisAcucarEUmCopo() {
        Cardapio cardapio = Cardapio.builder()
                .quantidadeAgua(50)
                .quantidadeCafe(10)
                .quantidadeLeite(0)
                .quantidadeChocolate(0)
                .build();

        Estoque agua = Estoque.builder().item("AGUA").quantidadeAtual(100).build();
        Estoque cafe = Estoque.builder().item("CAFE").quantidadeAtual(50).build();
        Estoque acucar = Estoque.builder().item("ACUCAR").quantidadeAtual(30).build();
        Estoque copos = Estoque.builder().item("COPOS").quantidadeAtual(10).build();

        when(estoqueRepository.findAll()).thenReturn(List.of(agua, cafe, acucar, copos));

        estoqueService.consumirIngredientes(cardapio, 3);

        assertEquals(50, agua.getQuantidadeAtual());
        assertEquals(40, cafe.getQuantidadeAtual());
        assertEquals(15, acucar.getQuantidadeAtual());
        assertEquals(9, copos.getQuantidadeAtual());
        verify(estoqueRepository).saveAll(any());
    }
}
