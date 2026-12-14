import { FormEvent, useState } from 'react';
import { ApiError } from '../../services/api';
import { operadorService } from '../../services/operadorService';
import type { CardapioResponse } from '../../types/api';

interface MenuPricingCardProps {
  token: string;
  produtos: CardapioResponse[];
  isLoading: boolean;
  error: string | null;
  onPriceUpdated: (updated: CardapioResponse) => void;
  onUnauthorized: () => void;
}

function formatPrice(value: number): string {
  return value.toLocaleString('pt-BR', { style: 'currency', currency: 'BRL' });
}

/**
 * Operator card for managing beverage prices via PUT /operador/produtos/{id}/preco.
 */
export function MenuPricingCard({
  token,
  produtos,
  isLoading,
  error,
  onPriceUpdated,
  onUnauthorized,
}: MenuPricingCardProps) {
  const [editingId, setEditingId] = useState<number | null>(null);
  const [priceInput, setPriceInput] = useState('');
  const [pendingPrice, setPendingPrice] = useState<number | null>(null);
  const [isSubmitting, setIsSubmitting] = useState(false);
  const [feedback, setFeedback] = useState<{ type: 'success' | 'error'; text: string } | null>(
    null
  );

  const editingProduct = produtos.find((p) => p.id === editingId) ?? null;

  const startEditing = (product: CardapioResponse) => {
    setFeedback(null);
    setPendingPrice(null);
    setEditingId(product.id);
    setPriceInput(product.preco.toFixed(2));
  };

  const cancelEditing = () => {
    if (isSubmitting) return;
    setEditingId(null);
    setPriceInput('');
    setPendingPrice(null);
  };

  const handleRequestConfirmation = (e: FormEvent) => {
    e.preventDefault();
    if (!editingProduct || isSubmitting) return;

    const normalized = priceInput.trim().replace(',', '.');
    const parsed = Number(normalized);
    if (!normalized || !Number.isFinite(parsed) || parsed <= 0) {
      setFeedback({
        type: 'error',
        text: 'Informe um preço válido maior que zero (ex: 5.50).',
      });
      return;
    }

    const rounded = Math.round(parsed * 100) / 100;
    if (rounded <= 0) {
      setFeedback({
        type: 'error',
        text: 'O novo preço deve ser maior que zero.',
      });
      return;
    }

    setFeedback(null);
    setPendingPrice(rounded);
  };

  const handleConfirmUpdate = async () => {
    if (!editingProduct || pendingPrice === null || isSubmitting) return;

    setFeedback(null);
    setIsSubmitting(true);
    try {
      const updated = await operadorService.atualizarPreco(token, editingProduct.id, {
        novoPreco: pendingPrice,
      });
      onPriceUpdated(updated);
      setEditingId(null);
      setPriceInput('');
      setPendingPrice(null);
      setFeedback({
        type: 'success',
        text: `Preço de ${updated.nome} atualizado para ${formatPrice(updated.preco)}.`,
      });
    } catch (err) {
      if (err instanceof ApiError && err.status === 401) {
        onUnauthorized();
        return;
      }
      setFeedback({
        type: 'error',
        text: err instanceof ApiError ? err.message : 'Falha ao atualizar o preço da bebida.',
      });
    } finally {
      setIsSubmitting(false);
    }
  };

  return (
    <section className="op-card" aria-label="Preços do cardápio">
      <div className="op-card-head">
        <div>
          <div className="op-card-title-row">
            <svg width="15" height="15" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2">
              <path d="M12 2v20M17 5H9.5a3.5 3.5 0 0 0 0 7h5a3.5 3.5 0 0 1 0 7H6" />
            </svg>
            <h3 className="op-card-title">Preços do cardápio</h3>
          </div>
          <p className="op-endpoint">GET /produtos · PUT /operador/produtos/&#123;id&#125;/preco</p>
        </div>
      </div>

      {isLoading && <p className="op-msg-info">Carregando cardápio...</p>}
      {!isLoading && error && <div className="op-msg-error">{error}</div>}

      {!isLoading && !error && produtos.length === 0 && (
        <p className="op-msg-info">Nenhuma bebida cadastrada no cardápio.</p>
      )}

      {!isLoading && !error && produtos.length > 0 && (
        <div className="op-list">
          {produtos.map((bev) => {
            const isEditing = editingId === bev.id;
            return (
              <div key={bev.id} className="op-price-item">
                <div className="op-list-item">
                  <div className="op-list-item-main">
                    <span className="op-list-item-title">{bev.nome}</span>
                    <span className="op-list-item-sub">Atual: {formatPrice(bev.preco)}</span>
                  </div>
                  {!isEditing && (
                    <button
                      type="button"
                      className="op-btn-secondary"
                      disabled={isSubmitting}
                      onClick={() => startEditing(bev)}
                    >
                      Editar
                    </button>
                  )}
                </div>

                {isEditing && pendingPrice === null && (
                  <form className="op-price-edit-box" onSubmit={handleRequestConfirmation}>
                    <label className="op-label" htmlFor={`op-price-input-${bev.id}`}>
                      Novo preço (R$)
                    </label>
                    <div className="op-inline-row">
                      <input
                        id={`op-price-input-${bev.id}`}
                        type="number"
                        step="0.01"
                        min="0.01"
                        className="op-input"
                        value={priceInput}
                        onChange={(e) => setPriceInput(e.target.value)}
                        disabled={isSubmitting}
                        required
                      />
                      <button
                        type="submit"
                        className="op-btn-primary"
                        disabled={isSubmitting}
                      >
                        Salvar
                      </button>
                      <button
                        type="button"
                        className="op-btn-secondary"
                        disabled={isSubmitting}
                        onClick={cancelEditing}
                      >
                        Cancelar
                      </button>
                    </div>
                  </form>
                )}

                {isEditing && pendingPrice !== null && (
                  <div className="op-price-confirm" role="alertdialog" aria-label="Confirmar alteração de preço">
                    <p className="op-price-confirm-text">
                      Alterar <strong>{bev.nome}</strong> de {formatPrice(bev.preco)} para{' '}
                      <strong>{formatPrice(pendingPrice)}</strong>?
                    </p>
                    <div className="op-inline-row">
                      <button
                        type="button"
                        className="op-btn-primary"
                        disabled={isSubmitting}
                        onClick={handleConfirmUpdate}
                      >
                        {isSubmitting ? 'Salvando...' : 'Confirmar'}
                      </button>
                      <button
                        type="button"
                        className="op-btn-secondary"
                        disabled={isSubmitting}
                        onClick={() => setPendingPrice(null)}
                      >
                        Voltar
                      </button>
                    </div>
                  </div>
                )}
              </div>
            );
          })}
        </div>
      )}

      {feedback && (
        <div className={feedback.type === 'success' ? 'op-msg-success' : 'op-msg-error'}>
          {feedback.text}
        </div>
      )}
    </section>
  );
}
