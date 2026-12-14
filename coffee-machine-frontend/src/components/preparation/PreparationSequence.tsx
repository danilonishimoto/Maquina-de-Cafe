import type { PreparationState } from '../../services/preparation/PreparationController';
import { BeverageIllustration } from '../TouchscreenAssets';

interface PreparationSequenceProps {
  preparation: PreparationState;
}

/**
 * Discreet DOM status overlay shown during the 3D preparation sequence
 * and a centered minimalist confirmation card upon backend CONCLUIDO.
 */
export function PreparationSequence({ preparation }: PreparationSequenceProps) {
  const { phase, pedido, error } = preparation;
  if (phase === 'idle' || !pedido) return null;

  if (phase === 'completed') {
    return (
      <div className="prep-ready-overlay" role="status" aria-live="polite">
        <article className="prep-ready-card">
          <div className="prep-ready-header">
            <span className="prep-ready-check" aria-hidden="true">
              <svg
                viewBox="0 0 16 16"
                fill="none"
                stroke="currentColor"
                strokeWidth="2"
                strokeLinecap="round"
                strokeLinejoin="round"
              >
                <path d="M3.5 8.5 6.5 11.5 12.5 4.5" />
              </svg>
            </span>
            <h2 className="prep-ready-title">Seu pedido está pronto!</h2>
          </div>

          <div className="prep-ready-media">
            <BeverageIllustration nome={pedido.cardapio.nome} />
          </div>

          <p className="prep-ready-beverage">{pedido.cardapio.nome}</p>
        </article>
      </div>
    );
  }

  return (
    <div className="prep-banner" role="status" aria-live="polite">
      <span className="prep-dot" aria-hidden="true" />
      <div className="prep-text">
        <strong>
          {phase === 'grinding'
            ? `Moendo grãos · ${pedido.cardapio.nome}`
            : phase === 'pouring'
              ? `Extraindo ${pedido.cardapio.nome}...`
              : `Iniciando preparo · ${pedido.cardapio.nome}`}
        </strong>
        <span className="prep-meta">
          Pedido #{pedido.id}
          {error ? ` · ${error}` : ''}
        </span>
      </div>
    </div>
  );
}
