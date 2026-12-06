import { useCallback, useEffect, useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { Camera, Coffee, Heart, Search, Sparkles, UserCheck, Users } from 'lucide-react'
import { vibeService } from '../services/vibeService'
import { resolveAssetUrl } from '../services/apiClient'
import { useAuth } from '../hooks/useAuth'
import { useToast } from '../hooks/useToast'
import StatusBadge from '../components/StatusBadge'
import LoadingSpinner from '../components/LoadingSpinner'
import EmptyState from '../components/EmptyState'
import vibeBannerSvg from '../assets/campus-vibe-match.svg'

const QUICK_TAGS = ['Coffee', 'Indie Music', 'Photography', 'Hackathons', 'Books', 'Foodie']

export default function CampusVibes() {
  const { isAuthenticated, user } = useAuth()
  const { showToast } = useToast()
  const navigate = useNavigate()

  const [tab, setTab] = useState('discover')
  const [intent, setIntent] = useState('')
  const [q, setQ] = useState('')
  const [profiles, setProfiles] = useState([])
  const [matches, setMatches] = useState([])
  const [loading, setLoading] = useState(true)

  const [myForm, setMyForm] = useState({
    displayAlias: '',
    department: '',
    campusYear: 'Junior',
    intent: 'CAMPUS_DATING',
    bio: '',
    interests: '',
    favoriteFood: '',
    vibePrompt: '',
    active: true,
  })
  const [myImageUrl, setMyImageUrl] = useState('')
  const [savingProfile, setSavingProfile] = useState(false)

  const [matchModalTarget, setMatchModalTarget] = useState(null)
  const [introNote, setIntroNote] = useState('')
  const [sendingMatch, setSendingMatch] = useState(false)

  const loadProfiles = useCallback(async (searchQuery = q, selectedIntent = intent) => {
    setLoading(true)
    try {
      const res = await vibeService.browseProfiles({
        q: searchQuery,
        intent: selectedIntent,
        size: 18,
      })
      setProfiles(res.content || [])
    } catch (err) {
      showToast(err.message || 'Unable to load campus vibes.', 'error')
    } finally {
      setLoading(false)
    }
  }, [intent, q, showToast])

  const loadAuthenticatedVibeData = useCallback(async () => {
    if (!isAuthenticated) return
    try {
      const [mine, myMatches] = await Promise.all([
        vibeService.getMyProfile(),
        vibeService.getMyMatches(),
      ])
      if (mine) {
        setMyForm({
          displayAlias: mine.displayName || '',
          department: mine.department || '',
          campusYear: mine.campusYear || 'Junior',
          intent: mine.intent || 'CAMPUS_DATING',
          bio: mine.bio || '',
          interests: (mine.interests || []).join(', '),
          favoriteFood: mine.favoriteFood || '',
          vibePrompt: mine.vibePrompt || '',
          active: mine.active,
        })
        setMyImageUrl(mine.imageUrl || '')
      }
      setMatches(myMatches || [])
    } catch {
      // ignore if unauthenticated or transient
    }
  }, [isAuthenticated])

  useEffect(() => {
    const timer = setTimeout(() => {
      loadProfiles('', '')
      loadAuthenticatedVibeData()
    }, 0)
    return () => clearTimeout(timer)
  }, []) // eslint-disable-line react-hooks/exhaustive-deps

  function handleSearchSubmit(e) {
    e.preventDefault()
    loadProfiles(q, intent)
  }

  async function handleSaveMyProfile(e) {
    e.preventDefault()
    setSavingProfile(true)
    try {
      const saved = await vibeService.upsertMyProfile(myForm)
      setMyImageUrl(saved.imageUrl || '')
      showToast('Your Campus Vibe card is live!', 'success')
      loadProfiles(q, intent)
      loadAuthenticatedVibeData()
    } catch (err) {
      showToast(err.message || 'Failed to save Campus Vibe profile.', 'error')
    } finally {
      setSavingProfile(false)
    }
  }

  async function handlePhotoUpload(e) {
    const file = e.target.files?.[0]
    if (!file) return
    try {
      const updated = await vibeService.uploadPhoto(file)
      setMyImageUrl(updated.imageUrl || '')
      showToast('Vibe photo updated.', 'success')
      loadProfiles(q, intent)
    } catch (err) {
      showToast(err.message || 'Please save your Vibe profile before uploading a photo.', 'error')
    }
  }

  async function handleSendMatch(e) {
    e.preventDefault()
    if (!matchModalTarget) return
    setSendingMatch(true)
    try {
      const res = await vibeService.sendMatch(matchModalTarget.userId, introNote)
      showToast(
        res.status === 'MATCHED'
          ? `It's a mutual match with ${matchModalTarget.displayName}! Book a Canteen Date now.`
          : `Vibe match request sent to ${matchModalTarget.displayName}!`,
        'success'
      )
      setMatchModalTarget(null)
      setIntroNote('')
      loadAuthenticatedVibeData()
    } catch (err) {
      showToast(err.message || 'Unable to send vibe request.', 'error')
    } finally {
      setSendingMatch(false)
    }
  }

  async function handleRespond(matchId, accept) {
    try {
      await vibeService.respondToMatch(matchId, accept)
      showToast(accept ? 'Matched! You can now book a campus canteen meetup.' : 'Request declined.', 'success')
      loadAuthenticatedVibeData()
    } catch (err) {
      showToast(err.message || 'Unable to respond to match.', 'error')
    }
  }

  return (
    <div className="container page-section">
      {/* Banner */}
      <div className="card" style={{ marginBottom: 28, overflow: 'hidden' }}>
        <div
          className="card-body"
          style={{
            display: 'grid',
            gridTemplateColumns: 'repeat(auto-fit, minmax(280px, 1fr))',
            gap: 28,
            alignItems: 'center',
          }}
        >
          <div>
            <span className="hero-eyebrow" style={{ marginBottom: 12 }}>
              <Sparkles size={14} /> Campus Vibes &amp; Interest Matching
            </span>
            <h1 className="page-title" style={{ marginBottom: 10 }}>
              Find Someone Who Matches Your Campus Vibe
            </h1>
            <p style={{ color: 'var(--text-muted)', marginBottom: 18 }}>
              Campus life isn&apos;t only about recovering lost keys or laptops—sometimes you&apos;re
              looking for your favorite person on campus. Match on music, study habits, and favorite
              canteen dishes, then book a real campus canteen table.
            </p>
            <div style={{ display: 'flex', gap: 10, flexWrap: 'wrap' }}>
              <button
                type="button"
                className={`btn ${tab === 'discover' ? 'btn-primary' : 'btn-secondary'}`}
                onClick={() => setTab('discover')}
              >
                <Users size={16} /> Discover Vibes
              </button>
              <button
                type="button"
                className={`btn ${tab === 'matches' ? 'btn-primary' : 'btn-secondary'}`}
                onClick={() => {
                  if (!isAuthenticated) {
                    navigate('/login', { state: { from: { pathname: '/vibes' } } })
                    return
                  }
                  setTab('matches')
                }}
              >
                <Heart size={16} /> Matches ({matches.filter((m) => m.status === 'MATCHED').length})
              </button>
              <button
                type="button"
                className={`btn ${tab === 'my-vibe' ? 'btn-primary' : 'btn-secondary'}`}
                onClick={() => {
                  if (!isAuthenticated) {
                    navigate('/login', { state: { from: { pathname: '/vibes' } } })
                    return
                  }
                  setTab('my-vibe')
                }}
              >
                <UserCheck size={16} /> My Vibe Card
              </button>
              <Link to="/canteen" className="btn btn-navy">
                <Coffee size={16} /> Canteen Dates
              </Link>
            </div>
          </div>

          <div>
            <img
              src={vibeBannerSvg}
              alt="Campus vibe matching illustration"
              style={{ width: '100%', borderRadius: 'var(--radius-md)', border: '1px solid var(--border-light)' }}
            />
          </div>
        </div>
      </div>

      {/* Discover Tab */}
      {tab === 'discover' && (
        <div>
          <form
            onSubmit={handleSearchSubmit}
            className="card"
            style={{ padding: 16, marginBottom: 16 }}
          >
            <div style={{ display: 'flex', gap: 12, flexWrap: 'wrap', alignItems: 'center' }}>
              <input
                type="text"
                className="form-control"
                style={{ flex: 2, minWidth: 220 }}
                placeholder="Search by interest, department, bio, or favorite food..."
                value={q}
                onChange={(e) => setQ(e.target.value)}
              />
              <select
                className="form-control"
                style={{ flex: 1, minWidth: 170 }}
                value={intent}
                onChange={(e) => {
                  setIntent(e.target.value)
                  loadProfiles(q, e.target.value)
                }}
                aria-label="Filter by vibe intent"
              >
                <option value="">All Vibe Intents</option>
                <option value="CAMPUS_DATING">Campus Dating</option>
                <option value="COFFEE_CHAT">Coffee Chat</option>
                <option value="STUDY_BUDDY">Study Buddy</option>
              </select>
              <button type="submit" className="btn btn-primary">
                <Search size={15} /> Search Vibes
              </button>
            </div>

            <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap', marginTop: 12 }}>
              <span style={{ fontSize: '0.8rem', color: 'var(--text-muted)', alignSelf: 'center' }}>
                Popular interests:
              </span>
              {QUICK_TAGS.map((tag) => (
                <button
                  key={tag}
                  type="button"
                  className="btn btn-secondary btn-sm"
                  onClick={() => {
                    setQ(tag)
                    loadProfiles(tag, intent)
                  }}
                >
                  {tag}
                </button>
              ))}
              {q && (
                <button
                  type="button"
                  className="btn btn-ghost btn-sm"
                  onClick={() => {
                    setQ('')
                    loadProfiles('', intent)
                  }}
                >
                  Clear
                </button>
              )}
            </div>
          </form>

          {loading ? (
            <LoadingSpinner label="Finding campus vibes..." />
          ) : profiles.length === 0 ? (
            <EmptyState
              icon={Heart}
              title="No Campus Vibe cards match yet"
              description="Be the first in your department to create a Campus Vibe card and match over coffee or canteen food."
              action={
                <button
                  type="button"
                  className="btn btn-primary btn-sm"
                  onClick={() => {
                    if (!isAuthenticated) {
                      navigate('/login', { state: { from: { pathname: '/vibes' } } })
                    } else {
                      setTab('my-vibe')
                    }
                  }}
                >
                  Create My Vibe Card
                </button>
              }
            />
          ) : (
            <div className="items-grid">
              {profiles.map((profile) => {
                const isMe = user?.id === profile.userId
                const imgSrc = resolveAssetUrl(profile.imageUrl)
                return (
                  <div key={profile.id} className="item-card">
                    <div className="item-card-media" style={{ height: 210 }}>
                      <img
                        src={imgSrc || vibeBannerSvg}
                        alt={profile.displayName}
                        style={{ objectFit: imgSrc ? 'cover' : 'contain', background: '#f8fafc' }}
                      />
                      <div className="item-card-badges">
                        <StatusBadge value={profile.intent} />
                        <span className="badge badge-neutral">{profile.campusYear}</span>
                      </div>
                    </div>

                    <div className="item-card-body">
                      <span className="item-card-code">{profile.department}</span>
                      <h3 className="item-card-title">{profile.displayName}</h3>
                      <p style={{ fontSize: '0.88rem', color: 'var(--text-secondary)' }}>
                        {profile.bio}
                      </p>

                      <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
                        {(profile.interests || []).map((tag) => (
                          <span key={tag} className="badge badge-info">
                            {tag}
                          </span>
                        ))}
                      </div>

                      {profile.favoriteFood && (
                        <div style={{ fontSize: '0.82rem', color: 'var(--text-muted)' }}>
                          <strong>Canteen Pick:</strong> {profile.favoriteFood}
                        </div>
                      )}

                      {profile.vibePrompt && (
                        <div
                          style={{
                            fontSize: '0.82rem',
                            color: 'var(--text-secondary)',
                            background: 'var(--bg-page)',
                            padding: '8px 10px',
                            borderRadius: 'var(--radius-sm)',
                            border: '1px solid var(--border-light)',
                          }}
                        >
                          &ldquo;{profile.vibePrompt}&rdquo;
                        </div>
                      )}

                      <div style={{ marginTop: 'auto', paddingTop: 10 }}>
                        {isMe ? (
                          <button
                            type="button"
                            className="btn btn-secondary btn-sm"
                            style={{ width: '100%' }}
                            onClick={() => setTab('my-vibe')}
                          >
                            Edit Your Vibe Card
                          </button>
                        ) : (
                          <button
                            type="button"
                            className="btn btn-primary btn-sm"
                            style={{ width: '100%' }}
                            onClick={() => {
                              if (!isAuthenticated) {
                                navigate('/login', { state: { from: { pathname: '/vibes' } } })
                                return
                              }
                              setMatchModalTarget(profile)
                              setIntroNote('')
                            }}
                          >
                            <Heart size={14} /> Send Vibe Match
                          </button>
                        )}
                      </div>
                    </div>
                  </div>
                )
              })}
            </div>
          )}
        </div>
      )}

      {/* Matches Tab */}
      {tab === 'matches' && (
        matches.length === 0 ? (
          <EmptyState
            icon={Heart}
            title="No vibe matches or invites yet"
            description="Send a Vibe Match on someone's card to start connecting over coffee or campus food."
            action={
              <button type="button" className="btn btn-primary btn-sm" onClick={() => setTab('discover')}>
                Browse Campus Vibes
              </button>
            }
          />
        ) : (
          <div style={{ display: 'flex', flexDirection: 'column', gap: 14 }}>
            {matches.map((m) => {
              const isIncoming = m.receiverId === user?.id
              const otherId = isIncoming ? m.senderId : m.receiverId
              const otherName = isIncoming ? m.senderName : m.receiverName

              return (
                <div key={m.id} className="card">
                  <div className="card-body" style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: 16, flexWrap: 'wrap' }}>
                    <div>
                      <div style={{ display: 'flex', alignItems: 'center', gap: 8, marginBottom: 4 }}>
                        <strong style={{ fontSize: '1.04rem', color: 'var(--bg-navy)' }}>
                          {otherName}
                        </strong>
                        <StatusBadge value={m.status} />
                        <span style={{ fontSize: '0.8rem', color: 'var(--text-muted)' }}>
                          {isIncoming ? 'Incoming Vibe' : 'Sent by you'}
                        </span>
                      </div>
                      {m.introNote && (
                        <p style={{ fontSize: '0.9rem', color: 'var(--text-secondary)' }}>
                          &ldquo;{m.introNote}&rdquo;
                        </p>
                      )}
                    </div>

                    <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap' }}>
                      {isIncoming && m.status === 'PENDING' && (
                        <>
                          <button
                            type="button"
                            className="btn btn-success btn-sm"
                            onClick={() => handleRespond(m.id, true)}
                          >
                            Accept Vibe
                          </button>
                          <button
                            type="button"
                            className="btn btn-secondary btn-sm"
                            onClick={() => handleRespond(m.id, false)}
                          >
                            Pass
                          </button>
                        </>
                      )}

                      {m.status === 'MATCHED' && (
                        <Link
                          to={`/canteen?partnerId=${otherId}&partnerName=${encodeURIComponent(otherName)}`}
                          className="btn btn-primary btn-sm"
                        >
                          <Coffee size={15} /> Book Canteen Date
                        </Link>
                      )}
                    </div>
                  </div>
                </div>
              )
            })}
          </div>
        )
      )}

      {/* My Vibe Card Tab */}
      {tab === 'my-vibe' && (
        <div className="card" style={{ maxWidth: 760 }}>
          <div className="card-body">
            <h2 style={{ fontSize: '1.2rem', fontWeight: 600, marginBottom: 16 }}>
              Your Campus Vibe Profile
            </h2>

            <div style={{ display: 'flex', alignItems: 'center', gap: 16, marginBottom: 20, flexWrap: 'wrap' }}>
              <img
                src={resolveAssetUrl(myImageUrl) || vibeBannerSvg}
                alt="Your vibe card"
                style={{
                  width: 96,
                  height: 96,
                  borderRadius: 'var(--radius-md)',
                  objectFit: 'cover',
                  border: '1px solid var(--border-light)',
                }}
              />
              <label className="btn btn-secondary btn-sm">
                <Camera size={15} /> Upload Vibe Photo
                <input
                  type="file"
                  accept="image/jpeg,image/png,image/webp,image/gif"
                  onChange={handlePhotoUpload}
                  style={{ display: 'none' }}
                />
              </label>
            </div>

            <form onSubmit={handleSaveMyProfile} className="form-stack">
              <div className="form-row">
                <div className="form-group">
                  <label className="form-label" htmlFor="vibe-alias">Display Name / Nickname</label>
                  <input
                    id="vibe-alias"
                    className="form-control"
                    placeholder="Optional nickname (defaults to your name)"
                    value={myForm.displayAlias}
                    onChange={(e) => setMyForm({ ...myForm, displayAlias: e.target.value })}
                  />
                </div>
                <div className="form-group">
                  <label className="form-label" htmlFor="vibe-intent">Looking For</label>
                  <select
                    id="vibe-intent"
                    className="form-control"
                    value={myForm.intent}
                    onChange={(e) => setMyForm({ ...myForm, intent: e.target.value })}
                  >
                    <option value="CAMPUS_DATING">Campus Dating</option>
                    <option value="COFFEE_CHAT">Coffee Chat</option>
                    <option value="STUDY_BUDDY">Study Buddy</option>
                    <option value="ALL">Open to All</option>
                  </select>
                </div>
              </div>

              <div className="form-row">
                <div className="form-group">
                  <label className="form-label" htmlFor="vibe-dept">Department / Major</label>
                  <input
                    id="vibe-dept"
                    className="form-control"
                    placeholder="e.g. Computer Science, Architecture"
                    value={myForm.department}
                    onChange={(e) => setMyForm({ ...myForm, department: e.target.value })}
                    required
                  />
                </div>
                <div className="form-group">
                  <label className="form-label" htmlFor="vibe-year">Campus Year</label>
                  <select
                    id="vibe-year"
                    className="form-control"
                    value={myForm.campusYear}
                    onChange={(e) => setMyForm({ ...myForm, campusYear: e.target.value })}
                  >
                    <option value="Freshman">Freshman</option>
                    <option value="Sophomore">Sophomore</option>
                    <option value="Junior">Junior</option>
                    <option value="Senior">Senior</option>
                    <option value="Graduate">Graduate</option>
                  </select>
                </div>
              </div>

              <div className="form-group">
                <label className="form-label" htmlFor="vibe-interests">Interests &amp; Vibe Tags (comma-separated)</label>
                <input
                  id="vibe-interests"
                  className="form-control"
                  placeholder="Coffee, Indie Music, Late-Night Library, Photography"
                  value={myForm.interests}
                  onChange={(e) => setMyForm({ ...myForm, interests: e.target.value })}
                  required
                />
              </div>

              <div className="form-group">
                <label className="form-label" htmlFor="vibe-food">Favorite Canteen Food / Drink</label>
                <input
                  id="vibe-food"
                  className="form-control"
                  placeholder="e.g. Iced Caramel Latte & Croissant"
                  value={myForm.favoriteFood}
                  onChange={(e) => setMyForm({ ...myForm, favoriteFood: e.target.value })}
                />
              </div>

              <div className="form-group">
                <label className="form-label" htmlFor="vibe-bio">About Your Vibe</label>
                <textarea
                  id="vibe-bio"
                  className="form-control"
                  rows={3}
                  placeholder="Share what excites you on campus, favorite hangout spots, and what kind of vibe you connect with..."
                  value={myForm.bio}
                  onChange={(e) => setMyForm({ ...myForm, bio: e.target.value })}
                  required
                />
              </div>

              <div className="form-group">
                <label className="form-label" htmlFor="vibe-prompt">Ideal First Canteen Hangout (Optional)</label>
                <input
                  id="vibe-prompt"
                  className="form-control"
                  placeholder="e.g. Sharing iced matcha & debating our favorite movies"
                  value={myForm.vibePrompt}
                  onChange={(e) => setMyForm({ ...myForm, vibePrompt: e.target.value })}
                />
              </div>

              <label style={{ display: 'flex', alignItems: 'center', gap: 8, fontSize: '0.9rem' }}>
                <input
                  type="checkbox"
                  checked={myForm.active}
                  onChange={(e) => setMyForm({ ...myForm, active: e.target.checked })}
                />
                Show my Campus Vibe card publicly
              </label>

              <div>
                <button type="submit" className="btn btn-primary" disabled={savingProfile}>
                  {savingProfile ? 'Saving Vibe Card...' : 'Save My Vibe Card'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}

      {/* Send Match Modal */}
      {matchModalTarget && (
        <div className="modal-backdrop" role="dialog" aria-modal="true">
          <div className="modal-panel">
            <div className="modal-header">
              <h2>Connect with {matchModalTarget.displayName}</h2>
              <button
                type="button"
                className="btn btn-ghost btn-sm"
                onClick={() => setMatchModalTarget(null)}
              >
                Close
              </button>
            </div>
            <form onSubmit={handleSendMatch} className="form-stack">
              <div className="form-group">
                <label className="form-label" htmlFor="match-note">
                  Intro Note (Optional)
                </label>
                <textarea
                  id="match-note"
                  className="form-control"
                  rows={3}
                  placeholder="Say hi and mention a shared interest or favorite canteen snack..."
                  value={introNote}
                  onChange={(e) => setIntroNote(e.target.value)}
                />
              </div>
              <div style={{ display: 'flex', justifyContent: 'flex-end', gap: 10 }}>
                <button
                  type="button"
                  className="btn btn-secondary"
                  onClick={() => setMatchModalTarget(null)}
                >
                  Cancel
                </button>
                <button type="submit" className="btn btn-primary" disabled={sendingMatch}>
                  {sendingMatch ? 'Sending...' : 'Send Vibe Request'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  )
}
