export default function ResponsePanel({ status, title, message, json }) {
  const panelClass = `response-panel ${status || ''}`;
  return (
    <div className={panelClass} role="status" aria-live="polite">
      <div className="response-panel-header">
        <span className="response-panel-title">{title || 'Response'}</span>
      </div>
      <div className="response-panel-body">
        {message && (
          <p className={`response-message ${status || ''}`}>{message}</p>
        )}
        {json !== undefined && json !== null && (
          <pre className="response-json">
            {typeof json === 'string' ? json : JSON.stringify(json, null, 2)}
          </pre>
        )}
      </div>
    </div>
  );
}
