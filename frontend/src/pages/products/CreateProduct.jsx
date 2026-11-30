import { useState } from 'react';
import { createProduct } from '../../api/productApi';
import ApiEndpoint from '../../components/common/ApiEndpoint';
import FormField from '../../components/common/FormField';
import ResponsePanel from '../../components/common/ResponsePanel';

const INITIAL = { skuCode: '', name: '', description: '', price: '' };

function validate(form) {
  const errors = {};
  if (!form.skuCode.trim()) errors.skuCode = 'SKU code is required to check inventory and place orders.';
  if (!form.name.trim()) errors.name = 'Product name is required.';
  if (!form.description.trim()) errors.description = 'Description is required.';
  if (form.price === '' || isNaN(Number(form.price)) || Number(form.price) <= 0)
    errors.price = 'Enter a valid positive price.';
  return errors;
}

export default function CreateProduct({ onCreated }) {
  const [form, setForm] = useState(INITIAL);
  const [errors, setErrors] = useState({});
  const [submitting, setSubmitting] = useState(false);
  const [response, setResponse] = useState(null); // { status, message, data }

  const handleChange = (e) => {
    const { name, value } = e.target;
    setForm((prev) => ({ ...prev, [name]: value }));
    if (errors[name]) setErrors((prev) => ({ ...prev, [name]: undefined }));
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    const errs = validate(form);
    if (Object.keys(errs).length > 0) {
      setErrors(errs);
      return;
    }

    setSubmitting(true);
    setResponse(null);

    try {
      const payload = {
        skuCode: form.skuCode.trim(),
        name: form.name.trim(),
        description: form.description.trim(),
        price: Number(form.price),
      };
      const data = await createProduct(payload);
      setResponse({ status: 'success', message: 'Product created successfully.', data });
      setForm(INITIAL);
      setErrors({});
      if (onCreated) onCreated();
    } catch (err) {
      setResponse({
        status: 'error',
        message: err.message || 'Failed to create product.',
        data: null,
      });
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div>
      <ApiEndpoint method="POST" path="/api/product" />
      <form className="form-card" onSubmit={handleSubmit} noValidate>
        <h2 className="form-section-heading">Create product</h2>

        <FormField
          label="SKU code"
          id="skuCode"
          value={form.skuCode}
          onChange={handleChange}
          placeholder="e.g. keyboard_001"
          required
          error={errors.skuCode}
        />

        <FormField
          label="Product name"
          id="name"
          value={form.name}
          onChange={handleChange}
          placeholder="e.g. Mechanical Keyboard"
          required
          error={errors.name}
        />
        <FormField
          label="Description"
          id="description"
          value={form.description}
          onChange={handleChange}
          placeholder="Brief product description"
          required
          multiline
          rows={3}
          error={errors.description}
        />
        <FormField
          label="Price"
          id="price"
          type="number"
          value={form.price}
          onChange={handleChange}
          placeholder="e.g. 4499"
          required
          min="0.01"
          step="0.01"
          error={errors.price}
        />

        <div className="form-actions">
          <button type="submit" className="btn btn-primary" disabled={submitting}>
            {submitting ? 'Creating…' : 'Create product'}
          </button>
          {!submitting && (
            <button
              type="button"
              className="btn btn-ghost"
              onClick={() => { setForm(INITIAL); setErrors({}); setResponse(null); }}
            >
              Clear
            </button>
          )}
        </div>
      </form>

      {response && (
        <div style={{ maxWidth: 520, marginTop: 24 }}>
          <ResponsePanel
            status={response.status}
            title={response.status === 'success' ? 'Product created' : 'Error'}
            message={response.message}
            json={response.data}
          />
        </div>
      )}
    </div>
  );
}
