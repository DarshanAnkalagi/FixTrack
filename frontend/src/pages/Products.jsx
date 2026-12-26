import { useCallback, useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { api, money, PRODUCT_CATEGORIES } from '../api';
import ProductForm from './ProductForm.jsx';

const LABEL = { ACTIVE: 'Active', EXPIRING_SOON: 'Expiring soon', EXPIRED: 'Expired' };
export const StatusBadge = ({ status }) => <span className={`badge ${status}`}>{LABEL[status] ?? status}</span>;

export default function Products() {
  const [items, setItems] = useState(null);
  const [adding, setAdding] = useState(false);
  const [status, setStatus] = useState('ALL');
  const [category, setCategory] = useState('ALL');
  const [sort, setSort] = useState('newest');
  const [error, setError] = useState('');

  const load = useCallback(() => {
    setError('');
    api.products({ status, category, sort })
      .then(setItems)
      .catch((e) => setError(e.message));
  }, [status, category, sort]);

  useEffect(() => { load(); }, [load]);

  async function create(body, receiptFile) {
    const created = await api.createProduct(body);
    if (receiptFile) {
      await api.uploadReceipt(created.id, receiptFile);
    }
    setAdding(false);
    load();
  }

  if (error) return <div className="error">{error}</div>;
  if (!items) return <p className="muted">Loading…</p>;

  return (
    <>
      <div className="toolbar">
        <h2>My products</h2>
        <div className="grow" />
        <select aria-label="Filter by status" value={status} onChange={(e) => setStatus(e.target.value)}>
          <option value="ALL">All statuses</option>
          <option value="ACTIVE">Active</option>
          <option value="EXPIRING_SOON">Expiring soon</option>
          <option value="EXPIRED">Expired</option>
        </select>
        <select aria-label="Filter by category" value={category} onChange={(e) => setCategory(e.target.value)}>
          <option value="ALL">All categories</option>
          {PRODUCT_CATEGORIES.map((c) => <option key={c.value} value={c.value}>{c.label}</option>)}
        </select>
        <select aria-label="Sort products" value={sort} onChange={(e) => setSort(e.target.value)}>
          <option value="newest">Newest added</option>
          <option value="purchaseDate">Purchase date</option>
          <option value="price">Highest price</option>
          <option value="repairCost">Highest repair cost</option>
        </select>
        <button className="btn" onClick={() => setAdding(true)}>+ Add product</button>
      </div>

      {adding && <ProductForm onSubmit={create} onCancel={() => setAdding(false)} />}

      {items.length === 0 ? <p className="muted">No products to show.</p> : (
        <div className="grid">
          {items.map((p) => (
            <Link to={`/products/${p.id}`} key={p.id} className="card product">
              <div className="between"><strong>{p.name}</strong><StatusBadge status={p.status} /></div>
              <div className="muted">{[p.brand, p.model].filter(Boolean).join(' · ') || p.categoryLabel}</div>
              <div className="small">Bought {p.purchaseDate} for {money(p.purchasePrice)}</div>
              <div className="small">
                {p.status === 'EXPIRED'
                  ? `Expired on ${p.expiryDate}`
                  : `${p.remainingText} (${p.daysRemaining} days left, until ${p.expiryDate})`}
              </div>
            </Link>
          ))}
        </div>
      )}
    </>
  );
}
