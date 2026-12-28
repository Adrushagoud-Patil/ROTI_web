import React, { useEffect, useState } from 'react';
import DashboardPage from './pages/DashboardPage.jsx';
import PricePage from './pages/PricePage.jsx';
import EntryPage from './pages/EntryPage.jsx';

// Three sections: Dashboard, Entry Form (one form for everything), Set Price. The page name lives in the URL hash (#entry), so refresh and Back work.
const PAGES = [
  { id: 'dashboard', label: 'Dashboard', icon: '📊', Page: DashboardPage },
  { id: 'entry', label: 'Entry Form', icon: '📝', Page: EntryPage },
  { id: 'price', label: 'Set Price', icon: '₹', Page: PricePage },
];

const current = () => PAGES.find((p) => '#' + p.id === window.location.hash) || PAGES[0];

export default function App() {
  const [page, setPage] = useState(current);

  useEffect(() => {
    const onHash = () => setPage(current());
    window.addEventListener('hashchange', onHash);
    return () => window.removeEventListener('hashchange', onHash);
  }, []);

  const { Page } = page;
  return (
    <div className="layout">
      <nav>
        <div className="brand">🫓 Roti Ledger</div>
        {PAGES.map((p) => (
          <a key={p.id} href={'#' + p.id} className={p.id === page.id ? 'active' : ''}>
            <span className="icon">{p.icon}</span>{p.label}
          </a>
        ))}
        <a className="export" href="/api/export/excel">⬇ Export Excel</a>
      </nav>
      <main>
        <h1>{page.label}</h1>
        <Page />
      </main>
    </div>
  );
}
