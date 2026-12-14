import { Component, ErrorInfo, ReactNode } from 'react';

interface Props {
  children: ReactNode;
}

interface State {
  hasError: boolean;
  message: string;
}

/**
 * Error boundary that catches WebGL or GLB loading failures without crashing the page.
 */
export class ViewerErrorBoundary extends Component<Props, State> {
  state: State = { hasError: false, message: '' };

  static getDerivedStateFromError(error: Error): State {
    return { hasError: true, message: error.message };
  }

  componentDidCatch(error: Error, info: ErrorInfo): void {
    console.error('3D Viewer error:', error, info);
  }

  render() {
    if (this.state.hasError) {
      return (
        <div className="viewer-fallback" role="alert">
          <p>Não foi possível inicializar o visualizador 3D.</p>
          <small>{this.state.message}</small>
        </div>
      );
    }

    return this.props.children;
  }
}
