import { useState, useEffect, useCallback, useRef } from 'react';
import { Search, RefreshCw } from 'lucide-react';
import { getAllProducts } from '../../api/productApi';
import ApiEndpoint from '../../components/common/ApiEndpoint';
import DataTable from '../../components/common/DataTable';
import LoadingState from '../../components/common/LoadingState';
import ErrorState from '../../components/common/ErrorState';

const COLUMNS = [
  { key: 'name', label: 'Product Name' },
  { key: 'description', label: 'Description' },
  { key: 'skuCode', label: 'SKU Code', mono: true },
  {
    key: 'price',
    label: 'Price',
    numeric: true,
    render: (val) => (val != null ? `₹${Number(val).toLocaleString('en-IN')}` : '—'),
  },
];

export default function ProductList() {
  const [products, setProducts] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);
  const [search, setSearch] = useState('');
  const abortRef = useRef(null);

  const fetchProducts = useCallback(async () => {
    if (abortRef.current) abortRef.current.abort();
    const controller = new AbortController();
    abortRef.current = controller;

    setLoading(true);
    setError(null);
    try {
      const data = await getAllProducts(controller.signal);
      setProducts(Array.isArray(data) ? data : []);
    } catch (err) {
      if (err.name !== 'AbortError') {
        setError(err.message || 'Failed to load products.');
      }
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    fetchProducts();
    return () => abortRef.current?.abort();
  }, [fetchProducts]);

  const filtered = products.filter(
    (p) =>
      !search ||
      p.name?.toLowerCase().includes(search.toLowerCase()) ||
      p.description?.toLowerCase().includes(search.toLowerCase()) ||
      p.skuCode?.toLowerCase().includes(search.toLowerCase())
  );

  return (
    <div>
      <ApiEndpoint method="GET" path="/api/product" />

      <div className="toolbar">
        <div className="search-input-wrap">
          <Search size={14} aria-hidden="true" />
          <input
            type="search"
            className="search-input"
            placeholder="Search products…"
            value={search}
            onChange={(e) => setSearch(e.target.value)}
            aria-label="Search products"
          />
        </div>
        <button
          className="btn btn-secondary btn-sm"
          onClick={fetchProducts}
          disabled={loading}
          aria-label="Refresh products"
        >
          <RefreshCw size={13} strokeWidth={2} className={loading ? 'spin-icon' : ''} />
          Refresh
        </button>
        {!loading && !error && (
          <span className="record-count">
            {filtered.length} {filtered.length === 1 ? 'record' : 'records'}
          </span>
        )}
      </div>

      {loading ? (
        <LoadingState message="Loading products…" />
      ) : error ? (
        <ErrorState
          title="Could not load products"
          message={error}
          onRetry={fetchProducts}
        />
      ) : (
        <DataTable
          columns={COLUMNS}
          rows={filtered}
          emptyMessage={
            search ? 'No products match your search.' : 'No products yet. Create your first product.'
          }
        />
      )}
    </div>
  );
}
