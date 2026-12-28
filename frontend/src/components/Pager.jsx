import React, { useEffect, useState } from 'react';

export const PAGE_SIZE = 15;

// Splits rows into pages of 15. Goes back to page 1 when the list changes (new filter, new entry).
export function usePaged(rows, size = PAGE_SIZE) {
  const [page, setPage] = useState(1);
  const pages = Math.max(1, Math.ceil(rows.length / size));

  // Reset only when the list really changes (count or first row), not on every re-render.
  const listKey = `${rows.length}:${rows[0]?.id ?? ''}`;
  useEffect(() => { setPage(1); }, [listKey]);

  const safe = Math.min(page, pages);
  const start = (safe - 1) * size;
  return { pageRows: rows.slice(start, start + size), page: safe, pages, setPage, start, total: rows.length, size };
}

// "Showing 16–30 of 42" plus Prev / page numbers / Next.
export default function Pager({ paged }) {
  const { page, pages, setPage, start, total, pageRows } = paged;
  if (total === 0) return null;

  // Show at most 7 page buttons around the current page.
  const first = Math.max(1, Math.min(page - 3, pages - 6));
  const numbers = Array.from({ length: Math.min(7, pages) }, (_, i) => first + i);

  return (
    <div className="pager">
      <span className="muted">Showing {start + 1}–{start + pageRows.length} of {total}</span>
      <div className="pager-buttons">
        <button className="btn small" disabled={page === 1} onClick={() => setPage(page - 1)}>‹ Prev</button>
        {numbers.map((n) => (
          <button key={n} className={`btn small ${n === page ? 'current' : ''}`} onClick={() => setPage(n)}>{n}</button>
        ))}
        <button className="btn small" disabled={page === pages} onClick={() => setPage(page + 1)}>Next ›</button>
      </div>
    </div>
  );
}
