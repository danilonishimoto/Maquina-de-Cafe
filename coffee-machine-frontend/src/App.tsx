import { useEffect, useState } from 'react';
import { ViewerErrorBoundary } from './components/ViewerErrorBoundary';
import { CoffeeMachineScene } from './components/CoffeeMachineScene';
import { OperatorPanel } from './components/operator/OperatorPanel';
import { PreparationSequence } from './components/preparation/PreparationSequence';
import { usePreparationController } from './services/preparation/PreparationController';
import type { PedidoResponse } from './types/api';
import type { ViewerMode } from './types/viewer';

export function App() {
  const [mode, setMode] = useState<ViewerMode>('explore');
  const [isOperatorOpen, setIsOperatorOpen] = useState(false);
  const { preparation, startPreparation } = usePreparationController();

  useEffect(() => {
    const onKeyDown = (e: KeyboardEvent) => {
      if (e.key === 'Escape' && mode === 'touchscreen') {
        setMode('explore');
      }
    };
    window.addEventListener('keydown', onKeyDown);
    return () => window.removeEventListener('keydown', onKeyDown);
  }, [mode]);

  const handleOrderCreated = (pedido: PedidoResponse) => {
    setMode('explore');
    startPreparation(pedido);
  };

  return (
    <main className="viewer-container">
      <header className="viewer-header">
        <h1 className="viewer-title">Coffee Machine 3D</h1>
        <p className="viewer-subtitle">
          {preparation.phase !== 'idle'
            ? 'Preparo em andamento'
            : mode === 'explore'
              ? 'Modo Exploração · Clique na tela frontal'
              : 'Modo Touchscreen'}
        </p>
      </header>

      <button
        type="button"
        className="op-toggle-btn"
        aria-expanded={isOperatorOpen}
        onClick={() => setIsOperatorOpen((prev) => !prev)}
      >
        <svg width="15" height="15" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2">
          <rect x="3" y="3" width="18" height="18" rx="2" />
          <path d="M15 3v18" />
        </svg>
        Painel de Operação
      </button>

      <PreparationSequence preparation={preparation} />

      <ViewerErrorBoundary>
        <CoffeeMachineScene
          mode={mode}
          preparation={preparation}
          onModeChange={setMode}
          onOrderCreated={handleOrderCreated}
        />
      </ViewerErrorBoundary>

      <div className="viewer-hint" aria-hidden="true">
        {preparation.phase !== 'idle'
          ? 'Acompanhe o preparo da sua bebida na máquina 3D'
          : mode === 'explore'
            ? 'Arraste para rotacionar · Role para aproximar · Clique na tela'
            : 'Interaja com a touchscreen · Pressione Esc ou Voltar para sair'}
      </div>

      <OperatorPanel isOpen={isOperatorOpen} onClose={() => setIsOperatorOpen(false)} />
    </main>
  );
}

export default App;
