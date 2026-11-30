import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { api, money } from '../api';
import { StatusBadge } from './Products.jsx';

export default function Dashboard() {
  const [d, setD] = useState(null);
  const [error, setError] = useState('');
  const [report, setReport] = useState(null);
  const [reportBusy, setReportBusy] = useState(false);
  const [reminderResult, setReminderResult] = useState(null);
  const [reminderBusy, setReminderBusy] = useState(false);

  const load = () => api.dashboard().then(setD).catch((e) => setError(e.message));
  useEffect(() => { load(); }, []);

  async function generateReport() {
    setError('');
    setReportBusy(true);
    try {
      const started = await api.startExpenseReport();
      for (let i = 0; i < 20; i++) {
        const res = await api.getReport(started.reportId);
        if (res.status === 'COMPLETED') {
          setReport(res);
          load();
          return;
        }
        await new Promise((r) => setTimeout(r, 150));
      }
      setError('Report is still processing. Please try again.');
    } catch (e) {
      setError(e.message);
    } finally {
      setReportBusy(false);
    }
  }

  async function triggerReminders() {
    setError('');
    setReminderBusy(true);
    try {
      const res = await api.runReminders();
      setReminderResult(res);
      load();
    } catch (e) {
      setError(e.message);
    } finally {
      setReminderBusy(false);
    }
  }

  if (error && !d) return <div className="error">{error}</div>;
  if (!d) return <p className="muted">Loading…</p>;

  const ratio = d.totalPurchase > 0 ? ((d.totalRepair / d.totalPurchase) * 100).toFixed(1) : '0.0';
  const categoryEntries = Object.entries(d.expenseByCategory || {});

  return (
    <>
      <div className="toolbar">
        <h2>Dashboard</h2>
        <div className="grow" />
        <button className="btn ghost" disabled={reminderBusy} onClick={triggerReminders}>
          {reminderBusy ? 'Processing…' : 'Run reminders'}
        </button>
        <button className="btn" disabled={reportBusy} onClick={generateReport}>
          {reportBusy ? 'Generating…' : 'Generate expense report'}
        </button>
      </div>

      {error && <div className="error">{error}</div>}

      <div className="grid">
        <Stat label="Products" value={d.totalProducts} />
        <Stat label="Active warranties" value={d.active} tone="green" />
        <Stat label="Expiring soon" value={d.expiringSoon} tone="amber" />
        <Stat label="Expired" value={d.expired} tone="red" />
        <Stat label="Total purchases" value={money(d.totalPurchase)} />
        <Stat label="Total repairs" value={money(d.totalRepair)} sub={`${ratio}% of purchase value`} />
      </div>

      {reminderResult && (
        <div className="card">
          <strong>Reminder check completed:</strong> {reminderResult.processedCount} expiring reminder(s) processed.
          {reminderResult.messages.length > 0 && (
            <ul className="list">
              {reminderResult.messages.map((m, idx) => <li key={idx}><span>{m}</span></li>)}
            </ul>
          )}
        </div>
      )}

      {report && (
        <div className="card">
          <div className="between">
            <strong>Expense Report (#{report.reportCounter})</strong>
            <span className="muted small">Total repair: {money(report.totalRepair)}</span>
          </div>
          <pre className="report-box">{report.textReport}</pre>
        </div>
      )}

      <h3>Warranties expiring within 30 days</h3>
      {d.expiringProducts.length === 0 ? <p className="muted">Nothing expiring soon 🎉</p> : (
        <ul className="list">
          {d.expiringProducts.map((p) => (
            <li key={p.id}><Link to={`/products/${p.id}`}>{p.name}</Link><span>{p.remainingText} ({p.daysRemaining} days left)</span></li>
          ))}
        </ul>
      )}

      <h3>Highest repair spend</h3>
      {d.topRepairProducts.length === 0 ? <p className="muted">No repairs recorded yet.</p> : (
        <table>
          <thead><tr><th>Product</th><th>Status</th><th>Purchase</th><th>Repairs</th><th>% of price</th></tr></thead>
          <tbody>
            {d.topRepairProducts.map((p) => (
              <tr key={p.id}>
                <td><Link to={`/products/${p.id}`}>{p.name}</Link></td>
                <td><StatusBadge status={p.status} /></td>
                <td>{money(p.purchasePrice)}</td>
                <td>{money(p.totalRepairCost)}</td>
                <td className={p.repairPercentOfPrice >= 50 ? 'red' : ''}>{p.repairPercentOfPrice}%</td>
              </tr>
            ))}
          </tbody>
        </table>
      )}

      {categoryEntries.length > 0 && (
        <>
          <h3>Repair spend by category</h3>
          <div className="grid">
            {categoryEntries.map(([cat, amt]) => (
              <Stat key={cat} label={cat} value={money(amt)} />
            ))}
          </div>
        </>
      )}

      {(d.uniqueBrands?.length > 0 || d.recentActivities?.length > 0) && (
        <div className="row kv">
          {d.uniqueBrands?.length > 0 && (
            <div className="card" style={{ flex: 1 }}>
              <strong>Brands tracked</strong>
              <p className="muted small">{d.uniqueBrands.join(', ')}</p>
            </div>
          )}
          {d.recentActivities?.length > 0 && (
            <div className="card" style={{ flex: 1 }}>
              <strong>Recent activity</strong>
              <ul className="list">
                {d.recentActivities.map((a, i) => <li key={i}><span className="small">{a}</span></li>)}
              </ul>
            </div>
          )}
        </div>
      )}
    </>
  );
}

function Stat({ label, value, sub, tone }) {
  return (
    <div className={`card stat ${tone || ''}`}>
      <div className="muted">{label}</div>
      <div className="big">{value}</div>
      {sub && <div className="muted small">{sub}</div>}
    </div>
  );
}
