import { useEffect, useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import {
  ArrowRight,
  CheckCircle2,
  Coffee,
  Heart,
  Lock,
  MessageSquare,
  Search,
  ShieldCheck,
  Sparkles,
  Utensils,
} from 'lucide-react'
import { itemService } from '../services/itemService'
import { vibeService } from '../services/vibeService'
import { canteenService } from '../services/canteenService'
import { resolveAssetUrl } from '../services/apiClient'
import ItemCard from '../components/ItemCard'
import StatusBadge from '../components/StatusBadge'
import EmptyState from '../components/EmptyState'
import LoadingSpinner from '../components/LoadingSpinner'
import vibeMatchSvg from '../assets/campus-vibe-match.svg'
import canteenDateSvg from '../assets/campus-canteen-date.svg'
import lostFoundSvg from '../assets/campus-lost-found.svg'

export default function Home() {
  const [query, setQuery] = useState('')
  const [recentItems, setRecentItems] = useState([])
  const [recentVibes, setRecentVibes] = useState([])
  const [canteenSpots, setCanteenSpots] = useState([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const navigate = useNavigate()

  useEffect(() => {
    let active = true
    Promise.all([
      itemService.getRecentItems(),
      vibeService.browseProfiles({ size: 3 }).catch(() => ({ content: [] })),
      canteenService.listSpots().catch(() => []),
    ])
      .then(([itemsData, vibesData, spotsData]) => {
        if (!active) return
        setRecentItems(Array.isArray(itemsData) ? itemsData : [])
        setRecentVibes(Array.isArray(vibesData?.content) ? vibesData.content : [])
        setCanteenSpots(Array.isArray(spotsData) ? spotsData.slice(0, 2) : [])
      })
      .catch((err) => {
        if (active) setError(err.message || 'Unable to load recent items.')
      })
      .finally(() => {
        if (active) setLoading(false)
      })
    return () => {
      active = false
    }
  }, [])

  function handleSearch(e) {
    e.preventDefault()
    const trimmed = query.trim()
    navigate(trimmed ? `/browse?q=${encodeURIComponent(trimmed)}` : '/browse')
  }

  return (
    <div>
      {/* Hero */}
      <section className="hero">
        <div className="container hero-inner">
          <div className="hero-eyebrow">
            <ShieldCheck size={15} /> Campus Lost, Found &amp; Vibe Hub
          </div>
          <h1 className="hero-title">
            Find What You&apos;ve Lost—and Connect With Your Campus Vibe
          </h1>
          <p className="hero-subtitle">
            FindIt helps students recover lost belongings safely, match with people who share their
            interests and campus vibe, and book coffee or lunch tables at campus canteens.
          </p>

          <form className="hero-search" onSubmit={handleSearch}>
            <input
              type="text"
              placeholder="Search lost or found items by name, keyword, or code..."
              value={query}
              onChange={(e) => setQuery(e.target.value)}
              aria-label="Search lost and found items"
            />
            <button type="submit" className="btn btn-primary">
              <Search size={16} /> Search
            </button>
          </form>

          <div className="hero-cta">
            <Link to="/report?type=LOST" className="btn btn-navy btn-lg">
              Report Lost Item
            </Link>
            <Link to="/report?type=FOUND" className="btn btn-secondary btn-lg">
              Report Found Item
            </Link>
            <Link to="/vibes" className="btn btn-primary btn-lg">
              <Heart size={16} /> Explore Campus Vibes
            </Link>
            <Link to="/canteen" className="btn btn-secondary btn-lg">
              <Coffee size={16} /> Book Canteen Date
            </Link>
          </div>
        </div>
      </section>

      {/* Campus Vibes & Canteen Dates Showcase */}
      <section
        className="section-block"
        style={{ background: 'var(--bg-surface)', borderBottom: '1px solid var(--border-light)' }}
      >
        <div className="container">
          <div className="section-heading">
            <div>
              <span className="hero-eyebrow" style={{ marginBottom: 8 }}>
                <Sparkles size={14} /> Campus Social &amp; Canteen Dates
              </span>
              <h2>Missing More Than Just Your Keys? Match Your Vibe on Campus</h2>
              <p>
                Discover students who share your music, study habits, and food tastes—then reserve a
                campus canteen table and pick your meal together.
              </p>
            </div>
            <div style={{ display: 'flex', gap: 10, flexWrap: 'wrap' }}>
              <Link to="/vibes" className="btn btn-primary btn-sm">
                <Heart size={15} /> Find Your Vibe
              </Link>
              <Link to="/canteen" className="btn btn-secondary btn-sm">
                <Utensils size={15} /> Canteen Menu &amp; Tables
              </Link>
            </div>
          </div>

          <div
            style={{
              display: 'grid',
              gridTemplateColumns: 'repeat(auto-fit, minmax(280px, 1fr))',
              gap: 20,
              marginBottom: recentVibes.length > 0 || canteenSpots.length > 0 ? 28 : 0,
            }}
          >
            <div className="card" style={{ overflow: 'hidden' }}>
              <img
                src={vibeMatchSvg}
                alt="Campus vibe and interest matching"
                style={{ width: '100%', height: 210, objectFit: 'cover', borderBottom: '1px solid var(--border-light)' }}
              />
              <div className="card-body">
                <h3 style={{ fontSize: '1.1rem', fontWeight: 600, marginBottom: 6 }}>
                  Campus Vibe &amp; Interest Matching
                </h3>
                <p style={{ fontSize: '0.9rem', color: 'var(--text-muted)', marginBottom: 14 }}>
                  Create a Campus Vibe card with your department, favorite canteen snack, and music or
                  study interests to find someone who genuinely matches your energy.
                </p>
                <Link to="/vibes" className="btn btn-primary btn-sm">
                  Explore Vibe Cards <ArrowRight size={14} />
                </Link>
              </div>
            </div>

            <div className="card" style={{ overflow: 'hidden' }}>
              <img
                src={canteenDateSvg}
                alt="Campus canteen dating and food choices"
                style={{ width: '100%', height: 210, objectFit: 'cover', borderBottom: '1px solid var(--border-light)' }}
              />
              <div className="card-body">
                <h3 style={{ fontSize: '1.1rem', fontWeight: 600, marginBottom: 6 }}>
                  Canteen Table Booking &amp; Food Choices
                </h3>
                <p style={{ fontSize: '0.9rem', color: 'var(--text-muted)', marginBottom: 14 }}>
                  Pick a campus café or quad bistro, choose a coffee or meal combo for your date,
                  select a time slot, and invite your vibe match to meet in person.
                </p>
                <Link to="/canteen" className="btn btn-navy btn-sm">
                  Book a Canteen Table <ArrowRight size={14} />
                </Link>
              </div>
            </div>

            <div className="card" style={{ overflow: 'hidden' }}>
              <img
                src={lostFoundSvg}
                alt="Campus lost and found verification"
                style={{ width: '100%', height: 210, objectFit: 'cover', borderBottom: '1px solid var(--border-light)' }}
              />
              <div className="card-body">
                <h3 style={{ fontSize: '1.1rem', fontWeight: 600, marginBottom: 6 }}>
                  Verified Lost &amp; Found Recovery
                </h3>
                <p style={{ fontSize: '0.9rem', color: 'var(--text-muted)', marginBottom: 14 }}>
                  Lost a laptop, student ID, or wallet? Browse verified listings, message finders
                  privately, and complete ownership claims safely.
                </p>
                <Link to="/browse" className="btn btn-secondary btn-sm">
                  Browse Lost &amp; Found <ArrowRight size={14} />
                </Link>
              </div>
            </div>
          </div>

          {recentVibes.length > 0 && (
            <div style={{ marginTop: 12 }}>
              <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 14 }}>
                <h3 style={{ fontSize: '1.08rem', fontWeight: 600 }}>Active Campus Vibes</h3>
                <Link to="/vibes" style={{ fontSize: '0.88rem', color: 'var(--accent)', fontWeight: 500 }}>
                  View all vibes →
                </Link>
              </div>
              <div className="items-grid">
                {recentVibes.map((vp) => (
                  <Link key={vp.id} to="/vibes" className="item-card">
                    <div className="item-card-media" style={{ height: 150 }}>
                      <img
                        src={resolveAssetUrl(vp.imageUrl) || vibeMatchSvg}
                        alt={vp.displayName}
                        style={{ objectFit: vp.imageUrl ? 'cover' : 'contain', background: '#f8fafc' }}
                      />
                      <div className="item-card-badges">
                        <StatusBadge value={vp.intent} />
                        <span className="badge badge-neutral">{vp.campusYear}</span>
                      </div>
                    </div>
                    <div className="item-card-body">
                      <span className="item-card-code">{vp.department}</span>
                      <h4 className="item-card-title">{vp.displayName}</h4>
                      <p className="item-card-desc">{vp.bio}</p>
                      <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap', marginTop: 'auto' }}>
                        {(vp.interests || []).slice(0, 3).map((tag) => (
                          <span key={tag} className="badge badge-info">{tag}</span>
                        ))}
                      </div>
                    </div>
                  </Link>
                ))}
              </div>
            </div>
          )}

          {canteenSpots.length > 0 && (
            <div style={{ marginTop: 24 }}>
              <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 12 }}>
                <h3 style={{ fontSize: '1.08rem', fontWeight: 600 }}>Popular Canteen Date Spots</h3>
                <Link to="/canteen" style={{ fontSize: '0.88rem', color: 'var(--accent)', fontWeight: 500 }}>
                  See all spots &amp; menus →
                </Link>
              </div>
              <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(280px, 1fr))', gap: 16 }}>
                {canteenSpots.map((spot) => (
                  <Link key={spot.id} to="/canteen" className="card">
                    <div className="card-body">
                      <div style={{ display: 'flex', justifyContent: 'space-between', gap: 8, marginBottom: 6 }}>
                        <strong>{spot.name}</strong>
                        <span className="badge badge-info">{spot.seatingVibe}</span>
                      </div>
                      <p style={{ fontSize: '0.85rem', color: 'var(--text-muted)', marginBottom: 10 }}>
                        {spot.campusZone} · {spot.description}
                      </p>
                      <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
                        {spot.foodOptions.slice(0, 3).map((food) => (
                          <span key={food} className="badge badge-neutral">{food}</span>
                        ))}
                      </div>
                    </div>
                  </Link>
                ))}
              </div>
            </div>
          )}
        </div>
      </section>

      {/* Recently Reported Items */}
      <section className="section-block">
        <div className="container">
          <div className="section-heading">
            <div>
              <h2>Recently Reported Lost &amp; Found Items</h2>
              <p>Latest active belongings reported by students and staff across campus.</p>
            </div>
            <Link to="/browse" className="btn btn-secondary btn-sm">
              View All Items <ArrowRight size={15} />
            </Link>
          </div>

          {loading ? (
            <LoadingSpinner label="Loading recent items..." />
          ) : error ? (
            <div className="alert alert-error">{error}</div>
          ) : recentItems.length === 0 ? (
            <EmptyState
              title="No active items reported yet"
              description="Be the first to report a lost or found item so someone on campus can reconnect."
              action={
                <Link to="/report" className="btn btn-primary btn-sm">
                  Report an Item
                </Link>
              }
            />
          ) : (
            <div className="items-grid">
              {recentItems.map((item) => (
                <ItemCard key={item.id} item={item} />
              ))}
            </div>
          )}
        </div>
      </section>

      {/* How It Works */}
      <section className="section-block" style={{ background: 'var(--bg-surface)', borderTop: '1px solid var(--border-light)', borderBottom: '1px solid var(--border-light)' }}>
        <div className="container">
          <div className="section-heading">
            <div>
              <h2>How FindIt Works</h2>
              <p>Built for recovering belongings and sparking genuine campus connections.</p>
            </div>
          </div>

          <div className="steps-grid">
            <div className="step-card">
              <span className="step-number">1</span>
              <h3>Report or Share Vibe</h3>
              <p>Post a lost/found item report or create a Campus Vibe card with your interests.</p>
            </div>
            <div className="step-card">
              <span className="step-number">2</span>
              <h3>Search &amp; Discover</h3>
              <p>Filter belongings by category &amp; location, or browse people who share your vibe.</p>
            </div>
            <div className="step-card">
              <span className="step-number">3</span>
              <h3>Message &amp; Verify</h3>
              <p>Chat privately without exposing phone numbers and verify ownership before handover.</p>
            </div>
            <div className="step-card">
              <span className="step-number">4</span>
              <h3>Meet on Campus</h3>
              <p>Complete safe item returns or book a campus canteen table with your favorite meal.</p>
            </div>
          </div>
        </div>
      </section>

      {/* Benefits */}
      <section className="section-block">
        <div className="container">
          <div className="section-heading">
            <div>
              <h2>Why Campuses Choose FindIt</h2>
              <p>Privacy-first recovery paired with authentic student community features.</p>
            </div>
          </div>

          <div className="benefits-grid">
            <div className="benefit-card">
              <div className="benefit-icon">
                <Lock size={20} />
              </div>
              <h3>Privacy-First Protection</h3>
              <p>
                Email addresses and phone numbers stay hidden across both item listings and Campus
                Vibe cards.
              </p>
            </div>

            <div className="benefit-card">
              <div className="benefit-icon">
                <MessageSquare size={20} />
              </div>
              <h3>Real-Time Private Messaging</h3>
              <p>
                One-to-one conversations linked directly to items keep handovers organized and
                verifiable.
              </p>
            </div>

            <div className="benefit-card">
              <div className="benefit-icon">
                <CheckCircle2 size={20} />
              </div>
              <h3>Structured Claims &amp; Canteen Dates</h3>
              <p>
                Formal ownership verification prevents false claims, while Campus Vibes &amp; Canteen
                Bookings turn matches into real coffee meetups.
              </p>
            </div>
          </div>
        </div>
      </section>
    </div>
  )
}
