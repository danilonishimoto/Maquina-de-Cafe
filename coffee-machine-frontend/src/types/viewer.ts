import * as THREE from 'three';

export type ViewerMode = 'explore' | 'touchscreen';

export interface ModelBounds {
  center: THREE.Vector3;
  size: THREE.Vector3;
  radius: number;
}

export interface DisplayAnchor {
  position: THREE.Vector3;
  size: THREE.Vector3;
}
