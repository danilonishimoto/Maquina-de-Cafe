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
import com.coffeemachine.exception.RecursoNaoEncontradoException;
import com.coffeemachine.repository.EstoqueRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class EstoqueService {

    private static final int GRAMAS_POR_PORCAO_ACUCAR = 5;
    private static final int COPOS_POR_PEDIDO = 1;

    private final EstoqueRepository estoqueRepository;
    private final MaquinaService maquinaService;

    @Transactional(readOnly = true)
    public EstoqueResponse consultarEstoque() {
        List<EstoqueItemResponse> itens = estoqueRepository.findAll().stream()
                .sorted(Comparator.comparing(Estoque::getId))
                .map(this::toItemResponse)
                .toList();

        return EstoqueResponse.builder()
                .reservatorios(itens)
                .build();
    }

    @Transactional(readOnly = true)
    public boolean temIngredientesSuficientes(Cardapio cardapio, int porcoesAcucar) {
        Map<ItemEstoque, Integer> necessarios = calcularQuantidadesNecessarias(cardapio, porcoesAcucar);
        Map<ItemEstoque, Estoque> reservatorios = carregarMapaReservatorios();

        for (Map.Entry<ItemEstoque, Integer> entry : necessarios.entrySet()) {
            int qtdNecessaria = entry.getValue();
            if (qtdNecessaria <= 0) {
                continue;
            }
            Estoque estoque = reservatorios.get(entry.getKey());
            if (estoque == null || !estoque.temQuantidadeSuficiente(qtdNecessaria)) {
                return false;
            }
        }
        return true;
    }

    @Transactional
    public void consumirIngredientes(Cardapio cardapio, int porcoesAcucar) {
        Map<ItemEstoque, Integer> necessarios = calcularQuantidadesNecessarias(cardapio, porcoesAcucar);
        Map<ItemEstoque, Estoque> reservatorios = carregarMapaReservatorios();

        for (Map.Entry<ItemEstoque, Integer> entry : necessarios.entrySet()) {
            int qtdNecessaria = entry.getValue();
            if (qtdNecessaria <= 0) {
                continue;
            }
            Estoque estoque = reservatorios.get(entry.getKey());
            if (estoque == null || !estoque.temQuantidadeSuficiente(qtdNecessaria)) {
                throw new ConflitoOperacaoException(
                        "Estoque insuficiente para o item: " + entry.getKey().getNome()
                );
            }
            estoque.consumir(qtdNecessaria);
        }

        estoqueRepository.saveAll(reservatorios.values());
    }

    @Transactional
    public EstoqueItemResponse reabastecer(ReabastecerRequest request) {
        MaquinaStatus maquina = maquinaService.obterEstadoAtualizado();
        if (maquina.getEstado() != EstadoMaquina.MANUTENCAO) {
            throw new ConflitoOperacaoException(
                    "O reabastecimento só é permitido com a máquina em MANUTENCAO."
            );
        }

        if (request == null || request.getItem() == null) {
            throw new BusinessException("O item de estoque é obrigatório.");
        }

        if (request.getQuantidade() == null || request.getQuantidade() <= 0) {
            throw new BusinessException("A quantidade para reabastecimento deve ser maior que zero.");
        }

        Estoque estoque = estoqueRepository.findByItem(request.getItem().name())
                .orElseThrow(() -> new RecursoNaoEncontradoException(
                        "Reservatório não encontrado: " + request.getItem().getNome()
                ));

        if (estoque.getQuantidadeAtual() + request.getQuantidade() > estoque.getCapacidadeMaxima()) {
            throw new CapacidadeExcedidaException(
                    "Reabastecimento ultrapassa a capacidade máxima do reservatório."
            );
        }

        estoque.reabastecer(request.getQuantidade());
        estoque = estoqueRepository.save(estoque);

        return toItemResponse(estoque);
    }

    private Map<ItemEstoque, Integer> calcularQuantidadesNecessarias(Cardapio cardapio, int porcoesAcucar) {
        Map<ItemEstoque, Integer> mapa = new EnumMap<>(ItemEstoque.class);
        mapa.put(ItemEstoque.AGUA, valorOuZero(cardapio.getQuantidadeAgua()));
        mapa.put(ItemEstoque.CAFE, valorOuZero(cardapio.getQuantidadeCafe()));
        mapa.put(ItemEstoque.LEITE, valorOuZero(cardapio.getQuantidadeLeite()));
        mapa.put(ItemEstoque.CHOCOLATE, valorOuZero(cardapio.getQuantidadeChocolate()));
        mapa.put(ItemEstoque.ACUCAR, porcoesAcucar * GRAMAS_POR_PORCAO_ACUCAR);
        mapa.put(ItemEstoque.COPOS, COPOS_POR_PEDIDO);
        return mapa;
    }

    private Map<ItemEstoque, Estoque> carregarMapaReservatorios() {
        Map<ItemEstoque, Estoque> mapa = new EnumMap<>(ItemEstoque.class);
        for (Estoque estoque : estoqueRepository.findAll()) {
            mapa.put(ItemEstoque.valueOf(estoque.getItem()), estoque);
        }
        return mapa;
    }

    private int valorOuZero(Integer valor) {
        return valor == null ? 0 : valor;
    }

    private EstoqueItemResponse toItemResponse(Estoque estoque) {
        return EstoqueItemResponse.builder()
                .item(ItemEstoque.valueOf(estoque.getItem()))
                .atual(estoque.getQuantidadeAtual())
                .capacidade(estoque.getCapacidadeMaxima())
                .nivelBaixo(estoque.isNivelBaixo())
                .build();
    }
}
