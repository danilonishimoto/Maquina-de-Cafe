import { FormEvent, useCallback, useEffect, useState } from 'react';
import { ApiError } from '../../services/api';
import { cardapioService } from '../../services/cardapioService';
import { maquinaService } from '../../services/maquinaService';
import { operadorService } from '../../services/operadorService';
import type {
  CardapioResponse,
  EstoqueResponse,
  RelatorioResponse,
  StatusMaquinaResponse,
} from '../../types/api';
import { RecentOrdersCard } from './RecentOrdersCard';
import { IngredientsCard } from './IngredientsCard';
import { BalanceCard } from './BalanceCard';
import { MenuPricingCard } from './MenuPricingCard';
import { OperatorActionsCard } from './OperatorActionsCard';

const TOKEN_STORAGE_KEY = 'coffee_machine_operator_token';

interface OperatorPanelProps {
  isOpen: boolean;
  onClose: () => void;
}

function toIsoLocalDateTime(date: Date): string {
  const pad = (n: number) => String(n).padStart(2, '0');
  return (
    `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}` +
    `T${pad(date.getHours())}:${pad(date.getMinutes())}:${pad(date.getSeconds())}`
  );
}

/**
 * Lateral administrative drawer ("Painel de Operação") with Bearer authentication
 * and the 4 operational cards integrated with Spring Boot.
 */
