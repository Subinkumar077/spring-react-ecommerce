import { Outlet } from 'react-router-dom';
import { useAuth } from './AuthProvider';

export default function ProtectedRoute() {
  const { initialized, authenticated, error } = useAuth();

  if (!initialized) {
    return (
      <div className="auth-loading">
        <div className="auth-loading-brand">
          stack<span>.</span>
        </div>
        <div className="spinner" style={{ width: 24, height: 24 }} />
        <p className="auth-loading-text">Initializing authentication…</p>
      </div>
    );
  }

  if (error) {
    return (
      <div className="auth-loading">
        <div className="auth-loading-brand">
          stack<span>.</span>
        </div>
        <p className="auth-loading-text" style={{ color: 'var(--color-error)' }}>
          {error}
        </p>
        <button
          className="btn btn-secondary btn-sm"
          onClick={() => window.location.reload()}
        >
          Retry
        </button>
      </div>
    );
  }

  if (!authenticated) return null;

  return <Outlet />;
}
