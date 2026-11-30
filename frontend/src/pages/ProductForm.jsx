import { useState } from 'react';
import { PRODUCT_CATEGORIES } from '../api';

/** Used for both "add" and "edit". `initial` is a ProductResponse when editing. */
export default function ProductForm({ initial, onSubmit, onCancel }) {
  const months = initial?.warrantyMonths ?? 12;
  const useYears = initial ? months > 0 && months % 12 === 0 : false;
  const [f, setF] = useState({
    name: initial?.name ?? '',
    category: initial?.category ?? 'OTHER',
    brand: initial?.brand ?? '',
    model: initial?.model ?? '',
    purchaseDate: initial?.purchaseDate ?? '',
    purchasePrice: initial?.purchasePrice ?? '',
    duration: useYears ? months / 12 : months,
    unit: useYears ? 'years' : 'months',
    reminderEnabled: initial?.reminderEnabled ?? true,
  });
  const [error, setError] = useState('');
  const set = (k) => (e) => setF({ ...f, [k]: e.target.value });

  async function submit(e) {
    e.preventDefault();
    setError('');
    try {
      await onSubmit({
        name: f.name,
        category: f.category,
        brand: f.brand,
        model: f.model,
        purchaseDate: f.purchaseDate,
        purchasePrice: Number(f.purchasePrice),
        warrantyMonths: Number(f.duration) * (f.unit === 'years' ? 12 : 1),
        reminderEnabled: Boolean(f.reminderEnabled),
      });
    } catch (err) {
      setError(err.message);
    }
  }

  return (
    <form className="card form" onSubmit={submit}>
      <div className="row">
        <label>Product name<input required value={f.name} onChange={set('name')} /></label>
        <label>Category
          <select value={f.category} onChange={set('category')}>
            {PRODUCT_CATEGORIES.map((c) => <option key={c.value} value={c.value}>{c.label}</option>)}
          </select>
        </label>
      </div>
      <div className="row">
        <label>Brand<input value={f.brand} onChange={set('brand')} /></label>
        <label>Model<input value={f.model} onChange={set('model')} /></label>
      </div>
      <div className="row">
        <label>Purchase date<input type="date" required max={new Date().toLocaleDateString('en-CA')} value={f.purchaseDate} onChange={set('purchaseDate')} /></label>
        <label>Purchase price (₹)<input type="number" min="0" step="0.01" required value={f.purchasePrice} onChange={set('purchasePrice')} /></label>
      </div>
      <div className="row">
        <label>Warranty duration<input type="number" min="0" max="600" required value={f.duration} onChange={set('duration')} /></label>
        <label>Unit
          <select value={f.unit} onChange={set('unit')}><option value="months">Months</option><option value="years">Years</option></select>
        </label>
      </div>
      <label className="checkbox-row">
        <input type="checkbox" checked={f.reminderEnabled} onChange={(e) => setF({ ...f, reminderEnabled: e.target.checked })} />
        <span>Enable warranty expiry reminders</span>
      </label>
      {error && <div className="error">{error}</div>}
      <div className="actions">
        <button className="btn">{initial ? 'Save changes' : 'Add product'}</button>
        <button type="button" className="btn ghost" onClick={onCancel}>Cancel</button>
      </div>
    </form>
  );
}
