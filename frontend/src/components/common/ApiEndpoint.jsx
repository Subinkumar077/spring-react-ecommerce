export default function ApiEndpoint({ method, path }) {
  const isGet = method.toUpperCase() === 'GET';
  return (
    <div className="api-endpoint">
      <span className={`http-method ${isGet ? 'http-method-get' : 'http-method-post'}`}>
        {method.toUpperCase()}
      </span>
      <span className="endpoint-path">{path}</span>
    </div>
  );
}