export function OperatorPanel({ isOpen, onClose }: OperatorPanelProps) {
  const [token, setToken] = useState<string | null>(() =>
    window.sessionStorage.getItem(TOKEN_STORAGE_KEY)
  );
  const [usuario, setUsuario] = useState('');
  const [senha, setSenha] = useState('');
  const [loginError, setLoginError] = useState<string | null>(null);
  const [isLoggingIn, setIsLoggingIn] = useState(false);

  const [status, setStatus] = useState<StatusMaquinaResponse | null>(null);
  const [estoque, setEstoque] = useState<EstoqueResponse | null>(null);
  const [relatorio, setRelatorio] = useState<RelatorioResponse | null>(null);
  const [produtos, setProdutos] = useState<CardapioResponse[]>([]);

  const [isLoading, setIsLoading] = useState(false);
  const [statusError, setStatusError] = useState<string | null>(null);
  const [estoqueError, setEstoqueError] = useState<string | null>(null);
  const [relatorioError, setRelatorioError] = useState<string | null>(null);
  const [produtosError, setProdutosError] = useState<string | null>(null);

  const handleLogout = useCallback(() => {
    window.sessionStorage.removeItem(TOKEN_STORAGE_KEY);
    setToken(null);
    setEstoque(null);
    setRelatorio(null);
    setProdutos([]);
  }, []);

  const refreshAll = useCallback(async () => {
    if (!token) return;

    setIsLoading(true);
    setStatusError(null);
    setEstoqueError(null);
    setRelatorioError(null);
    setProdutosError(null);

    const now = new Date();
    const thirtyDaysAgo = new Date(now.getTime() - 30 * 24 * 60 * 60 * 1000);

    const [statusRes, estoqueRes, relatorioRes, produtosRes] = await Promise.allSettled([
      maquinaService.consultarStatus(),
      operadorService.consultarEstoque(token),
      operadorService.gerarRelatorio(
        token,
        toIsoLocalDateTime(thirtyDaysAgo),
        toIsoLocalDateTime(now)
      ),
      cardapioService.listarProdutos(),
    ]);

    if (statusRes.status === 'fulfilled') {
      setStatus(statusRes.value);
    } else {
      const err = statusRes.reason;
      setStatusError(err instanceof ApiError ? err.message : 'Erro ao consultar status.');
    }

    const unauthorized =
      (estoqueRes.status === 'rejected' &&
        estoqueRes.reason instanceof ApiError &&
        estoqueRes.reason.status === 401) ||
      (relatorioRes.status === 'rejected' &&
        relatorioRes.reason instanceof ApiError &&
        relatorioRes.reason.status === 401);

    if (unauthorized) {
      handleLogout();
      setLoginError('Sessão expirada ou inválida. Autentique-se novamente.');
      setIsLoading(false);
      return;
    }

    if (estoqueRes.status === 'fulfilled') {
      setEstoque(estoqueRes.value);
    } else {
      const err = estoqueRes.reason;
      setEstoqueError(err instanceof ApiError ? err.message : 'Erro ao consultar estoque.');
    }

    if (relatorioRes.status === 'fulfilled') {
      setRelatorio(relatorioRes.value);
    } else {
      const err = relatorioRes.reason;
      setRelatorioError(err instanceof ApiError ? err.message : 'Erro ao consultar relatório.');
    }

    if (produtosRes.status === 'fulfilled') {
      setProdutos(produtosRes.value);
    } else {
      const err = produtosRes.reason;
      setProdutosError(err instanceof ApiError ? err.message : 'Erro ao consultar cardápio.');
    }

    setIsLoading(false);
  }, [token, handleLogout]);

  useEffect(() => {
    if (isOpen && token) {
      refreshAll();
    }
  }, [isOpen, token, refreshAll]);

  const handleLogin = async (e: FormEvent) => {
    e.preventDefault();
    if (isLoggingIn) return;

    setLoginError(null);
    setIsLoggingIn(true);
    try {
      const res = await operadorService.login({ usuario, senha });
      window.sessionStorage.setItem(TOKEN_STORAGE_KEY, res.token);
      setToken(res.token);
      setSenha('');
    } catch (err) {
      setLoginError(
        err instanceof ApiError ? err.message : 'Não foi possível autenticar o operador.'
      );
    } finally {
      setIsLoggingIn(false);
    }
  };

  return (
    <aside
      className={`op-drawer ${isOpen ? 'is-open' : ''}`}
      aria-label="Painel de Operação"
      aria-hidden={!isOpen}
    >
      <header className="op-drawer-header">
        <div>
          <h2 className="op-drawer-title">Painel de Operação</h2>
          <p className="op-drawer-subtitle">Administração em tempo real</p>
        </div>
        <div className="op-header-actions">
          {token && (
            <>
              <button
                type="button"
                className="op-icon-btn"
                onClick={refreshAll}
                disabled={isLoading}
                title="Atualizar dados"
              >
                Atualizar
              </button>
              <button type="button" className="op-icon-btn" onClick={handleLogout}>
                Sair
              </button>
            </>
          )}
          <button type="button" className="op-icon-btn" onClick={onClose}>
            Fechar
          </button>
        </div>
      </header>

      <div className="op-drawer-body">
        {!token ? (
          <section className="op-card" aria-label="Autenticação do operador">
            <div>
              <div className="op-card-title-row">
                <svg width="15" height="15" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2">
                  <rect x="3" y="11" width="18" height="11" rx="2" />
                  <path d="M7 11V7a5 5 0 0 1 10 0v4" />
                </svg>
                <h3 className="op-card-title">Acesso do Operador</h3>
              </div>
              <p className="op-endpoint">POST /operador/login (Bearer Token)</p>
            </div>

            <form className="op-form" onSubmit={handleLogin}>
              <div className="op-field">
                <label className="op-label" htmlFor="op-user">
                  Usuário
                </label>
                <input
                  id="op-user"
                  type="text"
                  className="op-input"
                  value={usuario}
                  onChange={(e) => setUsuario(e.target.value)}
                  required
                  autoComplete="username"
                  disabled={isLoggingIn}
                />
              </div>

              <div className="op-field">
                <label className="op-label" htmlFor="op-pass">
                  Senha
                </label>
                <input
                  id="op-pass"
                  type="password"
                  className="op-input"
                  value={senha}
                  onChange={(e) => setSenha(e.target.value)}
                  required
                  autoComplete="current-password"
                  disabled={isLoggingIn}
                />
              </div>

              {loginError && <div className="op-msg-error">{loginError}</div>}

              <button type="submit" className="op-btn-primary" disabled={isLoggingIn}>
                {isLoggingIn ? 'Autenticando...' : 'Entrar no painel'}
              </button>
            </form>
          </section>
        ) : (
          <>
            <RecentOrdersCard
              relatorio={relatorio}
              isLoading={isLoading}
              error={relatorioError}
            />
            <IngredientsCard
              estoque={estoque}
              isLoading={isLoading}
              error={estoqueError}
            />
            <BalanceCard
              status={status}
              isLoading={isLoading}
              error={statusError}
              onBalanceUpdated={(newBalance) =>
                setStatus((prev) => (prev ? { ...prev, creditoAtual: newBalance } : prev))
              }
            />
            <MenuPricingCard
              token={token}
              produtos={produtos}
              isLoading={isLoading}
              error={produtosError}
              onPriceUpdated={(updated) =>
                setProdutos((prev) =>
                  prev.map((item) => (item.id === updated.id ? updated : item))
                )
              }
              onUnauthorized={() => {
                handleLogout();
                setLoginError('Sessão expirada. Faça login novamente.');
              }}
            />
            <OperatorActionsCard
              token={token}
              status={status}
              onUnauthorized={() => {
                handleLogout();
                setLoginError('Sessão expirada. Faça login novamente.');
              }}
              onRefreshAll={refreshAll}
            />
          </>
        )}
      </div>
    </aside>
  );
}
