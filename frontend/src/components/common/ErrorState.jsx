import { AlertCircle } from 'lucide-react';

export default function ErrorState({ title = 'Request failed', message, onRetry }) {
  return (
    <div className="error-state" role="alert">
      <AlertCircle size={16} className="error-state-icon" />
      <div className="error-state-content">
        <p className="error-state-title">{title}</p>
        {message && <p className="error-state-desc">{message}</p>}
        {onRetry && (
          <button
            className="btn btn-secondary btn-sm"
            onClick={onRetry}
            style={{ marginTop: 10 }}
          >
            Try again
          </button>
        )}
      </div>
    </div>
  );
}
