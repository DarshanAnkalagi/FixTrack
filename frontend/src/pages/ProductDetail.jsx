import { useCallback, useEffect, useState } from 'react';
import { useNavigate, useParams } from 'react-router-dom';
import { api, money, REPAIR_STATUSES } from '../api';
import ProductForm from './ProductForm.jsx';
import { StatusBadge } from './Products.jsx';

const emptyRepair = { repairDate: '', description: '', serviceCentre: '', cost: '', status: 'REPORTED' };

export default function ProductDetail() {
  const { id } = useParams();
  const nav = useNavigate();
  const [product, setProduct] = useState(null);
  const [repairs, setRepairs] = useState([]);
  const [receipts, setReceipts] = useState([]);
  const [usage, setUsage] = useState(null);
  const [editing, setEditing] = useState(false);
  const [repair, setRepair] = useState(emptyRepair);
  const [error, setError] = useState('');

  const load = useCallback(async () => {
    try {
      const [p, r, rc, u] = await Promise.all([
        api.product(id), api.repairs(id), api.receipts(id), api.storageUsage()
      ]);
      setProduct(p); setRepairs(r); setReceipts(rc); setUsage(u);
    } catch (e) { setError(e.message); }
  }, [id]);
  useEffect(() => { load(); }, [load]);

  const run = (fn) => async (...a) => { setError(''); try { await fn(...a); } catch (e) { setError(e.message); } };

  const saveEdit = async (body) => { await api.updateProduct(id, body); setEditing(false); load(); };
  const remove = run(async () => {
    if (!window.confirm('Delete this product with all its repairs and receipts?')) return;
    await api.deleteProduct(id);
    nav('/products');
  });
  const addRepair = run(async (e) => {
    e.preventDefault();
    await api.addRepair(id, { ...repair, cost: Number(repair.cost) });
    setRepair(emptyRepair);
    load();
  });
  const updateRepairStatus = run(async (rid, nextStatus) => {
    await api.updateRepair(rid, { status: nextStatus });
    load();
  });
  const delRepair = run(async (rid) => { await api.deleteRepair(rid); load(); });
  const upload = run(async (e) => {
    const file = e.target.files[0];
    if (!file) return;
    await api.uploadReceipt(id, file);
    e.target.value = '';
    load();
  });
  const delReceipt = run(async (rid) => { await api.deleteReceipt(rid); load(); });

  if (!product) return error ? <div className="error">{error}</div> : <p className="muted">Loading…</p>;
  const setR = (k) => (e) => setRepair({ ...repair, [k]: e.target.value });

  return (
    <>
      {error && <div className="error">{error}</div>}

      {editing ? (
        <ProductForm initial={product} onSubmit={saveEdit} onCancel={() => setEditing(false)} />
      ) : (
        <div className="card">
          <div className="between">
            <h2>{product.name}</h2>
            <StatusBadge status={product.status} />
          </div>
          <div className="muted">{[product.categoryLabel, product.brand, product.model].filter(Boolean).join(' · ')}</div>
          <div className="grid kv">
            <div><span className="muted">Purchased</span><br />{product.purchaseDate}</div>
            <div><span className="muted">Price</span><br />{money(product.purchasePrice)}</div>
            <div><span className="muted">Warranty</span><br />{product.warrantyMonths} months</div>
            <div><span className="muted">Expires</span><br />{product.expiryDate}{product.status !== 'EXPIRED' && ` (${product.remainingText})`}</div>
            <div><span className="muted">Reminders</span><br />{product.reminderEnabled ? 'Enabled' : 'Disabled'}</div>
            <div><span className="muted">Repair spend</span><br />{money(product.totalRepairCost)} ({product.repairPercentOfPrice}% of price)</div>
          </div>
          {product.repairPercentOfPrice >= 50 && (
            <div className="warn">Repairs have cost over half the purchase price. Consider replacing this product.</div>
          )}
          <div className="actions">
            <button className="btn" onClick={() => setEditing(true)}>Edit</button>
            <button className="btn danger" onClick={remove}>Delete</button>
          </div>
        </div>
      )}

      <h3>Receipts</h3>
      <div className="card">
        <input type="file" accept="application/pdf,image/png,image/jpeg" onChange={upload} />
        <p className="muted small">
          PDF, PNG or JPG, up to {usage ? Math.round(usage.maxFileBytes / (1024 * 1024)) : 2} MB.
          {usage && (
            <> Account usage: <strong>{usage.documentCount} / {usage.maxDocumentsPerUser}</strong> receipts ({(usage.usedBytes / (1024 * 1024)).toFixed(2)} MB / {Math.round(usage.maxBytesPerUser / (1024 * 1024))} MB).</>
          )}
        </p>
        {receipts.length === 0 ? <p className="muted">No receipts uploaded.</p> : (
          <ul className="list">
            {receipts.map((r) => (
              <li key={r.id}>
                <span>{r.originalName} <span className="muted small">({Math.ceil(r.size / 1024)} KB)</span></span>
                <span className="actions">
                  <button className="btn ghost" onClick={run(() => api.openReceipt(r.id))}>View</button>
                  <button className="btn ghost" onClick={() => delReceipt(r.id)}>Delete</button>
                </span>
              </li>
            ))}
          </ul>
        )}
      </div>

      <h3>Repair history</h3>
      <form className="card form" onSubmit={addRepair}>
        <div className="row">
          <label>Date<input type="date" required max={new Date().toLocaleDateString('en-CA')} value={repair.repairDate} onChange={setR('repairDate')} /></label>
          <label>Cost (₹)<input type="number" min="0" step="0.01" required value={repair.cost} onChange={setR('cost')} /></label>
          <label>Status
            <select value={repair.status} onChange={setR('status')}>
              {REPAIR_STATUSES.map((s) => <option key={s.value} value={s.value}>{s.label}</option>)}
            </select>
          </label>
        </div>
        <div className="row">
          <label>Service centre<input value={repair.serviceCentre} onChange={setR('serviceCentre')} /></label>
          <label>Description<input value={repair.description} onChange={setR('description')} /></label>
        </div>
        <div className="actions"><button className="btn">Add repair</button></div>
      </form>

      {repairs.length === 0 ? <p className="muted">No repairs recorded.</p> : (
        <table>
          <thead><tr><th>Date</th><th>Description</th><th>Service centre</th><th>Status</th><th>Cost</th><th /></tr></thead>
          <tbody>
            {repairs.map((r) => (
              <tr key={r.id}>
                <td>{r.repairDate}</td>
                <td>{r.description}</td>
                <td>{r.serviceCentre}</td>
                <td>
                  <select aria-label={`Repair status ${r.id}`} value={r.status}
                          onChange={(e) => updateRepairStatus(r.id, e.target.value)}>
                    {REPAIR_STATUSES.map((s) => <option key={s.value} value={s.value}>{s.label}</option>)}
                  </select>
                </td>
                <td>{money(r.cost)}</td>
                <td><button className="btn ghost" onClick={() => delRepair(r.id)}>Delete</button></td>
              </tr>
            ))}
          </tbody>
        </table>
      )}
    </>
  );
}
