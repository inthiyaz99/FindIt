import { useState } from 'react'
import { Link, NavLink, useNavigate } from 'react-router-dom'
import {
  Coffee,
  Compass,
  Heart,
  LayoutDashboard,
  LogOut,
  Menu,
  MessageSquare,
  PlusCircle,
  Search,
  ShieldCheck,
  User,
  X,
} from 'lucide-react'
import { useAuth } from '../hooks/useAuth'

export default function Navbar() {
  const { isAuthenticated, isAdmin, user, unreadCount, logout } = useAuth()
  const [menuOpen, setMenuOpen] = useState(false)
  const navigate = useNavigate()

  function handleLogout() {
    logout()
    setMenuOpen(false)
    navigate('/')
  }

  return (
    <header className="navbar">
      <div className="container navbar-inner">
        <Link to="/" className="brand" onClick={() => setMenuOpen(false)}>
          <span className="brand-mark">
            <Compass size={18} />
          </span>
          <span>FindIt</span>
        </Link>

        <ul className={`nav-links ${menuOpen ? 'open' : ''}`}>
          <li>
            <NavLink to="/" end className="nav-link" onClick={() => setMenuOpen(false)}>
              Home
            </NavLink>
          </li>
          <li>
            <NavLink to="/browse" className="nav-link" onClick={() => setMenuOpen(false)}>
              <Search size={15} /> Browse
            </NavLink>
          </li>
          <li>
            <NavLink to="/report" className="nav-link" onClick={() => setMenuOpen(false)}>
              <PlusCircle size={15} /> Report
            </NavLink>
          </li>
          <li>
            <NavLink to="/vibes" className="nav-link" onClick={() => setMenuOpen(false)}>
              <Heart size={15} /> Campus Vibes
            </NavLink>
          </li>
          <li>
            <NavLink to="/canteen" className="nav-link" onClick={() => setMenuOpen(false)}>
              <Coffee size={15} /> Canteen Dates
            </NavLink>
          </li>
          {isAuthenticated && (
            <>
              <li>
                <NavLink to="/messages" className="nav-link" onClick={() => setMenuOpen(false)}>
                  <MessageSquare size={15} />
                  Messages
                  {unreadCount > 0 && <span className="nav-badge">{unreadCount}</span>}
                </NavLink>
              </li>
              <li>
                <NavLink to="/dashboard" className="nav-link" onClick={() => setMenuOpen(false)}>
                  <LayoutDashboard size={15} /> Dashboard
                </NavLink>
              </li>
              {isAdmin && (
                <li>
                  <NavLink to="/admin" className="nav-link" onClick={() => setMenuOpen(false)}>
                    <ShieldCheck size={15} /> Admin
                  </NavLink>
                </li>
              )}
            </>
          )}
        </ul>

        <div className="nav-actions">
          {isAuthenticated ? (
            <>
              <Link to="/profile" className="btn btn-ghost btn-sm">
                <User size={15} /> {user?.fullName?.split(' ')[0] || 'Profile'}
              </Link>
              <button type="button" className="btn btn-secondary btn-sm" onClick={handleLogout}>
                <LogOut size={15} /> Logout
              </button>
            </>
          ) : (
            <>
              <Link to="/login" className="btn btn-ghost btn-sm">
                Login
              </Link>
              <Link to="/register" className="btn btn-primary btn-sm">
                Create Account
              </Link>
            </>
          )}
        </div>

        <button
          type="button"
          className="nav-mobile-toggle"
          onClick={() => setMenuOpen((prev) => !prev)}
          aria-label="Toggle navigation menu"
        >
          {menuOpen ? <X size={20} /> : <Menu size={20} />}
        </button>
      </div>
    </header>
  )
}
