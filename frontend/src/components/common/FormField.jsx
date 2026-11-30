export default function FormField({
  label,
  id,
  type = 'text',
  value,
  onChange,
  placeholder,
  required = false,
  error,
  multiline = false,
  rows = 3,
  min,
  step,
  suggestions = [],
}) {
  const inputProps = {
    id,
    name: id,
    value,
    onChange,
    placeholder,
    required,
    'aria-invalid': !!error,
    'aria-describedby': error ? `${id}-error` : undefined,
    className: `form-input${error ? ' invalid' : ''}`,
  };

  return (
    <div className="form-group">
      <label htmlFor={id} className="form-label">
        {label}
        {required && <span aria-hidden="true" style={{ color: 'var(--color-accent)', marginLeft: 2 }}>*</span>}
      </label>
      {multiline ? (
        <textarea
          {...inputProps}
          className={`form-textarea${error ? ' invalid' : ''}`}
          rows={rows}
        />
      ) : (
        <>
          <input type={type} {...inputProps} min={min} step={step} list={suggestions.length ? `${id}-suggestions` : undefined} />
          {suggestions.length > 0 && <datalist id={`${id}-suggestions`}>{suggestions.map((suggestion) => <option key={suggestion} value={suggestion} />)}</datalist>}
        </>
      )}
      {error && (
        <span id={`${id}-error`} className="form-error-text" role="alert">
          {error}
        </span>
      )}
    </div>
  );
}
