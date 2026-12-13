package com.coffeemachine.service;

import com.coffeemachine.dto.request.PedidoRequest;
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
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class PedidoService {

    private static final int ACUCAR_MIN = 0;
    private static final int ACUCAR_MAX = 3;

    private final PedidoRepository pedidoRepository;
    private final CardapioRepository cardapioRepository;
    private final MaquinaService maquinaService;
    private final EstoqueService estoqueService;
    private final CardapioService cardapioService;

    @Transactional
    public PedidoResponse criarPedido(PedidoRequest request) {
        MaquinaStatus maquina = maquinaService.obterEstadoAtualizado();

        if (request == null || request.getCardapioId() == null) {
            throw new BusinessException("O ID da bebida no cardápio é obrigatório.");
        }

        Cardapio cardapio = cardapioRepository.findById(request.getCardapioId())
                .orElseThrow(() -> new RecursoNaoEncontradoException(
                        "Bebida não encontrada no cardápio."
                ));

        if (request.getAcucar() == null
                || request.getAcucar() < ACUCAR_MIN
                || request.getAcucar() > ACUCAR_MAX) {
            throw new BusinessException("A quantidade de açúcar deve estar entre 0 e 3 porções.");
        }

        if (maquina.getEstado() == EstadoMaquina.MANUTENCAO
                || maquina.getEstado() == EstadoMaquina.AGUARDANDO_LIMPEZA) {
            throw new MaquinaIndisponivelException(
                    "Máquina indisponível para novos pedidos. Estado atual: " + maquina.getEstado()
            );
        }

        if (maquina.getEstado() == EstadoMaquina.PREPARANDO) {
            throw new ConflitoOperacaoException("Já existe um pedido em preparo na máquina.");
        }

        BigDecimal preco = cardapio.getPreco().setScale(2, RoundingMode.HALF_UP);
        if (maquina.getCreditoAtual().compareTo(preco) < 0) {
            throw new CreditoInsuficienteException("Crédito insuficiente para realizar o pedido.");
        }

        if (!estoqueService.temIngredientesSuficientes(cardapio, request.getAcucar())) {
            throw new ConflitoOperacaoException(
                    "Estoque insuficiente para preparar a bebida selecionada."
            );
        }

        maquina.debitarCredito(preco);
        estoqueService.consumirIngredientes(cardapio, request.getAcucar());

        LocalDateTime agora = LocalDateTime.now();
        LocalDateTime previsaoTermino = agora.plusSeconds(cardapio.getTempoPreparo());

        Pedido pedido = Pedido.builder()
                .cardapio(cardapio)
                .porcoesAcucar(request.getAcucar())
                .valorCobrado(preco)
                .status(StatusPedido.EM_PREPARO)
                .criadoEm(agora)
                .previsaoTermino(previsaoTermino)
                .build();

        pedido = pedidoRepository.save(pedido);

        maquina.setEstado(EstadoMaquina.PREPARANDO);
        maquina.setPedidoAtualId(pedido.getId());
        maquina = maquinaService.salvar(maquina);

        return toResponse(pedido, maquina.getCreditoAtual());
    }

    @Transactional
    public PedidoResponse consultarPedido(Long id) {
        MaquinaStatus maquina = maquinaService.obterEstadoAtualizado();

        Pedido pedido = pedidoRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Pedido não encontrado."));

        return toResponse(pedido, maquina.getCreditoAtual());
    }

    @Transactional
    public PedidoResponse cancelarPedido(Long id) {
        MaquinaStatus maquina = maquinaService.obterEstadoAtualizado();

        Pedido pedido = pedidoRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Pedido não encontrado."));

        if (pedido.getStatus() != StatusPedido.EM_PREPARO) {
            throw new ConflitoOperacaoException(
                    "Apenas pedidos em preparo podem ser cancelados. Status atual: " + pedido.getStatus()
            );
        }

        pedido.cancelar();
        pedido = pedidoRepository.save(pedido);

        BigDecimal creditoEstornado = maquina.getCreditoAtual()
                .add(pedido.getValorCobrado())
                .setScale(2, RoundingMode.HALF_UP);
        maquina.setCreditoAtual(creditoEstornado);
        maquina.setEstado(EstadoMaquina.PRONTA);
        maquina.setPedidoAtualId(null);
        maquina = maquinaService.salvar(maquina);

        return toResponse(pedido, maquina.getCreditoAtual());
    }

    private PedidoResponse toResponse(Pedido pedido, BigDecimal creditoRestante) {
        return PedidoResponse.builder()
                .id(pedido.getId())
                .cardapio(cardapioService.toResponse(pedido.getCardapio()))
                .acucar(pedido.getPorcoesAcucar())
                .status(pedido.getStatus())
                .preco(pedido.getValorCobrado().setScale(2, RoundingMode.HALF_UP))
                .creditoRestante(creditoRestante.setScale(2, RoundingMode.HALF_UP))
                .previsaoTermino(pedido.getPrevisaoTermino())
                .build();
    }
}
