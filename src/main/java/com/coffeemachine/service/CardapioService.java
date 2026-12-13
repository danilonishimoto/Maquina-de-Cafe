package com.coffeemachine.service;

import com.coffeemachine.dto.request.AtualizarPrecoRequest;
import com.coffeemachine.dto.response.CardapioResponse;
import com.coffeemachine.entity.Cardapio;
import com.coffeemachine.exception.BusinessException;
import com.coffeemachine.exception.RecursoNaoEncontradoException;
import com.coffeemachine.repository.CardapioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

@Service
@RequiredArgsConstructor
public class CardapioService {

    private final CardapioRepository cardapioRepository;
    private final EstoqueService estoqueService;

    @Transactional(readOnly = true)
    public List<CardapioResponse> listarCardapio() {
        return cardapioRepository.findAllByOrderByIdAsc().stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public CardapioResponse atualizarPreco(Long id, AtualizarPrecoRequest request) {
        if (request == null || request.getNovoPreco() == null
                || request.getNovoPreco().compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessException("O novo preço deve ser maior que zero.");
        }

        Cardapio cardapio = cardapioRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException(
                        "Bebida não encontrada no cardápio."
                ));

        BigDecimal novoPreco = request.getNovoPreco().setScale(2, RoundingMode.HALF_UP);
        cardapio.atualizaPreco(novoPreco);
        cardapio = cardapioRepository.save(cardapio);

        return toResponse(cardapio);
    }

    public CardapioResponse toResponse(Cardapio cardapio) {
        boolean disponivel = estoqueService.temIngredientesSuficientes(cardapio, 0);
        return CardapioResponse.builder()
                .id(cardapio.getId())
                .nome(cardapio.getBebida())
                .preco(cardapio.getPreco().setScale(2, RoundingMode.HALF_UP))
                .tempoPreparoSegundos(cardapio.getTempoPreparo())
                .disponivel(disponivel)
                .build();
    }
}
