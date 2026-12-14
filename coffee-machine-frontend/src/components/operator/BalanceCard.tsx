import { FormEvent, useState } from 'react';
import { ApiError } from '../../services/api';
import { maquinaService } from '../../services/maquinaService';
import type { StatusMaquinaResponse } from '../../types/api';

interface BalanceCardProps {
  status: StatusMaquinaResponse | null;
  isLoading: boolean;
  error: string | null;
  onBalanceUpdated: (newBalance: number) => void;
}

const ACCEPTED_VALUES = [0.5, 1, 2, 5, 10, 20];

function formatPrice(value: number): string {
  return value.toLocaleString('pt-BR', { style: 'currency', currency: 'BRL' });
}

/**
 * Card 3: Current machine credit (GET /status) and balance addition (POST /credito).
 */
export function BalanceCard({
  status,
  isLoading,
  error,
  onBalanceUpdated,
}: BalanceCardProps) {
  const [amountInput, setAmountInput] = useState('5.00');
  const [isSubmitting, setIsSubmitting] = useState(false);
  const [feedback, setFeedback] = useState<{ type: 'success' | 'error'; text: string } | null>(
    null
  );

  const handleSubmit = async (e: FormEvent) => {
    e.preventDefault();
    if (isSubmitting) return;

    const parsed = Number(amountInput.replace(',', '.'));
    if (!Number.isFinite(parsed) || parsed <= 0) {
      setFeedback({ type: 'error', text: 'Informe um valor positivo válido.' });
      return;
    }

    setFeedback(null);
    setIsSubmitting(true);
    try {
      const res = await maquinaService.inserirCredito(parsed);
      onBalanceUpdated(res.credito);
      setFeedback({
        type: 'success',
        text: `Saldo atualizado para ${formatPrice(res.credito)}.`,
      });
    } catch (err) {
      setFeedback({
        type: 'error',
        text: err instanceof ApiError ? err.message : 'Falha ao adicionar saldo.',
      });
    } finally {
      setIsSubmitting(false);
    }
  };

  return (
    <section className="op-card" aria-label="Saldo atual">
      <div className="op-card-head">
        <div>
          <div className="op-card-title-row">
            <svg width="15" height="15" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2">
              <rect x="2" y="6" width="20" height="12" rx="2" />
              <circle cx="12" cy="12" r="2" />
            </svg>
            <h3 className="op-card-title">Saldo atual</h3>
          </div>
          <p className="op-endpoint">GET /status · POST /credito</p>
        </div>
      </div>

      {isLoading && <p className="op-msg-info">Consultando saldo...</p>}
      {!isLoading && error && <div className="op-msg-error">{error}</div>}

      {!isLoading && !error && status && (
        <>
          <div className="op-balance-highlight">{formatPrice(status.creditoAtual)}</div>

          <form className="op-form" onSubmit={handleSubmit}>
            <div className="op-chips-row" aria-label="Valores aceitos pelo backend">
              {ACCEPTED_VALUES.map((val) => (
                <button
                  key={val}
                  type="button"
                  className="op-chip"
                  onClick={() => setAmountInput(val.toFixed(2))}
                >
                  +{formatPrice(val)}
                </button>
              ))}
            </div>

            <div className="op-inline-row">
              <input
                type="number"
                step="0.50"
                min="0.50"
                className="op-input"
                aria-label="Valor a adicionar em reais"
                value={amountInput}
                onChange={(e) => setAmountInput(e.target.value)}
                disabled={isSubmitting}
              />
              <button
                type="submit"
                className="op-btn-primary"
                disabled={isSubmitting}
                style={{ whiteSpace: 'nowrap' }}
              >
                {isSubmitting ? 'Enviando...' : 'Adicionar saldo'}
              </button>
            </div>
          </form>

          {feedback && (
            <div className={feedback.type === 'success' ? 'op-msg-success' : 'op-msg-error'}>
              {feedback.text}
            </div>
          )}
        </>
      )}
    </section>
  );
}
