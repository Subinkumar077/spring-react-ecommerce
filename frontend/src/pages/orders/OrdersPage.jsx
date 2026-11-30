import { useCallback, useEffect, useRef, useState } from 'react'
import { Plus, RefreshCw, Search } from 'lucide-react'
import { getAllOrders, placeOrder } from '../../api/orderApi'
import { getAllProducts } from '../../api/productApi'
import ApiEndpoint from '../../components/common/ApiEndpoint'
import DataTable from '../../components/common/DataTable'
import LoadingState from '../../components/common/LoadingState'
import ErrorState from '../../components/common/ErrorState'
import Tabs from '../../components/common/Tabs'
import FormField from '../../components/common/FormField'
import ResponsePanel from '../../components/common/ResponsePanel'

const columns = [
  { key: 'id', label: 'ID', mono: true },
  { key: 'orderNumber', label: 'Order number', mono: true },
  { key: 'skuCode', label: 'SKU code', mono: true },
  { key: 'quantity', label: 'Quantity', numeric: true },
  { key: 'price', label: 'Price', numeric: true, render: value => value != null ? `₹${Number(value).toLocaleString('en-IN')}` : '—' },
]

function OrderForm({ onPlaced }) {
  const [form, setForm] = useState({ skuCode: '', quantity: '' })
  const [skuSuggestions, setSkuSuggestions] = useState([])
  const [busy, setBusy] = useState(false)
  const [feedback, setFeedback] = useState(null)
  const [errors, setErrors] = useState({})

  useEffect(() => {
    const controller = new AbortController()
    getAllProducts(controller.signal)
      .then(items => setSkuSuggestions(Array.isArray(items) ? [...new Set(items.map(item => item.skuCode).filter(Boolean))] : []))
      .catch(() => {})
    return () => controller.abort()
  }, [])

  const submit = async event => {
    event.preventDefault()
    const next = {}
    if (!form.skuCode.trim()) next.skuCode = 'SKU code is required.'
    if (!(Number.isInteger(Number(form.quantity)) && Number(form.quantity) > 0)) next.quantity = 'Enter a whole quantity greater than zero.'
    setErrors(next)
    if (Object.keys(next).length) return

    setBusy(true)
    setFeedback(null)
    try {
      const order = await placeOrder({ skuCode: form.skuCode.trim(), quantity: Number(form.quantity) })
      setFeedback({ status: 'success', message: 'Order placed. Stock was reserved and price was taken from the product catalog.', data: order })
      setForm({ skuCode: '', quantity: '' })
      onPlaced()
    } catch (error) {
      setFeedback({ status: 'error', message: error.message, data: null })
    } finally {
      setBusy(false)
    }
  }

  return <>
    <ApiEndpoint method="POST" path="/api/order" />
    <form className="form-card" onSubmit={submit} noValidate>
      <h2 className="form-section-heading">Place order</h2>
      <p className="form-intro">The order service reserves stock and reads the current price from the catalog.</p>
      <FormField label="SKU code" id="order-sku" value={form.skuCode} onChange={event => setForm({ ...form, skuCode: event.target.value })} required error={errors.skuCode} placeholder="Choose or enter a product SKU" suggestions={skuSuggestions} />
      <FormField label="Quantity" id="order-quantity" type="number" value={form.quantity} onChange={event => setForm({ ...form, quantity: event.target.value })} required error={errors.quantity} min="1" step="1" />
      <div className="form-actions"><button className="btn btn-primary" disabled={busy}>{busy ? 'Placing…' : 'Place order'}</button></div>
    </form>
    {feedback && <div style={{ maxWidth: 520 }}><ResponsePanel status={feedback.status} title={feedback.status === 'success' ? 'Order created' : 'Could not place order'} message={feedback.message} json={feedback.data} /></div>}
  </>
}

export default function OrdersPage() {
  const [tab, setTab] = useState('list')
  const [orders, setOrders] = useState([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [search, setSearch] = useState('')
  const abort = useRef(null)

  const load = useCallback(async () => {
    abort.current?.abort()
    const controller = new AbortController()
    abort.current = controller
    setLoading(true)
    setError('')
    try {
      const data = await getAllOrders(controller.signal)
      setOrders(Array.isArray(data) ? data : [])
    } catch (loadError) {
      if (loadError.name !== 'AbortError') setError(loadError.message)
    } finally {
      setLoading(false)
    }
  }, [])

  useEffect(() => { load(); return () => abort.current?.abort() }, [load])
  const filtered = orders.filter(order => Object.values(order).some(value => String(value ?? '').toLowerCase().includes(search.toLowerCase())))

  return <main className="page-content">
    <div className="page-heading-row"><div><div className="eyebrow">FULFILMENT / 02</div><h1 className="page-heading">Orders<span>.</span></h1><p className="page-subtitle">Every order, in one place.</p></div><button className="btn btn-primary" onClick={() => setTab('create')}><Plus size={15} /> Place order</button></div>
    <Tabs tabs={[{ id: 'list', label: 'All orders' }, { id: 'create', label: 'Place order' }]} activeTab={tab} onChange={setTab} />
    {tab === 'create' ? <OrderForm onPlaced={load} /> : <>
      <ApiEndpoint method="GET" path="/api/order" />
      <div className="toolbar"><div className="search-input-wrap"><Search size={14} /><input className="search-input" type="search" aria-label="Search orders" placeholder="Search orders…" value={search} onChange={event => setSearch(event.target.value)} /></div><button className="btn btn-secondary btn-sm" disabled={loading} onClick={load}><RefreshCw size={13} className={loading ? 'spin-icon' : ''} /> Refresh</button>{!loading && !error && <span className="record-count">{filtered.length} {filtered.length === 1 ? 'record' : 'records'}</span>}</div>
      {loading ? <LoadingState message="Loading orders…" /> : error ? <ErrorState title="Could not load orders" message={error} onRetry={load} /> : <DataTable columns={columns} rows={filtered} emptyMessage={search ? 'No orders match your search.' : 'No orders have been placed yet.'} />}
    </>}
  </main>
}
