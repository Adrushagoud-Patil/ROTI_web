import React from 'react';

// Dropdown of customers, shown as "Name (phone)".
export default function CustomerSelect({ customers, value, onChange, required, allLabel }) {
  return (
    <select value={value} onChange={(e) => onChange(e.target.value)} required={required}>
      <option value="">{allLabel || '— choose customer —'}</option>
      {customers.map((c) => (
        <option key={c.id} value={c.id}>{c.name} ({c.phone})</option>
      ))}
    </select>
  );
}
