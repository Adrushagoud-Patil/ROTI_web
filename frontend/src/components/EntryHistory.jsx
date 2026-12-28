import React, { useCallback, useEffect, useState } from 'react';
import { api, rupees } from '../api.js';
import CustomerSelect from './CustomerSelect.jsx';
import Pager, { usePaged } from './Pager.jsx';

// Saved entries under the form, so wrong entries can be found and deleted. 15 rows per page.
const TABS = {
  flour: {
    label: '🌾 Flour intake', load: api.intakes, del: api.deleteIntake,
    head: ['Date', 'Customer', 'Flour (kg)', 'Rotis owed', 'Notes'],
    cells: (r) => [r.entry_date, r.customer_name, Number(r.flour_kg), r.rotis_expected, r.notes],
  },
  rotis: {
    label: '🫓 Rotis provided', load: api.deliveries, del: api.deleteDelivery,
    head: ['Date', 'Customer', 'Rotis', 'Price', 'Amount', 'Notes'],
    cells: (r) => [r.delivered_on, r.customer_name, r.rotis_count, rupees(r.price_per_roti), rupees(r.amount), r.notes],
  },
  payments: {
    label: '💰 Payments', load: api.payments, del: api.deletePayment,
    head: ['Date', 'Customer', 'Type', 'Paid now', 'Total amount', 'Paid till date', 'Remaining', 'Mode'],
    cells: (r) => [r.paid_on, r.customer_name, r.kind === 'ADVANCE' ? 'Advance' : 'Remaining payment', rupees(r.amount),
      rupees(r.bill_to_date), rupees(r.paid_to_date), rupees(r.remaining), r.mode],
  },
};

export default function EntryHistory({ customers, refreshKey, onChanged }) {
  const [tab, setTab] = useState('flour');
  const [filter, setFilter] = useState('');
  const [rows, setRows] = useState([]);
  const [error, setError] = useState('');
  const paged = usePaged(rows);
  const t = TABS[tab];

  const load = useCallback(() => {
    t.load(filter).then(setRows).catch((e) => setError(e.message));
  }, [t, filter]);
  useEffect(() => { load(); }, [load, refreshKey]);

  const remove = async (r) => {
    if (!confirm(`Delete this entry of ${r.customer_name}?`)) return;
    try {
      await t.del(r.id);
      load();
      onChanged();
    } catch (e) {
      setError(e.message);
    }
  };

  return (
    <section className="panel">
      <div className="panel-head">
        <div className="kind-toggle tabs3">
          {Object.entries(TABS).map(([k, v]) => (
            <button key={k} type="button" className={k === tab ? 'on' : ''} onClick={() => setTab(k)}>{v.label}</button>
          ))}
        </div>
        <CustomerSelect customers={customers} value={filter} onChange={setFilter} allLabel="All customers" />
      </div>
      {error && <div className="error">{error}</div>}
      <div className="table-wrap">
        <table>
          <thead><tr>{t.head.map((h) => <th key={h}>{h}</th>)}<th></th></tr></thead>
          <tbody>
            {rows.length === 0 && <tr><td colSpan={t.head.length + 1} className="muted center">No entries</td></tr>}
            {paged.pageRows.map((r) => (
              <tr key={r.id}>
                {t.cells(r).map((v, i) => <td key={i}>{v}</td>)}
                <td className="row-actions"><button type="button" className="btn small danger" onClick={() => remove(r)}>Delete</button></td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
      <Pager paged={paged} />
    </section>
  );
}
