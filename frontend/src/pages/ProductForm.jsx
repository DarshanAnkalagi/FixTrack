import { useState } from 'react';
import { api, PRODUCT_CATEGORIES } from '../api';

const METHOD_LABELS = {
  GEMINI_AI: 'Gemini Multimodal AI',
  LOCAL_PDF_PARSER: 'Smart PDF Parser',
  LOCAL_OCR_PARSER: 'Smart Image OCR',
  MANUAL_FALLBACK: 'Manual Entry',
};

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
  const [scannedFile, setScannedFile] = useState(null);
  const [attachReceipt, setAttachReceipt] = useState(true);
  const [scanning, setScanning] = useState(false);
  const [scanInfo, setScanInfo] = useState(null);
  const [missingFields, setMissingFields] = useState([]);
  const [error, setError] = useState('');

  const set = (k) => (e) => {
    setF({ ...f, [k]: e.target.value });
  };

  const isMissing = (label) => missingFields.includes(label);

  async function handleReceiptScan(e) {
    const file = e.target.files?.[0];
    if (!file) return;
    setError('');
    setScanning(true);
    setScanInfo(null);
    setMissingFields([]);
    try {
      const res = await api.extractReceipt(file);
      const extractedMonths = res.warrantyMonths;
      const preferYears = extractedMonths != null && extractedMonths > 0 && extractedMonths % 12 === 0;

      setF((prev) => ({
        ...prev,
        name: res.name ?? prev.name,
        category: res.category ?? prev.category,
        brand: res.brand ?? '',
        model: res.model ?? '',
        purchaseDate: res.purchaseDate ?? '',
        purchasePrice: res.purchasePrice != null ? String(res.purchasePrice) : '',
        duration: extractedMonths != null ? (preferYears ? extractedMonths / 12 : extractedMonths) : '',
        unit: extractedMonths != null ? (preferYears ? 'years' : 'months') : 'months',
      }));
      setScannedFile(file);
      setMissingFields(res.missingFields || []);
      setScanInfo({
        method: METHOD_LABELS[res.extractionMethod] || res.extractionMethod,
        isOfflineOcr: res.extractionMethod === 'LOCAL_OCR_PARSER' || res.extractionMethod === 'MANUAL_FALLBACK',
        summary: res.summary,
        hasMissing: (res.missingFields || []).length > 0,
      });
    } catch (err) {
      setError(err.message);
      setScannedFile(null);
    } finally {
      setScanning(false);
    }
  }

  async function submit(e) {
    e.preventDefault();
    setError('');
    try {
      await onSubmit(
        {
          name: f.name,
          category: f.category,
          brand: f.brand,
          model: f.model,
          purchaseDate: f.purchaseDate,
          purchasePrice: Number(f.purchasePrice),
          warrantyMonths: Number(f.duration) * (f.unit === 'years' ? 12 : 1),
          reminderEnabled: Boolean(f.reminderEnabled),
        },
        !initial && attachReceipt ? scannedFile : null
      );
    } catch (err) {
      setError(err.message);
    }
  }

  return (
    <form className="card form" onSubmit={submit}>
      {!initial && (
        <div className="scan-box">
          <div className="between">
            <div>
              <strong>Auto-fill from Receipt / Invoice (AI Scan)</strong>
              <p className="muted small" style={{ margin: '.2rem 0 0' }}>
                Upload a PDF, PNG, or JPG receipt (max 2 MB) to extract product details automatically. Any unreadable fields can be filled manually below.
              </p>
            </div>
            {scanning && <span className="scan-badge">Scanning…</span>}
          </div>
          <input
            type="file"
            accept="application/pdf,image/png,image/jpeg"
            disabled={scanning}
            onChange={handleReceiptScan}
          />
          {scannedFile && (
            <label className="checkbox-row small">
              <input
                type="checkbox"
                checked={attachReceipt}
                onChange={(e) => setAttachReceipt(e.target.checked)}
              />
              <span>Also save <strong>{scannedFile.name}</strong> as this product&apos;s receipt</span>
            </label>
          )}
          {scanInfo && (
            <div className={scanInfo.hasMissing ? 'warn' : 'success-box'} style={{ marginTop: '.25rem' }}>
              <strong>{scanInfo.method}:</strong> {scanInfo.summary}
              {scanInfo.isOfflineOcr && (
                <div className="muted small" style={{ marginTop: '.25rem' }}>
                  Note: Offline OCR reads printed text; handwritten paper bills need <code>GEMINI_API_KEY</code> set for Gemini AI Vision.
                </div>
              )}
            </div>
          )}
        </div>
      )}

      <div className="row">
        <label>Product name
          <input
            required
            className={isMissing('Product name') && !f.name ? 'input-missing' : ''}
            value={f.name}
            onChange={set('name')}
          />
        </label>
        <label>Category
          <select value={f.category} onChange={set('category')}>
            {PRODUCT_CATEGORIES.map((c) => <option key={c.value} value={c.value}>{c.label}</option>)}
          </select>
        </label>
      </div>
      <div className="row">
        <label>Brand
          <input
            className={isMissing('Brand') && !f.brand ? 'input-missing' : ''}
            value={f.brand}
            onChange={set('brand')}
          />
        </label>
        <label>Model
          <input
            className={isMissing('Model') && !f.model ? 'input-missing' : ''}
            value={f.model}
            onChange={set('model')}
          />
        </label>
      </div>
      <div className="row">
        <label>Purchase date
          <input
            type="date"
            required
            className={isMissing('Purchase date') && !f.purchaseDate ? 'input-missing' : ''}
            max={new Date().toLocaleDateString('en-CA')}
            value={f.purchaseDate}
            onChange={set('purchaseDate')}
          />
        </label>
        <label>Purchase price (₹)
          <input
            type="number"
            min="0"
            step="0.01"
            required
            className={isMissing('Purchase price') && f.purchasePrice === '' ? 'input-missing' : ''}
            value={f.purchasePrice}
            onChange={set('purchasePrice')}
          />
        </label>
      </div>
      <div className="row">
        <label>Warranty duration
          <input
            type="number"
            min="0"
            max="600"
            required
            className={isMissing('Warranty duration') && f.duration === '' ? 'input-missing' : ''}
            value={f.duration}
            onChange={set('duration')}
          />
        </label>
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
        <button className="btn" disabled={scanning}>{initial ? 'Save changes' : 'Add product'}</button>
        <button type="button" className="btn ghost" onClick={onCancel}>Cancel</button>
      </div>
    </form>
  );
}
