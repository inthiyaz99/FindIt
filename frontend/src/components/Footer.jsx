import { Link } from 'react-router-dom'
import { Compass } from 'lucide-react'

export default function Footer() {
  return (
    <footer className="footer">
      <div className="container footer-inner">
        <div style={{ display: 'flex', alignItems: 'center', gap: 10 }}>
          <span className="brand-mark" style={{ width: 28, height: 28 }}>
            <Compass size={15} />
          </span>
          <div>
            <div style={{ fontWeight: 600, fontSize: '0.95rem', color: 'var(--bg-navy)' }}>
              FindIt
            </div>
            <div style={{ fontSize: '0.8rem', color: 'var(--text-muted)' }}>
              Community Lost &amp; Found Recovery Platform
            </div>
          </div>
        </div>

        <nav className="footer-links" aria-label="Footer navigation">
          <Link to="/">Home</Link>
          <Link to="/browse">Browse Items</Link>
          <Link to="/report?type=LOST">Report Lost</Link>
          <Link to="/report?type=FOUND">Report Found</Link>
          <Link to="/vibes">Campus Vibes</Link>
          <Link to="/canteen">Canteen Dates</Link>
          <Link to="/dashboard">Dashboard</Link>
          <Link to="/messages">Messages</Link>
        </nav>

        <div style={{ fontSize: '0.8rem', color: 'var(--text-muted)' }}>
          &copy; {new Date().getFullYear()} FindIt. Built for safe item recovery.
        </div>
      </div>
    </footer>
  )
}
