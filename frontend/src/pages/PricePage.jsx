import React, { useEffect, useState } from 'react';
import { api, rupees } from '../api.js';

// The main control: price of one roti, and how many rotis 1 kg of flour gives.
// A new price applies to new entries only; entries already saved keep their own price.
export default function PricePage() {
  const [price, setPrice] = useState('');
  const [perKg, setPerKg] = useState('');
  const [saved, setSaved] = useState(null);
  const [msg, setMsg] = useState('');
  const [error, setError] = useState('');

  useEffect(() => {
    api.settings().then((s) => {
      setSaved(s);
      setPrice(s.price_per_roti);
      setPerKg(s.rotis_per_kg);
    }).catch((e) => setError(e.message));
  }, []);

  const save = async (e) => {
    e.preventDefault();
    setError('');
    try {
      const s = await api.saveSettings({ price_per_roti: Number(price), rotis_per_kg: Number(perKg) });
      setSaved(s);
      setMsg('Saved ✓ New entries will use this price.');
    } catch (err) {
      setError(err.message);
    }
  };

  return (
    <section className="panel narrow">
      {saved && (
        <p className="current">Now: <b>{rupees(saved.price_per_roti)}</b> per roti · 1 kg = <b>{saved.rotis_per_kg}</b> rotis</p>
      )}
      <form className="form" onSubmit={save}>
        <label>Price for 1 roti (₹)
          <input className="big" type="number" step="0.01" min="0" value={price} onChange={(e) => setPrice(e.target.value)} required />
        </label>
        <label>Rotis from 1 kg flour
          <input className="big" type="number" min="1" max="200" value={perKg} onChange={(e) => setPerKg(e.target.value)} required />
        </label>
        <div className="total">1 kg flour = {perKg || 0} rotis = <b>{rupees((perKg || 0) * (price || 0))}</b></div>
        {error && <div className="error">{error}</div>}
        {msg && <div className="ok">{msg}</div>}
        <button className="btn primary">Set amount</button>
      </form>
      <p className="muted">Changing the price does not change old entries. Each entry keeps the price it was saved with.</p>
    </section>
  );
}
