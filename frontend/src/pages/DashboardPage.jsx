import React, { useEffect, useState } from 'react';
import { api, rupees, sum } from '../api.js';
import Pager, { usePaged } from '../components/Pager.jsx';

export default function DashboardPage() {
  const [dash, setDash] = useState(null);
  const [customers, setCustomers] = useState([]);
  const [error, setError] = useState('');
  const paged = usePaged(customers); // hooks must run before any early return

  useEffect(() => {
    Promise.all([api.dashboard(), api.customers()])
      .then(([d, c]) => { setDash(d); setCustomers(c); })
      .catch((e) => setError(e.message));
  }, []);

  if (error) return <div className="error">{error}</div>;
  if (!dash) return <p className="muted">Loading…</p>;
  const t = dash.totals;
  const remaining = Number(t.rotis_expected) - Number(t.rotis_provided);

  const totalAmount = Number(t.total_amount);
  const collectedPct = totalAmount > 0 ? Math.min(100, Math.round((Number(t.total_paid) / totalAmount) * 100)) : 0;

  const moneyCards = [
    { label: 'Total amount', icon: '🧾', value: rupees(t.total_amount), sub: `${t.customers} customers`, tone: 'amount' },
    { label: 'Total paid', icon: '✅', value: rupees(t.total_paid),
      sub: `Advance ${rupees(t.advance_paid)} + later ${rupees(Number(t.total_paid) - Number(t.advance_paid))}`, tone: 'paid' },
    { label: 'Remaining amount', icon: '⏳', value: rupees(t.total_pending), sub: 'Still to collect', tone: 'due' },
  ];
  const rotiCards = [
    { label: 'Flour taken', icon: '🌾', value: `${Number(t.flour_kg_taken)} kg`, sub: `Today: ${Number(t.today_flour_kg)} kg` },
    { label: 'Rotis owed (from flour)', icon: '📦', value: Number(t.rotis_expected), sub: `Still to give: ${remaining}` },
    { label: 'Rotis provided', icon: '🫓', value: Number(t.rotis_provided), sub: `Today: ${Number(t.today_rotis)}` },
  ];

  return (
    <>
      <div className="price-note">
        Current price: <b>{rupees(dash.settings.price_per_roti)}</b> per roti · 1 kg flour = <b>{dash.settings.rotis_per_kg}</b> rotis
        <a href="#price">Change</a>
      </div>

      <div className="cards money">
        {moneyCards.map((c) => (
          <div key={c.label} className={`card ${c.tone}`}>
            <div className="card-top"><span className="card-label">{c.label}</span><span className="card-icon">{c.icon}</span></div>
            <div className="card-value">{c.value}</div>
            <div className="card-sub">{c.sub}</div>
          </div>
        ))}
      </div>

      <div className="collected">
        <div className="collected-text">Collected <b>{collectedPct}%</b> of total amount</div>
        <div className="bar"><div style={{ width: `${collectedPct}%` }} /></div>
      </div>

      <div className="cards">
        {rotiCards.map((c) => (
          <div key={c.label} className="card light">
            <div className="card-top"><span className="card-label">{c.label}</span><span className="card-icon">{c.icon}</span></div>
            <div className="card-value">{c.value}</div>
            <div className="card-sub">{c.sub}</div>
          </div>
        ))}
      </div>

      <section className="panel">
        <div className="panel-head">
          <h2>Customer balances</h2>
          <a className="btn excel" href="/api/export/excel">⬇ Export Excel</a>
        </div>
        {customers.length === 0 ? <p className="muted">No customers yet. Add one in the <a href="#entry">Entry Form</a>.</p> : (
          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>Customer</th><th>Phone</th><th className="num">Flour (kg)</th><th className="num">Rotis owed</th>
                  <th className="num">Provided</th><th className="num">Rotis left</th><th className="num">Amount</th>
                  <th className="num">Advance</th><th className="num">Paid later</th>
                  <th className="num">Total paid</th><th className="num">Remaining</th>
                </tr>
              </thead>
              <tbody>
                {paged.pageRows.map((c) => {
                  const pending = Number(c.pending);
                  return (
                    <tr key={c.id}>
                      <td><b>{c.name}</b></td><td>{c.phone}</td>
                      <td className="num">{Number(c.flour_kg)}</td><td className="num">{c.rotis_expected}</td>
                      <td className="num">{c.rotis_provided}</td><td className="num">{c.rotis_remaining}</td>
                      <td className="num">{rupees(c.total_amount)}</td>
                      <td className="num">{rupees(c.advance_paid)}</td><td className="num">{rupees(c.balance_paid)}</td>
                      <td className="num">{rupees(c.total_paid)}</td>
                      <td className={`num ${pending > 0 ? 'bad' : 'good'}`}>
                        {pending < 0 ? `Advance ${rupees(-pending)}` : rupees(pending)}
                      </td>
                    </tr>
                  );
                })}
              </tbody>
              <tfoot>
                <tr>
                  <td colSpan={2}>Total</td>
                  <td className="num">{sum(customers, 'flour_kg')}</td><td className="num">{sum(customers, 'rotis_expected')}</td>
                  <td className="num">{sum(customers, 'rotis_provided')}</td><td className="num">{sum(customers, 'rotis_remaining')}</td>
                  <td className="num">{rupees(sum(customers, 'total_amount'))}</td>
                  <td className="num">{rupees(sum(customers, 'advance_paid'))}</td><td className="num">{rupees(sum(customers, 'balance_paid'))}</td>
                  <td className="num">{rupees(sum(customers, 'total_paid'))}</td>
                  <td className="num">{rupees(t.total_pending)}</td>
                </tr>
              </tfoot>
            </table>
          </div>
        )}
        <Pager paged={paged} />
      </section>
    </>
  );
}
