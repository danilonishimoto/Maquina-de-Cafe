import { Suspense, useCallback, useState } from 'react';
import { Canvas } from '@react-three/fiber';
import { ContactShadows, Environment, Html, useProgress } from '@react-three/drei';
import * as THREE from 'three';
import { MachineModel } from './MachineModel';
import { CameraControls } from './CameraControls';
import { PreparationAnimations } from './preparation/PreparationAnimations';
import type { PreparationState } from '../services/preparation/PreparationController';
import type { PedidoResponse } from '../types/api';
import type { DisplayAnchor, ModelBounds, ViewerMode } from '../types/viewer';

function SceneLoader() {
  const { progress } = useProgress();
  return (
    <Html center>
      <div className="loader-badge" role="status" aria-live="polite">
        Carregando modelo 3D... {progress.toFixed(0)}%
      </div>
    </Html>
  );
}

interface CoffeeMachineSceneProps {
  mode: ViewerMode;
  preparation: PreparationState;
  onModeChange: (mode: ViewerMode) => void;
  onOrderCreated: (pedido: PedidoResponse) => void;
}

/**
 * Interactive 3D scene with studio lighting, shadows, auto-framing,
 * OrbitControls in explore mode, and interactive touchscreen mode.
 */
export function CoffeeMachineScene({
  mode,
  preparation,
  onModeChange,
  onOrderCreated,
}: CoffeeMachineSceneProps) {
  const [bounds, setBounds] = useState<ModelBounds | null>(null);
  const [displayAnchor, setDisplayAnchor] = useState<DisplayAnchor | null>(null);
  const [partsMap, setPartsMap] = useState<Map<string, THREE.Object3D> | null>(null);

  const handleLoaded = useCallback(
    (
      loadedBounds: ModelBounds,
      parts: Map<string, THREE.Object3D>,
      loadedDisplayAnchor: DisplayAnchor | null
    ) => {
      setBounds(loadedBounds);
      setPartsMap(parts);
      setDisplayAnchor(loadedDisplayAnchor);
      const meshes = Array.from(parts.values()).filter((o) => (o as THREE.Mesh).isMesh);
      const groups = Array.from(parts.values()).filter(
        (o) => o.type === 'Group' || o.type === 'Object3D'
      );
      console.info(
        `[CoffeeMachineViewer] Loaded ${parts.size} named nodes (${groups.length} groups, ${meshes.length} meshes).`
      );
    },
    []
  );

  return (
    <Canvas
      shadows
      dpr={[1, 2]}
      camera={{ fov: 42, position: [-1.8, 1.4, 2.4] }}
      gl={{
        antialias: true,
        alpha: true,
        toneMapping: THREE.NeutralToneMapping,
        toneMappingExposure: 1.05,
      }}
      fallback={
        <div className="viewer-fallback">
          <p>WebGL não está disponível neste navegador ou dispositivo.</p>
        </div>
      }
      aria-label="Visualizador 3D interativo da máquina de café"
      role="img"
    >
      <Environment preset="studio" environmentIntensity={0.75} />

      <directionalLight
        position={[-2.5, 4.0, 3.0]}
        intensity={1.4}
        castShadow
        shadow-mapSize={[1024, 1024]}
        shadow-radius={4}
      />
      <directionalLight position={[2.5, 2.0, -2.0]} intensity={0.45} />

      <Suspense fallback={<SceneLoader />}>
        <MachineModel
          mode={mode}
          isInteractionDisabled={preparation.phase !== 'idle'}
          onSelectDisplay={() => onModeChange('touchscreen')}
          onExitTouchscreen={() => onModeChange('explore')}
          onOrderCreated={onOrderCreated}
          onLoaded={handleLoaded}
        />
        <PreparationAnimations
          parts={partsMap}
          phase={preparation.phase}
          fillProgress={preparation.fillProgress}
          liquidColor={preparation.liquidColor}
        />
        <ContactShadows
          position={[0, 0.001, 0]}
          opacity={0.32}
          scale={3.5}
          blur={2.4}
          far={2.5}
        />
      </Suspense>

      <CameraControls bounds={bounds} displayAnchor={displayAnchor} mode={mode} />
    </Canvas>
  );
}
