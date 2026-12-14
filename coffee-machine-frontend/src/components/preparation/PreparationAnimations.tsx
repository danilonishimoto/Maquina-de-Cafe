import { useEffect, useMemo, useRef } from 'react';
import { useFrame } from '@react-three/fiber';
import * as THREE from 'three';
import type { PreparationPhase } from '../../services/preparation/PreparationController';

interface PreparationAnimationsProps {
  parts: Map<string, THREE.Object3D> | null;
  phase: PreparationPhase;
  fillProgress: number;
  liquidColor: string;
}

const STREAM_TOP_Y = 0.946;
const CUP_BOTTOM_Y = 0.742;
const CUP_TOP_Y = 0.813;

/**
 * Procedural Three.js animations for bean grinding, dual nozzle liquid streams,
 * progressive cup filling, and rising steam.
 */
export function PreparationAnimations({
  parts,
  phase,
  fillProgress,
  liquidColor,
}: PreparationAnimationsProps) {
  const leftStreamRef = useRef<THREE.Mesh>(null);
  const rightStreamRef = useRef<THREE.Mesh>(null);
  const grindGroupRef = useRef<THREE.Group>(null);
  const steamGroupRef = useRef<THREE.Group>(null);
  const baseLiquidYRef = useRef<number | null>(null);

  const anchors = useMemo(() => {
    if (!parts) return null;

    const getCenter = (name: string) => {
      const obj = parts.get(name);
      if (!obj) return null;
      const box = new THREE.Box3().setFromObject(obj);
      const v = new THREE.Vector3();
      box.getCenter(v);
      return { center: v, box };
    };

    const leftNozzle = getCenter('Dispenser_Nozzle_Left');
    const rightNozzle = getCenter('Dispenser_Nozzle_Right');
    const cupLiquid = parts.get('Cup_Espresso_Liquid') as THREE.Mesh | undefined;
    const hopperBeans = parts.get('Hopper_Beans_Fill');
    const hopperInfo = getCenter('Hopper_Beans_Fill');

    return {
      leftX: leftNozzle?.center.x ?? -0.022,
      rightX: rightNozzle?.center.x ?? 0.022,
      nozzleZ: leftNozzle?.center.z ?? 0.245,
      streamTopY: leftNozzle ? leftNozzle.box.min.y : STREAM_TOP_Y,
      cupLiquid,
      hopperBeans,
      hopperCenter: hopperInfo?.center ?? new THREE.Vector3(-0.15, 1.57, 0.05),
    };
  }, [parts]);

  // Record original Cup_Espresso_Liquid position & apply beverage color during active prep
  useEffect(() => {
    const cupLiquid = anchors?.cupLiquid;
    if (!cupLiquid) return;

    if (baseLiquidYRef.current === null) {
      baseLiquidYRef.current = cupLiquid.position.y;
    }

    if (cupLiquid.material instanceof THREE.MeshStandardMaterial) {
      cupLiquid.material.color.set(phase === 'idle' ? '#2e1408' : liquidColor);
    }

    if (phase === 'idle') {
      cupLiquid.visible = true;
      cupLiquid.position.y = baseLiquidYRef.current;
      cupLiquid.scale.set(1, 1, 1);
    }
  }, [anchors, phase, liquidColor]);

  // Procedural grind dust & steam offsets
  const grindOffsets = useMemo(
    () =>
      Array.from({ length: 12 }, (_, i) => ({
        angle: (i / 12) * Math.PI * 2,
        radius: 0.025 + (i % 3) * 0.018,
        speed: 2.2 + (i % 4) * 0.6,
      })),
    []
  );

  const steamOffsets = useMemo(
    () =>
      Array.from({ length: 8 }, (_, i) => ({
        x: ((i % 4) - 1.5) * 0.011,
        z: (Math.floor(i / 4) - 0.5) * 0.014,
        phase: i * 0.75,
      })),
    []
  );

  useFrame((state, delta) => {
    if (!anchors) return;
    const t = state.clock.elapsedTime;

    // 1. Grinding animation: rotate/vibrate coffee beans & swirl grind particles
    if (anchors.hopperBeans) {
      if (phase === 'grinding') {
        anchors.hopperBeans.rotation.y += delta * 6.5;
        anchors.hopperBeans.position.x = Math.sin(t * 48) * 0.002;
      } else {
        anchors.hopperBeans.position.x = 0;
      }
    }

    if (grindGroupRef.current) {
      grindGroupRef.current.visible = phase === 'grinding';
      if (phase === 'grinding') {
        grindGroupRef.current.children.forEach((child, idx) => {
          const cfg = grindOffsets[idx];
          if (!cfg) return;
          const a = cfg.angle + t * cfg.speed;
          child.position.set(
            Math.cos(a) * cfg.radius,
            -0.02 - ((t * 0.14 + idx * 0.02) % 0.06),
            Math.sin(a) * cfg.radius
          );
        });
      }
    }

    // 2. Progressive cup filling
    if (anchors.cupLiquid && baseLiquidYRef.current !== null) {
      if (phase === 'camera_out' || phase === 'grinding') {
        anchors.cupLiquid.visible = false;
      } else if (phase === 'pouring' || phase === 'completed') {
        anchors.cupLiquid.visible = true;
        const p = phase === 'completed' ? 1 : Math.max(0.05, fillProgress);
        const travel = CUP_TOP_Y - CUP_BOTTOM_Y;
        anchors.cupLiquid.position.y = baseLiquidYRef.current - travel * (1 - p);
        const s = 0.78 + 0.22 * p;
        anchors.cupLiquid.scale.set(s, 1, s);
      }
    }

    // 3. Dual animated liquid streams from nozzles to cup liquid surface
    const isPouring = phase === 'pouring';
    const currentSurfaceY = CUP_BOTTOM_Y + (CUP_TOP_Y - CUP_BOTTOM_Y) * fillProgress;
    const streamHeight = Math.max(0.02, anchors.streamTopY - currentSurfaceY);
    const streamCenterY = currentSurfaceY + streamHeight / 2;

    for (const [idx, mesh] of [leftStreamRef.current, rightStreamRef.current].entries()) {
      if (!mesh) continue;
      mesh.visible = isPouring;
      if (isPouring) {
        const wobble = 0.85 + 0.2 * Math.sin(t * 24 + idx * 1.7);
        mesh.position.y = streamCenterY;
        mesh.scale.set(wobble, streamHeight, wobble);
      }
    }

    // 4. Subtle rising steam during pouring & completed
    if (steamGroupRef.current) {
      const showSteam = phase === 'pouring' || phase === 'completed';
      steamGroupRef.current.visible = showSteam;
      if (showSteam) {
        steamGroupRef.current.children.forEach((child, idx) => {
          const cfg = steamOffsets[idx];
          if (!cfg) return;
          const cycle = (t * 0.55 + cfg.phase) % 1;
          child.position.set(
            cfg.x + Math.sin(t * 2.5 + cfg.phase) * 0.006,
            CUP_TOP_Y + 0.015 + cycle * 0.085,
            anchors.nozzleZ - 0.015 + cfg.z
          );
          const s = 0.6 + cycle * 0.9;
          child.scale.setScalar(s);
          const mat = (child as THREE.Mesh).material as THREE.MeshStandardMaterial;
          if (mat) {
            mat.opacity = (1 - cycle) * 0.28;
          }
        });
      }
    }
  });

  if (!anchors) return null;

  return (
    <group>
      {/* Grinding particles inside hopper */}
      <group
        ref={grindGroupRef}
        visible={false}
        position={[anchors.hopperCenter.x, anchors.hopperCenter.y, anchors.hopperCenter.z]}
      >
        {grindOffsets.map((_, idx) => (
          <mesh key={idx}>
            <sphereGeometry args={[0.0045, 6, 6]} />
            <meshStandardMaterial color="#3b1f0e" roughness={0.8} />
          </mesh>
        ))}
      </group>

      {/* Left & Right procedural liquid streams */}
      <mesh
        ref={leftStreamRef}
        visible={false}
        position={[anchors.leftX, STREAM_TOP_Y - 0.08, anchors.nozzleZ]}
      >
        <cylinderGeometry args={[0.0032, 0.0022, 1, 12]} />
        <meshPhysicalMaterial
          color={liquidColor}
          roughness={0.12}
          metalness={0.05}
          clearcoat={0.8}
          transparent
          opacity={0.92}
        />
      </mesh>

      <mesh
        ref={rightStreamRef}
        visible={false}
        position={[anchors.rightX, STREAM_TOP_Y - 0.08, anchors.nozzleZ]}
      >
        <cylinderGeometry args={[0.0032, 0.0022, 1, 12]} />
        <meshPhysicalMaterial
          color={liquidColor}
          roughness={0.12}
          metalness={0.05}
          clearcoat={0.8}
          transparent
          opacity={0.92}
        />
      </mesh>

      {/* Subtle steam puffs */}
      <group ref={steamGroupRef} visible={false}>
        {steamOffsets.map((_, idx) => (
          <mesh key={idx}>
            <sphereGeometry args={[0.007, 8, 8]} />
            <meshStandardMaterial color="#f8fafc" transparent opacity={0.22} depthWrite={false} />
          </mesh>
        ))}
      </group>
    </group>
  );
}
