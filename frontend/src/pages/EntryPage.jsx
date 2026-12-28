import React, { useEffect, useState } from 'react';
import { api, rupees, today } from '../api.js';
import CustomerSelect from '../components/CustomerSelect.jsx';
import EntryHistory from '../components/EntryHistory.jsx';

const EMPTY = { kg: '', rotis: '', pay: '', mode: 'CASH', kind: 'BALANCE', notes: '' };
const NEW_CUSTOMER = { name: '', phone: '', address: '', notes: '' };

// One form with every section: customer (existing or new), flour intake, rotis provided, payment. One Save.
export default function EntryPage() {
  const [customers, setCustomers] = useState([]);
  const [settings, setSettings] = useState({ price_per_roti: 0, rotis_per_kg: 20 });
  const [customerId, setCustomerId] = useState('');
  const [isNew, setIsNew] = useState(false);
  const [nc, setNc] = useState(NEW_CUSTOMER);
  const [date, setDate] = useState(today());
  const [price, setPrice] = useState('');
  const [f, setF] = useState(EMPTY);
  const [error, setError] = useState('');
  const [msg, setMsg] = useState('');
  const [saves, setSaves] = useState(0); // bumps after each save so the history reloads

  const load = () => Promise.all([api.customers(), api.settings()]).then(([c, s]) => {
    setCustomers(c);
    setSettings(s);
    setPrice((p) => (p === '' ? s.price_per_roti : p));
  }).catch((e) => setError(e.message));
  useEffect(() => { load(); }, []);

  const set = (k) => (e) => setF({ ...f, [k]: e.target.value });
  const setN = (k) => (e) => setNc({ ...nc, [k]: e.target.value });
  const c = isNew ? null : customers.find((x) => String(x.id) === String(customerId));

  // Live numbers for each card.
  const kg = Number(f.kg || 0);
  const rotisOwed = Math.floor(kg * settings.rotis_per_kg);
  const rotis = Number(f.rotis || 0);
  const billNow = rotis * Number(price || 0);
  const pay = Number(f.pay || 0);
  const pendingBefore = Number(c?.pending || 0);
  const pendingAfter = pendingBefore + billNow - pay;
  const owedAfter = Number(c?.rotis_remaining || 0) + rotisOwed - rotis;

  const submit = async (e) => {
    e.preventDefault();
    setError('');
    setMsg('');
    if (!f.kg && !f.rotis && !f.pay) { setError('Fill at least one card.'); return; }
    try {
      const saved = await api.saveEntry({
        customer_id: isNew ? null : Number(customerId),
        new_customer: isNew ? nc : null,
        date,
        notes: f.notes,
        flour_kg: f.kg ? kg : null,
        rotis_count: f.rotis ? rotis : null,
        price_per_roti: f.rotis ? Number(price) : null,
        payment_amount: f.pay ? pay : null,
        payment_mode: f.mode,
        payment_kind: f.kind,
      });
      setMsg(`Saved for ${saved.name} ✓`);
      setF(EMPTY);
      // A new customer becomes the selected existing one, so the next entry can follow straight away.
      setIsNew(false);
      setNc(NEW_CUSTOMER);
      setCustomerId(String(saved.id));
      setSaves((n) => n + 1);
      load();
    } catch (err) {
      setError(err.message);
    }
  };

  return (
    <>
    <form className="panel single-form" onSubmit={submit}>
      {/* ---- Customer ---- */}
      <div className="sf-head">
        <h3>👤 Customer</h3>
        <div className="kind-toggle small-toggle">
          <button type="button" className={!isNew ? 'on' : ''} onClick={() => setIsNew(false)}>Existing customer</button>
          <button type="button" className={isNew ? 'on' : ''} onClick={() => setIsNew(true)}>+ New customer</button>
        </div>
      </div>
      <div className="form grid">
        {isNew ? (
          <>
            <label>Name *<input value={nc.name} onChange={setN('name')} required maxLength={100} /></label>
            <label>Contact number *<input value={nc.phone} onChange={setN('phone')} required pattern="\+?[0-9]{10,13}"
              title="10 to 13 digits" inputMode="tel" /></label>
            <label>Address<input value={nc.address} onChange={setN('address')} maxLength={300} /></label>
            <label>Customer details<input value={nc.notes} onChange={setN('notes')} maxLength={500} /></label>
          </>
        ) : (
          <label>Customer *<CustomerSelect customers={customers} value={customerId} onChange={setCustomerId} required /></label>
        )}
        <label>Date *<input type="date" value={date} max={today()} onChange={(e) => setDate(e.target.value)} required /></label>
        <label>Entry notes<input value={f.notes} onChange={set('notes')} maxLength={300} /></label>
      </div>
      {c && (
        <p className="sf-status">
          Owed <b>{c.rotis_remaining}</b> rotis · Total <b>{rupees(c.total_amount)}</b> · Advance <b>{rupees(c.advance_paid)}</b>
          {' '}+ Paid later <b>{rupees(c.balance_paid)}</b> = Paid <b>{rupees(c.total_paid)}</b> · Remaining{' '}
          <b className={pendingBefore > 0 ? 'bad' : 'good'}>{rupees(pendingBefore)}</b>
        </p>
      )}

      {/* ---- Flour intake ---- */}
      <h3 className="sf-title">🌾 Flour Intake</h3>
      <div className="form grid">
        <label>Flour taken (kg)
          <input type="number" step="0.01" min="0.01" value={f.kg} onChange={set('kg')} placeholder="leave empty if none" />
        </label>
        <div className="calc">{kg} kg × {settings.rotis_per_kg} = <b>{rotisOwed} rotis</b> owed</div>
      </div>

      {/* ---- Rotis provided ---- */}
      <h3 className="sf-title">🫓 Rotis Provided</h3>
      <div className="form grid">
        <label>Rotis given
          <input type="number" min="1" value={f.rotis} onChange={set('rotis')} placeholder="leave empty if none" />
        </label>
        <label>Price per roti (₹)
          <input type="number" step="0.01" min="0" value={price} onChange={(e) => setPrice(e.target.value)} required />
        </label>
        <div className="calc">{rotis} × {rupees(price)} = <b>{rupees(billNow)}</b></div>
      </div>

      {/* ---- Payment ---- */}
      <h3 className="sf-title">💰 Payment</h3>
      <div className="form grid">
        <label>Payment type
          <div className="kind-toggle">
            <button type="button" className={f.kind === 'ADVANCE' ? 'on' : ''} onClick={() => setF({ ...f, kind: 'ADVANCE' })}>Advance</button>
            <button type="button" className={f.kind === 'BALANCE' ? 'on' : ''} onClick={() => setF({ ...f, kind: 'BALANCE' })}>Remaining payment</button>
          </div>
        </label>
        <label>{f.kind === 'ADVANCE' ? 'Advance amount (₹)' : 'Amount paid (₹)'}
          <input type="number" step="0.01" min="0.01" value={f.pay} onChange={set('pay')} placeholder="leave empty if none" />
        </label>
        <label>Mode
          <select value={f.mode} onChange={set('mode')}>
            <option value="CASH">Cash</option><option value="UPI">UPI</option><option value="OTHER">Other</option>
          </select>
        </label>
        {c && (
          <button type="button" className="btn fill-btn" onClick={() => setF({ ...f, pay: Math.max(pendingBefore + billNow, 0).toFixed(2) })}>
            Pay full remaining
          </button>
        )}
      </div>

      {/* ---- Totals + Save ---- */}
      <div className="bill sf-total">
        <div><span>Rotis owed after save</span><b>{c ? owedAfter : rotisOwed - rotis}</b></div>
        <div><span>Amount added now</span><b>{rupees(billNow)}</b></div>
        <div><span>{f.kind === 'ADVANCE' ? 'Advance now' : 'Paying now'}</span><b className="good">{rupees(pay)}</b></div>
        <div className="after"><span>Remaining after save</span>
          <b className={pendingAfter > 0 ? 'bad' : 'good'}>{pendingAfter < 0 ? `Advance ${rupees(-pendingAfter)}` : rupees(pendingAfter)}</b>
        </div>
      </div>
      <div className="form-actions save-row">
        <button className="btn primary big-btn">Save entry</button>
        {msg && <span className="ok">{msg}</span>}
      </div>
      {error && <div className="error">{error}</div>}
    </form>

    <h2 className="history-title">Saved entries</h2>
    <EntryHistory customers={customers} refreshKey={saves} onChanged={load} />
    </>
  );
}
