import { useState } from 'react';
import type { RelatorioResponse } from '../../types/api';

interface RecentOrdersCardProps {
  relatorio: RelatorioResponse | null;
  isLoading: boolean;
  error: string | null;
}

function formatPrice(value: number): string {
  return value.toLocaleString('pt-BR', { style: 'currency', currency: 'BRL' });
}

/**
 * Card 1: Consolidated sales report from GET /operador/relatorio.
 */
export function RecentOrdersCard({ relatorio, isLoading, error }: RecentOrdersCardProps) {
  const [showAll, setShowAll] = useState(false);
  const items = relatorio?.vendasPorBebida ?? [];
  const visibleItems = showAll ? items : items.slice(0, 3);

  return (
    <section className="op-card" aria-label="Últimos pedidos">
      <div className="op-card-head">
        <div>
          <div className="op-card-title-row">
            <svg width="15" height="15" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2">
              <path d="M9 5H7a2 2 0 0 0-2 2v12a2 2 0 0 0 2 2h10a2 2 0 0 0 2-2V7a2 2 0 0 0-2-2h-2" />
              <rect x="9" y="3" width="6" height="4" rx="1" />
              <path d="M9 12h6M9 16h4" />
            </svg>
            <h3 className="op-card-title">Últimos pedidos</h3>
          </div>
          <p className="op-endpoint">GET /operador/relatorio</p>
        </div>
      </div>

      {isLoading && <p className="op-msg-info">Carregando relatório...</p>}
      {!isLoading && error && <div className="op-msg-error">{error}</div>}

      {!isLoading && !error && relatorio && (
        <>
          <div className="op-kpi-row">
            <div className="op-kpi-box">
              <span className="op-kpi-label">Vendidos (30d)</span>
              <span className="op-kpi-value">{relatorio.quantidadeTotalVendida}</span>
            </div>
            <div className="op-kpi-box">
              <span className="op-kpi-label">Faturamento</span>
              <span className="op-kpi-value">{formatPrice(relatorio.faturamentoTotal)}</span>
            </div>
          </div>

          {items.length === 0 ? (
            <p className="op-msg-info">Nenhuma venda registrada no período.</p>
          ) : (
            <>
              <div className="op-list">
                {visibleItems.map((item) => (
                  <div key={item.cardapioId} className="op-list-item">
                    <div className="op-list-item-main">
                      <span className="op-list-item-title">{item.bebida}</span>
                      <span className="op-list-item-sub">
                        {item.quantidadeVendida}{' '}
                        {item.quantidadeVendida === 1 ? 'pedido concluído' : 'pedidos concluídos'}
                      </span>
                    </div>
                    <span className="op-list-item-val">{formatPrice(item.faturamento)}</span>
                  </div>
                ))}
              </div>
              {items.length > 3 && (
                <button
                  type="button"
                  className="op-btn-secondary"
                  onClick={() => setShowAll((prev) => !prev)}
                >
                  {showAll ? 'Mostrar menos' : `Ver todos (${items.length})`}
                </button>
              )}
            </>
          )}

          <p className="op-msg-info" style={{ fontSize: '0.6875rem' }}>
            Nota: /operador/relatorio retorna vendas consolidadas por bebida no período.
          </p>
        </>
      )}
    </section>
  );
}
