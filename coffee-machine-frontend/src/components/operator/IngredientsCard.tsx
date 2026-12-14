import type { EstoqueItemResponse, EstoqueResponse, ItemEstoque } from '../../types/api';

interface IngredientsCardProps {
  estoque: EstoqueResponse | null;
  isLoading: boolean;
  error: string | null;
}

const ITEM_LABELS: Record<ItemEstoque, string> = {
  AGUA: 'Água',
  CAFE: 'Café em grãos',
  LEITE: 'Leite',
  CHOCOLATE: 'Chocolate em pó',
  ACUCAR: 'Açúcar',
  COPOS: 'Copos',
};

function getLevelVariant(item: EstoqueItemResponse): {
  cls: 'is-ok' | 'is-low' | 'is-critical';
  label: string;
} {
  if (item.atual <= 0) {
    return { cls: 'is-critical', label: 'Crítico' };
  }
  if (item.nivelBaixo) {
    return { cls: 'is-low', label: 'Baixo' };
  }
  return { cls: 'is-ok', label: 'Adequado' };
}

/**
 * Card 2: Real-time ingredient stock levels from GET /operador/estoque.
 */
export function IngredientsCard({ estoque, isLoading, error }: IngredientsCardProps) {
  const reservatorios = estoque?.reservatorios ?? [];

  return (
    <section className="op-card" aria-label="Níveis dos ingredientes">
      <div className="op-card-head">
        <div>
          <div className="op-card-title-row">
            <svg width="15" height="15" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2">
              <path d="M12 2.69l5.66 5.66a8 8 0 1 1-11.31 0z" />
            </svg>
            <h3 className="op-card-title">Níveis dos ingredientes</h3>
          </div>
          <p className="op-endpoint">GET /operador/estoque</p>
        </div>
      </div>

      {isLoading && <p className="op-msg-info">Carregando estoque...</p>}
      {!isLoading && error && <div className="op-msg-error">{error}</div>}
      {!isLoading && !error && reservatorios.length === 0 && (
        <p className="op-msg-info">Nenhum reservatório retornado.</p>
      )}

      {!isLoading && !error && reservatorios.length > 0 && (
        <div className="op-stock-list">
          {reservatorios.map((item) => {
            const pct =
              item.capacidade > 0
                ? Math.min(100, Math.max(0, (item.atual / item.capacidade) * 100))
                : 0;
            const variant = getLevelVariant(item);

            return (
              <div key={item.item} className="op-stock-item">
                <div className="op-stock-row">
                  <span className="op-stock-name">{ITEM_LABELS[item.item] ?? item.item}</span>
                  <div className="op-stock-meta">
                    <span>
                      {item.atual} / {item.capacidade}
                    </span>
                    <span className={`op-stock-tag ${variant.cls}`}>{variant.label}</span>
                  </div>
                </div>
                <div className="op-progress-track" aria-hidden="true">
                  <div
                    className={`op-progress-fill ${variant.cls}`}
                    style={{ width: `${pct}%` }}
                  />
                </div>
              </div>
            );
          })}
        </div>
      )}
    </section>
  );
}
