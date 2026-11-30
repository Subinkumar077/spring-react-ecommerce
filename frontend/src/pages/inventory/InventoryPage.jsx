import { useEffect, useState } from 'react'
import { Check, X } from 'lucide-react'
import { getInventory, setInventory } from '../../api/inventoryApi'
import { getAllProducts } from '../../api/productApi'
import ApiEndpoint from '../../components/common/ApiEndpoint'
import FormField from '../../components/common/FormField'
import ResponsePanel from '../../components/common/ResponsePanel'

const validQuantity = value => Number.isInteger(Number(value)) && Number(value) > 0

export default function InventoryPage() {
  const [skuSuggestions, setSkuSuggestions] = useState([])
  const [stockForm, setStockForm] = useState({ skuCode: '', quantity: '' })
  const [checkForm, setCheckForm] = useState({ skuCode: '', quantity: '' })
  const [stockBusy, setStockBusy] = useState(false)
  const [checkBusy, setCheckBusy] = useState(false)
  const [stockFeedback, setStockFeedback] = useState(null)
  const [checkFeedback, setCheckFeedback] = useState(null)
  const [stockErrors, setStockErrors] = useState({})
  const [checkErrors, setCheckErrors] = useState({})

  useEffect(() => {
    const controller = new AbortController()
    getAllProducts(controller.signal)
      .then(products => setSkuSuggestions(Array.isArray(products) ? [...new Set(products.map(product => product.skuCode).filter(Boolean))] : []))
      .catch(() => {})
    return () => controller.abort()
  }, [])

  const submitStock = async event => {
    event.preventDefault()
    const errors = {}
    if (!stockForm.skuCode.trim()) errors.skuCode = 'SKU code is required.'
    if (stockForm.quantity === '' || !Number.isInteger(Number(stockForm.quantity)) || Number(stockForm.quantity) < 0) errors.quantity = 'Enter a whole quantity of zero or greater.'
    setStockErrors(errors)
    if (Object.keys(errors).length) return
    setStockBusy(true)
    setStockFeedback(null)
    try {
      const result = await setInventory(stockForm.skuCode.trim(), Number(stockForm.quantity))
      setStockFeedback({ status: 'success', message: 'Stock level saved for this catalog SKU.', data: result })
    } catch (error) {
      setStockFeedback({ status: 'error', message: error.message, data: null })
    } finally {
      setStockBusy(false)
    }
  }

  const submitCheck = async event => {
    event.preventDefault()
    const errors = {}
    if (!checkForm.skuCode.trim()) errors.skuCode = 'SKU code is required.'
    if (!validQuantity(checkForm.quantity)) errors.quantity = 'Enter a whole quantity greater than zero.'
    setCheckErrors(errors)
    if (Object.keys(errors).length) return
    setCheckBusy(true)
    setCheckFeedback(null)
    try {
      const inventory = await getInventory(checkForm.skuCode.trim())
      const available = inventory.availableQuantity >= Number(checkForm.quantity)
      setCheckFeedback({ available, inventory, requested: Number(checkForm.quantity) })
    } catch (error) {
      setCheckFeedback({ error: error.message })
    } finally {
      setCheckBusy(false)
    }
  }

  return <main className="page-content">
    <div className="page-heading-row"><div><div className="eyebrow">STOCK CONTROL / 03</div><h1 className="page-heading">Inventory<span>.</span></h1><p className="page-subtitle">Set stock for catalog products and check availability.</p></div></div>

    <section className="inventory-section">
      <ApiEndpoint method="PUT" path="/api/inventory/{skuCode}" />
      <form className="form-card" onSubmit={submitStock} noValidate>
        <h2 className="form-section-heading">Add or set stock</h2>
        <p className="form-intro">Enter an existing product SKU. Saving sets its available quantity to the value below.</p>
        <FormField label="SKU Code" id="stock-sku" value={stockForm.skuCode} onChange={event => setStockForm({ ...stockForm, skuCode: event.target.value })} required error={stockErrors.skuCode} placeholder="Choose or enter a product SKU" suggestions={skuSuggestions} />
        <FormField label="Available quantity" id="stock-quantity" type="number" value={stockForm.quantity} onChange={event => setStockForm({ ...stockForm, quantity: event.target.value })} required error={stockErrors.quantity} min="0" step="1" />
        <div className="form-actions"><button className="btn btn-primary" disabled={stockBusy}>{stockBusy ? 'Saving…' : 'Save stock level'}</button></div>
      </form>
      {stockFeedback && <div className="inventory-response"><ResponsePanel status={stockFeedback.status} title={stockFeedback.status === 'success' ? 'Inventory updated' : 'Could not update inventory'} message={stockFeedback.message} json={stockFeedback.data} /></div>}
    </section>

    <section className="inventory-section">
      <ApiEndpoint method="GET" path="/api/inventory/{skuCode}" />
      <form className="form-card" onSubmit={submitCheck} noValidate>
        <h2 className="form-section-heading">Check availability</h2>
        <FormField label="SKU Code" id="check-sku" value={checkForm.skuCode} onChange={event => setCheckForm({ ...checkForm, skuCode: event.target.value })} required error={checkErrors.skuCode} placeholder="Choose or enter a product SKU" suggestions={skuSuggestions} />
        <FormField label="Quantity" id="check-quantity" type="number" value={checkForm.quantity} onChange={event => setCheckForm({ ...checkForm, quantity: event.target.value })} required error={checkErrors.quantity} min="1" step="1" />
        <div className="form-actions"><button className="btn btn-primary" disabled={checkBusy}>{checkBusy ? 'Checking…' : 'Check stock'}</button></div>
      </form>
      {checkFeedback?.error && <div className="inventory-feedback error" role="alert">{checkFeedback.error}</div>}
      {checkFeedback && !checkFeedback.error && <div className={`inventory-result ${checkFeedback.available ? 'in-stock' : 'out-of-stock'}`} role="status">{checkFeedback.available ? <Check size={18} /> : <X size={18} />}<span className="inventory-result-text">{checkFeedback.available ? 'Stock is available.' : 'Insufficient stock.'} {checkFeedback.inventory.availableQuantity} available for {checkFeedback.inventory.skuCode}.</span></div>}
    </section>
  </main>
}
