import { useEffect, useRef } from 'react';
import { OrbitControls } from '@react-three/drei';
import { useFrame, useThree } from '@react-three/fiber';
import * as THREE from 'three';
import type { OrbitControls as OrbitControlsImpl } from 'three-stdlib';
import type { DisplayAnchor, ModelBounds, ViewerMode } from '../types/viewer';

interface CameraControlsProps {
  bounds: ModelBounds | null;
  displayAnchor: DisplayAnchor | null;
  mode: ViewerMode;
}

/**
 * Manages OrbitControls in explore mode and smooth camera transitions
 * to/from the Display_Screen surface in touchscreen mode.
 */
export function CameraControls({ bounds, displayAnchor, mode }: CameraControlsProps) {
  const controlsRef = useRef<OrbitControlsImpl>(null);
  const { camera, size } = useThree();

  const initializedRef = useRef(false);
  const prevModeRef = useRef<ViewerMode>(mode);
  const isTransitioningRef = useRef(false);
  const targetCamPosRef = useRef(new THREE.Vector3());
  const targetLookAtRef = useRef(new THREE.Vector3());
  const savedExplorePosRef = useRef(new THREE.Vector3());
  const savedExploreTargetRef = useRef(new THREE.Vector3());

  useEffect(() => {
    if (!bounds || !controlsRef.current || initializedRef.current) return;

    const persp = camera as THREE.PerspectiveCamera;
    const fovRad = THREE.MathUtils.degToRad(persp.fov || 42);
    const distance = (bounds.radius / Math.sin(fovRad / 2)) * 1.25;
    const direction = new THREE.Vector3(-0.55, 0.28, 0.78).normalize();

    persp.position.copy(bounds.center).addScaledVector(direction, distance);
    persp.near = Math.max(0.01, bounds.radius * 0.05);
    persp.far = bounds.radius * 30;
    persp.updateProjectionMatrix();

    controlsRef.current.target.copy(bounds.center);
    controlsRef.current.minDistance = bounds.radius * 0.75;
    controlsRef.current.maxDistance = bounds.radius * 4.0;
    controlsRef.current.update();

    savedExplorePosRef.current.copy(persp.position);
    savedExploreTargetRef.current.copy(bounds.center);
    initializedRef.current = true;
  }, [bounds, camera]);

  useEffect(() => {
    if (!initializedRef.current || !controlsRef.current) return;

    if (mode === 'touchscreen' && displayAnchor) {
      if (prevModeRef.current !== 'touchscreen') {
        savedExplorePosRef.current.copy(camera.position);
        savedExploreTargetRef.current.copy(controlsRef.current.target);
      }

      const persp = camera as THREE.PerspectiveCamera;
      const fovRad = THREE.MathUtils.degToRad(persp.fov || 42);
      const aspect = size.width / Math.max(size.height, 1);
      const panelWidth = displayAnchor.size.x * 0.968;
      const panelHeight = panelWidth * (204 / 300);
      const frontZ = displayAnchor.position.z + displayAnchor.size.z / 2 + 0.0015;

      const distForHeight = (panelHeight * 1.06) / (2 * Math.tan(fovRad / 2));
      const distForWidth =
        (panelWidth * 1.13) / (2 * Math.tan(fovRad / 2) * Math.max(aspect, 0.45));
      const focusDist = Math.max(distForHeight, distForWidth);

      targetLookAtRef.current.set(displayAnchor.position.x, displayAnchor.position.y, frontZ);
      targetCamPosRef.current.set(
        displayAnchor.position.x,
        displayAnchor.position.y,
        frontZ + focusDist
      );
      isTransitioningRef.current = true;
    } else if (mode === 'explore' && prevModeRef.current !== 'explore') {
      targetCamPosRef.current.copy(savedExplorePosRef.current);
      targetLookAtRef.current.copy(savedExploreTargetRef.current);
      isTransitioningRef.current = true;
    }
    prevModeRef.current = mode;
  }, [mode, displayAnchor, camera, size.width, size.height]);

  useFrame((_, delta) => {
    if (!isTransitioningRef.current || !controlsRef.current) return;

    const lambda = 7;
    const step = 1 - Math.exp(-lambda * delta);

    camera.position.lerp(targetCamPosRef.current, step);
    controlsRef.current.target.lerp(targetLookAtRef.current, step);
    controlsRef.current.update();

    if (
      camera.position.distanceTo(targetCamPosRef.current) < 0.002 &&
      controlsRef.current.target.distanceTo(targetLookAtRef.current) < 0.002
    ) {
      camera.position.copy(targetCamPosRef.current);
      controlsRef.current.target.copy(targetLookAtRef.current);
      controlsRef.current.update();
      isTransitioningRef.current = false;
    }
  });

  return (
    <OrbitControls
      ref={controlsRef}
      makeDefault
      enabled={mode === 'explore'}
      enableDamping
      dampingFactor={0.08}
      enablePan={false}
      maxPolarAngle={Math.PI * 0.48}
      minPolarAngle={0.1}
    />
  );
}
