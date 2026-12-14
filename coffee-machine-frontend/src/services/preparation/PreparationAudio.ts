/**
 * Centralized manager for local preparation sound effects.
 * Ensures no unintended audio overlap and respects browser autoplay policies.
 */
class PreparationAudioManager {
  private grindingAudio: HTMLAudioElement | null = null;
  private pouringAudio: HTMLAudioElement | null = null;
  private readyBeepAudio: HTMLAudioElement | null = null;
  private currentTrack: 'grinding' | 'pouring' | 'beep' | null = null;

  private ensureInitialized() {
    if (typeof window === 'undefined') return;
    if (!this.grindingAudio) {
      this.grindingAudio = new Audio('/audio/grinding.wav');
      this.grindingAudio.loop = true;
      this.grindingAudio.volume = 0.45;
    }
    if (!this.pouringAudio) {
      this.pouringAudio = new Audio('/audio/pouring.wav');
      this.pouringAudio.loop = true;
      this.pouringAudio.volume = 0.55;
    }
    if (!this.readyBeepAudio) {
      this.readyBeepAudio = new Audio('/audio/ready-beep.wav');
      this.readyBeepAudio.loop = false;
      this.readyBeepAudio.volume = 0.65;
    }
  }

  /**
   * Call inside a direct user gesture (e.g. Confirmar button click)
   * so browsers allow subsequent playback during the sequence.
   */
  unlock(): void {
    this.ensureInitialized();
    const tracks = [this.grindingAudio, this.pouringAudio, this.readyBeepAudio];
    for (const audio of tracks) {
      if (!audio) continue;
      const prevVol = audio.volume;
      audio.volume = 0;
      audio
        .play()
        .then(() => {
          audio.pause();
          audio.currentTime = 0;
          audio.volume = prevVol;
        })
        .catch(() => {
          audio.volume = prevVol;
        });
    }
  }

  stopAll(): void {
    for (const audio of [this.grindingAudio, this.pouringAudio, this.readyBeepAudio]) {
      if (!audio) continue;
      audio.pause();
      audio.currentTime = 0;
    }
    this.currentTrack = null;
  }

  playGrinding(): void {
    if (this.currentTrack === 'grinding') return;
    this.ensureInitialized();
    this.stopAll();
    this.currentTrack = 'grinding';
    this.grindingAudio?.play().catch(() => {});
  }

  playPouring(): void {
    if (this.currentTrack === 'pouring') return;
    this.ensureInitialized();
    this.stopAll();
    this.currentTrack = 'pouring';
    this.pouringAudio?.play().catch(() => {});
  }

  playReadyBeep(): void {
    this.ensureInitialized();
    this.stopAll();
    this.currentTrack = 'beep';
    this.readyBeepAudio?.play().catch(() => {});
  }
}

export const preparationAudio = new PreparationAudioManager();
