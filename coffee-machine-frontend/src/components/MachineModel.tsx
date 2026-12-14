import { useEffect, useMemo, useState } from 'react';
import { Html, useGLTF } from '@react-three/drei';
import { ThreeEvent } from '@react-three/fiber';
import * as THREE from 'three';
import { TouchscreenUI } from './TouchscreenUI';
import type { PedidoResponse } from '../types/api';
import type { DisplayAnchor, ModelBounds, ViewerMode } from '../types/viewer';

const MODEL_URL = '/models/coffee-machine.glb';
const DISPLAY_MESH_NAME = 'Display_Screen';

interface MachineModelProps {
  mode: ViewerMode;
  isInteractionDisabled?: boolean;
  onSelectDisplay: () => void;
  onExitTouchscreen: () => void;
  onOrderCreated?: (pedido: PedidoResponse) => void;
  onLoaded?: (
    bounds: ModelBounds,
    parts: Map<string, THREE.Object3D>,
    displayAnchor: DisplayAnchor | null
  ) => void;
}

/**
 * Loads the coffee machine GLB preserving all groups and meshes by name,
 * locates Display_Screen for hover/click interaction, and mounts the HTML
 * touchscreen directly onto Display_Screen's front surface in touchscreen mode.
 */
export function MachineModel({
  mode,
  isInteractionDisabled = false,
  onSelectDisplay,
  onExitTouchscreen,
  onOrderCreated,
  onLoaded,
}: MachineModelProps) {
  const { scene } = useGLTF(MODEL_URL);
  const [isDisplayHovered, setIsDisplayHovered] = useState(false);

  const { offset, bounds, partsMap, displayAnchor, displayMaterial } = useMemo(() => {
    scene.updateMatrixWorld(true);
    const box = new THREE.Box3().setFromObject(scene);
    const size = new THREE.Vector3();
    const rawCenter = new THREE.Vector3();
    box.getSize(size);
    box.getCenter(rawCenter);

    const offsetVec = new THREE.Vector3(-rawCenter.x, -box.min.y, -rawCenter.z);
    const centered = new THREE.Vector3(0, size.y / 2, 0);
    const radius = size.length() / 2;

    const map = new Map<string, THREE.Object3D>();
    scene.traverse((obj) => {
      if (obj.name) {
        map.set(obj.name, obj);
      }
      if ((obj as THREE.Mesh).isMesh) {
        obj.castShadow = true;
        obj.receiveShadow = true;
      }
    });

    let anchor: DisplayAnchor | null = null;
    let screenMat: THREE.MeshStandardMaterial | null = null;
    const displayObj = map.get(DISPLAY_MESH_NAME) as THREE.Mesh | undefined;
    if (displayObj) {
      const displayBox = new THREE.Box3().setFromObject(displayObj);
      const dCenter = new THREE.Vector3();
      const dSize = new THREE.Vector3();
      displayBox.getCenter(dCenter);
      displayBox.getSize(dSize);
      dCenter.add(offsetVec);
      anchor = { position: dCenter, size: dSize };
      if (displayObj.material instanceof THREE.MeshStandardMaterial) {
        screenMat = displayObj.material;
      }
    }

    return {
      offset: offsetVec,
      bounds: { center: centered, size, radius },
      partsMap: map,
      displayAnchor: anchor,
      displayMaterial: screenMat,
    };
  }, [scene]);

  useEffect(() => {
    onLoaded?.(bounds, partsMap, displayAnchor);
  }, [bounds, partsMap, displayAnchor, onLoaded]);

  useEffect(() => {
    const canInteract = mode === 'explore' && !isInteractionDisabled;
    if (displayMaterial) {
      displayMaterial.emissiveIntensity = canInteract && isDisplayHovered ? 2.2 : 1.4;
    }
    document.body.style.cursor = canInteract && isDisplayHovered ? 'pointer' : 'auto';
    return () => {
      document.body.style.cursor = 'auto';
    };
  }, [isDisplayHovered, mode, isInteractionDisabled, displayMaterial]);

  const handlePointerOver = (e: ThreeEvent<PointerEvent>) => {
    if (mode !== 'explore' || isInteractionDisabled) return;
    if (e.object.name === DISPLAY_MESH_NAME) {
      e.stopPropagation();
      setIsDisplayHovered(true);
    }
  };

  const handlePointerOut = (e: ThreeEvent<PointerEvent>) => {
    if (e.object.name === DISPLAY_MESH_NAME) {
      setIsDisplayHovered(false);
    }
  };

  const handleClick = (e: ThreeEvent<MouseEvent>) => {
    if (mode !== 'explore' || isInteractionDisabled) return;
    if (e.object.name === DISPLAY_MESH_NAME) {
      e.stopPropagation();
      setIsDisplayHovered(false);
      onSelectDisplay();
    }
  };

  const htmlPosition: [number, number, number] | null = displayAnchor
    ? [
        displayAnchor.position.x,
        displayAnchor.position.y,
        displayAnchor.position.z + displayAnchor.size.z / 2 + 0.0015,
      ]
    : null;

  const htmlScale = displayAnchor ? (displayAnchor.size.x * 0.968) / (300 * 0.025) : 0.0322;

  return (
    <group>
      <primitive
        object={scene}
        position={offset}
        onPointerOver={handlePointerOver}
        onPointerOut={handlePointerOut}
        onClick={handleClick}
      />

      {mode === 'explore' && isDisplayHovered && htmlPosition && (
        <Html position={[htmlPosition[0], htmlPosition[1] + 0.12, htmlPosition[2]]} center>
          <div className="display-hover-hint">Clique na tela para usar</div>
        </Html>
      )}

      {mode === 'touchscreen' && htmlPosition && (
        <Html position={htmlPosition} transform scale={htmlScale}>
          <TouchscreenUI onExit={onExitTouchscreen} onOrderCreated={onOrderCreated} />
        </Html>
      )}
    </group>
  );
}

useGLTF.preload(MODEL_URL);
