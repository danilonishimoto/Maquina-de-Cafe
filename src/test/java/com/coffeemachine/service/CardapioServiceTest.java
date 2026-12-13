package com.coffeemachine.service;

import com.coffeemachine.dto.request.AtualizarPrecoRequest;
import com.coffeemachine.dto.response.CardapioResponse;
import com.coffeemachine.entity.Cardapio;
import com.coffeemachine.exception.BusinessException;
import com.coffeemachine.exception.RecursoNaoEncontradoException;
import com.coffeemachine.repository.CardapioRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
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
class CardapioServiceTest {

    @Mock
    private CardapioRepository cardapioRepository;

    @Mock
    private EstoqueService estoqueService;

    @InjectMocks
    private CardapioService cardapioService;

    @Test
    void deveListarCardapioComDisponibilidadeConformeEstoque() {
        Cardapio expresso = Cardapio.builder().id(1L).bebida("Expresso").preco(new BigDecimal("4.50")).tempoPreparo(15).build();
        Cardapio capuccino = Cardapio.builder().id(2L).bebida("Capuccino").preco(new BigDecimal("6.00")).tempoPreparo(25).build();

        when(cardapioRepository.findAllByOrderByIdAsc()).thenReturn(List.of(expresso, capuccino));
        when(estoqueService.temIngredientesSuficientes(expresso, 0)).thenReturn(true);
        when(estoqueService.temIngredientesSuficientes(capuccino, 0)).thenReturn(false);

        List<CardapioResponse> lista = cardapioService.listarCardapio();

        assertEquals(2, lista.size());
        assertTrue(lista.get(0).getDisponivel());
        assertFalse(lista.get(1).getDisponivel());
    }

    @Test
    void deveAtualizarPrecoValido() {
        Cardapio expresso = Cardapio.builder().id(1L).bebida("Expresso").preco(new BigDecimal("4.50")).tempoPreparo(15).build();

        when(cardapioRepository.findById(1L)).thenReturn(Optional.of(expresso));
        when(cardapioRepository.save(any(Cardapio.class))).thenAnswer(inv -> inv.getArgument(0));
        when(estoqueService.temIngredientesSuficientes(expresso, 0)).thenReturn(true);

        CardapioResponse response = cardapioService.atualizarPreco(
                1L, AtualizarPrecoRequest.builder().novoPreco(new BigDecimal("5.50")).build()
        );

        assertEquals(new BigDecimal("5.50"), response.getPreco());
        verify(cardapioRepository).save(expresso);
    }

    @ParameterizedTest
    @ValueSource(strings = {"0.00", "-1.50"})
    void deveRejeitarAtualizacaoDePrecoMenorOuIgualAZero(String precoStr) {
        AtualizarPrecoRequest request = AtualizarPrecoRequest.builder()
                .novoPreco(new BigDecimal(precoStr))
                .build();

        assertThrows(BusinessException.class, () -> cardapioService.atualizarPreco(1L, request));
    }

    @Test
    void deveLancar404AoAtualizarPrecoDeBebidaInexistente() {
        when(cardapioRepository.findById(99L)).thenReturn(Optional.empty());

        AtualizarPrecoRequest request = AtualizarPrecoRequest.builder()
                .novoPreco(new BigDecimal("5.00"))
                .build();

        assertThrows(RecursoNaoEncontradoException.class, () -> cardapioService.atualizarPreco(99L, request));
    }
}
