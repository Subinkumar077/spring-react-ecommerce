export default function Breadcrumb({ items }) {
  return (
    <nav className="breadcrumb" aria-label="Breadcrumb">
      {items.map((item, i) => (
        <span key={i}>
          {i > 0 && <span className="breadcrumb-sep" aria-hidden="true">/</span>}
          <span className={i === items.length - 1 ? 'breadcrumb-current' : ''}>
            {item}
          </span>
        </span>
      ))}
    </nav>
  );
}
