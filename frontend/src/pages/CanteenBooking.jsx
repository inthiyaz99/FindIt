import { useCallback, useEffect, useState } from 'react'
import { Link, useNavigate, useSearchParams } from 'react-router-dom'
import { Calendar, CheckCircle2, Clock, Coffee, MapPin, Utensils } from 'lucide-react'
import { canteenService } from '../services/canteenService'
import { vibeService } from '../services/vibeService'
import { useAuth } from '../hooks/useAuth'
import { useToast } from '../hooks/useToast'
import { formatDate } from '../utils/formatters'
import StatusBadge from '../components/StatusBadge'
import LoadingSpinner from '../components/LoadingSpinner'
import EmptyState from '../components/EmptyState'
import canteenBannerSvg from '../assets/campus-canteen-date.svg'

const TIME_SLOTS = [
  '10:30 AM - 11:30 AM',
  '12:30 PM - 1:30 PM',
  '3:30 PM - 4:30 PM',
  '5:30 PM - 6:30 PM',
]

const TABLE_PREFS = [
  'Window Booth',
  'Sunlit Courtyard Table',
  'Quiet Study Corner',
  'Garden Patio',
]

export default function CanteenBooking() {
  const [searchParams] = useSearchParams()
  const prePartnerId = searchParams.get('partnerId') || ''
  const prePartnerName = searchParams.get('partnerName') || ''

  const { isAuthenticated, user } = useAuth()
  const { showToast } = useToast()
  const navigate = useNavigate()

  const [spots, setSpots] = useState([])
  const [bookings, setBookings] = useState([])
  const [partners, setPartners] = useState([])
  const [loading, setLoading] = useState(true)

  const [form, setForm] = useState({
    canteenSpotId: '',
    partnerUserId: prePartnerId,
    foodChoice: '',
    bookingDate: new Date().toISOString().slice(0, 10),
    timeSlot: TIME_SLOTS[1],
    tablePreference: TABLE_PREFS[0],
    note: '',
  })
  const [submitting, setSubmitting] = useState(false)

  const loadData = useCallback(async () => {
    setLoading(true)
    try {
      const spotList = await canteenService.listSpots()
      setSpots(spotList || [])
      if (spotList?.length > 0) {
        setForm((prev) => ({
          ...prev,
          canteenSpotId: prev.canteenSpotId || String(spotList[0].id),
          foodChoice: prev.foodChoice || spotList[0].foodOptions?.[0] || '',
        }))
      }

      if (isAuthenticated) {
        const [myBookings, myMatches, publicVibes] = await Promise.all([
          canteenService.getMyBookings(),
          vibeService.getMyMatches().catch(() => []),
          vibeService.browseProfiles({ size: 20 }).catch(() => ({ content: [] })),
        ])
        setBookings(myBookings || [])

        const partnerMap = new Map()
        if (prePartnerId && prePartnerName) {
          partnerMap.set(Number(prePartnerId), `${prePartnerName} (Selected Match)`)
        }
        ;(myMatches || [])
          .filter((m) => m.status === 'MATCHED')
          .forEach((m) => {
            const otherId = m.senderId === user?.id ? m.receiverId : m.senderId
            const otherName = m.senderId === user?.id ? m.receiverName : m.senderName
            partnerMap.set(otherId, `${otherName} (Matched Vibe)`)
          })
        ;(publicVibes.content || [])
          .filter((vp) => vp.userId !== user?.id)
          .forEach((vp) => {
            if (!partnerMap.has(vp.userId)) {
              partnerMap.set(vp.userId, `${vp.displayName} · ${vp.department}`)
            }
          })

        const partnerList = Array.from(partnerMap.entries()).map(([id, label]) => ({
          id: String(id),
          label,
        }))
        setPartners(partnerList)
        if (!prePartnerId && partnerList.length > 0) {
          setForm((prev) => ({ ...prev, partnerUserId: prev.partnerUserId || partnerList[0].id }))
        }
      }
    } catch (err) {
      showToast(err.message || 'Unable to load canteen spots.', 'error')
    } finally {
      setLoading(false)
    }
  }, [isAuthenticated, prePartnerId, prePartnerName, showToast, user?.id])

  useEffect(() => {
    const timer = setTimeout(() => {
      loadData()
    }, 0)
    return () => clearTimeout(timer)
  }, [loadData])

  const selectedSpot = spots.find((s) => String(s.id) === String(form.canteenSpotId))

  async function handleBook(e) {
    e.preventDefault()
    if (!isAuthenticated) {
      navigate('/login', { state: { from: { pathname: '/canteen' } } })
      return
    }
    if (!form.partnerUserId) {
      showToast('Please select a campus partner or match to invite.', 'error')
      return
    }
    setSubmitting(true)
    try {
      await canteenService.createBooking({
        canteenSpotId: Number(form.canteenSpotId),
        partnerUserId: Number(form.partnerUserId),
        foodChoice: form.foodChoice,
        bookingDate: form.bookingDate,
        timeSlot: form.timeSlot,
        tablePreference: form.tablePreference,
        note: form.note,
      })
      showToast('Canteen date table invite sent!', 'success')
      setForm((prev) => ({ ...prev, note: '' }))
      loadData()
    } catch (err) {
      showToast(err.message || 'Failed to create canteen booking.', 'error')
    } finally {
      setSubmitting(false)
    }
  }

  async function handleStatusUpdate(bookingId, status) {
    try {
      await canteenService.updateStatus(bookingId, status)
      showToast(`Booking updated to ${status}.`, 'success')
      loadData()
    } catch (err) {
      showToast(err.message || 'Unable to update booking status.', 'error')
    }
  }

  return (
    <div className="container page-section">
      {/* Banner */}
      <div className="card" style={{ marginBottom: 28 }}>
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
              <Utensils size={14} /> Campus Canteen Dates &amp; Food Choices
            </span>
            <h1 className="page-title" style={{ marginBottom: 10 }}>
              Book a Campus Canteen Table &amp; Pick Your Food
            </h1>
            <p style={{ color: 'var(--text-muted)', marginBottom: 18 }}>
              Turn a Campus Vibe match into a real coffee chat or lunch date. Select your favorite
              campus café or bistro, pick a meal or drink combo, and reserve a table together.
            </p>
            <div style={{ display: 'flex', gap: 10, flexWrap: 'wrap' }}>
              <Link to="/vibes" className="btn btn-secondary">
                Explore Campus Vibes
              </Link>
              <a href="#book-table" className="btn btn-primary">
                <Coffee size={16} /> Reserve a Table
              </a>
            </div>
          </div>
          <div>
            <img
              src={canteenBannerSvg}
              alt="Campus canteen table for two"
              style={{ width: '100%', borderRadius: 'var(--radius-md)', border: '1px solid var(--border-light)' }}
            />
          </div>
        </div>
      </div>

      {loading ? (
        <LoadingSpinner label="Loading campus canteen spots..." />
      ) : (
        <>
          {/* Canteen Spots & Selectable Food Choices */}
          <div style={{ marginBottom: 32 }}>
            <h2 style={{ fontSize: '1.3rem', fontWeight: 700, color: 'var(--bg-navy)', marginBottom: 14 }}>
              Campus Canteen Venues &amp; Dating Food Choices
            </h2>
            <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(260px, 1fr))', gap: 18 }}>
              {spots.map((spot) => {
                const isSelected = String(spot.id) === String(form.canteenSpotId)
                return (
                  <div
                    key={spot.id}
                    className="card"
                    style={{
                      borderColor: isSelected ? 'var(--accent)' : 'var(--border-light)',
                      boxShadow: isSelected ? '0 0 0 2px var(--accent-soft)' : undefined,
                    }}
                  >
                    <div className="card-body" style={{ display: 'flex', flexDirection: 'column', gap: 10 }}>
                      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'flex-start', gap: 8 }}>
                        <h3 style={{ fontSize: '1.05rem', fontWeight: 600 }}>{spot.name}</h3>
                        <span className="badge badge-info">{spot.seatingVibe}</span>
                      </div>
                      <div className="meta-line" style={{ fontSize: '0.82rem', color: 'var(--text-muted)' }}>
                        <MapPin size={14} /> {spot.campusZone}
                      </div>
                      <p style={{ fontSize: '0.87rem', color: 'var(--text-secondary)' }}>
                        {spot.description}
                      </p>
                      <div style={{ fontSize: '0.8rem', fontWeight: 600, color: 'var(--text-muted)' }}>
                        Click a food choice to select:
                      </div>
                      <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
                        {spot.foodOptions.map((food) => (
                          <button
                            key={food}
                            type="button"
                            className={`btn btn-sm ${
                              isSelected && form.foodChoice === food ? 'btn-primary' : 'btn-secondary'
                            }`}
                            onClick={() =>
                              setForm((prev) => ({
                                ...prev,
                                canteenSpotId: String(spot.id),
                                foodChoice: food,
                              }))
                            }
                          >
                            {food}
                          </button>
                        ))}
                      </div>
                    </div>
                  </div>
                )
              })}
            </div>
          </div>

          {/* Booking Form + My Bookings */}
          <div id="book-table" style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(320px, 1fr))', gap: 24, alignItems: 'start' }}>
            <div className="card">
              <div className="card-body">
                <h2 style={{ fontSize: '1.2rem', fontWeight: 600, marginBottom: 16 }}>
                  Reserve Canteen Table &amp; Food
                </h2>

                {!isAuthenticated ? (
                  <div className="alert alert-info">
                    <div>
                      <Link to="/login" style={{ fontWeight: 600, textDecoration: 'underline' }}>
                        Sign in
                      </Link>{' '}
                      to invite a campus match and reserve a canteen table.
                    </div>
                  </div>
                ) : partners.length === 0 ? (
                  <EmptyState
                    icon={Coffee}
                    title="No campus members to invite yet"
                    description="Create a Vibe Card or connect with someone on Campus Vibes first so you can invite them to a canteen date."
                    action={
                      <Link to="/vibes" className="btn btn-primary btn-sm">
                        Go to Campus Vibes
                      </Link>
                    }
                  />
                ) : (
                  <form onSubmit={handleBook} className="form-stack">
                    <div className="form-group">
                      <label className="form-label" htmlFor="canteen-partner">Invite Campus Match / Member</label>
                      <select
                        id="canteen-partner"
                        className="form-control"
                        value={form.partnerUserId}
                        onChange={(e) => setForm({ ...form, partnerUserId: e.target.value })}
                        required
                      >
                        <option value="">Select someone to invite...</option>
                        {partners.map((p) => (
                          <option key={p.id} value={p.id}>
                            {p.label}
                          </option>
                        ))}
                      </select>
                    </div>

                    <div className="form-group">
                      <label className="form-label" htmlFor="canteen-spot">Canteen Venue</label>
                      <select
                        id="canteen-spot"
                        className="form-control"
                        value={form.canteenSpotId}
                        onChange={(e) => {
                          const spot = spots.find((s) => String(s.id) === e.target.value)
                          setForm({
                            ...form,
                            canteenSpotId: e.target.value,
                            foodChoice: spot?.foodOptions?.[0] || form.foodChoice,
                          })
                        }}
                        required
                      >
                        {spots.map((s) => (
                          <option key={s.id} value={s.id}>
                            {s.name} ({s.campusZone})
                          </option>
                        ))}
                      </select>
                    </div>

                    <div className="form-group">
                      <label className="form-label" htmlFor="canteen-food">Food &amp; Drink Choice</label>
                      <input
                        id="canteen-food"
                        className="form-control"
                        list="canteen-food-suggestions"
                        placeholder="Pick a menu combo or enter your preference..."
                        value={form.foodChoice}
                        onChange={(e) => setForm({ ...form, foodChoice: e.target.value })}
                        required
                      />
                      <datalist id="canteen-food-suggestions">
                        {(selectedSpot?.foodOptions || []).map((f) => (
                          <option key={f} value={f} />
                        ))}
                      </datalist>
                    </div>

                    <div className="form-row">
                      <div className="form-group">
                        <label className="form-label" htmlFor="canteen-date">Date</label>
                        <input
                          id="canteen-date"
                          type="date"
                          className="form-control"
                          min={new Date().toISOString().slice(0, 10)}
                          value={form.bookingDate}
                          onChange={(e) => setForm({ ...form, bookingDate: e.target.value })}
                          required
                        />
                      </div>
                      <div className="form-group">
                        <label className="form-label" htmlFor="canteen-slot">Time Slot</label>
                        <select
                          id="canteen-slot"
                          className="form-control"
                          value={form.timeSlot}
                          onChange={(e) => setForm({ ...form, timeSlot: e.target.value })}
                        >
                          {TIME_SLOTS.map((slot) => (
                            <option key={slot} value={slot}>
                              {slot}
                            </option>
                          ))}
                        </select>
                      </div>
                    </div>

                    <div className="form-group">
                      <label className="form-label" htmlFor="canteen-table">Seating Preference</label>
                      <select
                        id="canteen-table"
                        className="form-control"
                        value={form.tablePreference}
                        onChange={(e) => setForm({ ...form, tablePreference: e.target.value })}
                      >
                        {TABLE_PREFS.map((tp) => (
                          <option key={tp} value={tp}>
                            {tp}
                          </option>
                        ))}
                      </select>
                    </div>

                    <div className="form-group">
                      <label className="form-label" htmlFor="canteen-note">Note for Your Date (Optional)</label>
                      <textarea
                        id="canteen-note"
                        className="form-control"
                        rows={2}
                        placeholder="e.g. Meet near the counter, my treat on coffee!"
                        value={form.note}
                        onChange={(e) => setForm({ ...form, note: e.target.value })}
                      />
                    </div>

                    <button type="submit" className="btn btn-primary" disabled={submitting}>
                      {submitting ? 'Sending Canteen Invite...' : 'Send Canteen Table Invite'}
                    </button>
                  </form>
                )}
              </div>
            </div>

            {/* My Canteen Bookings */}
            <div className="card">
              <div className="card-body">
                <h2 style={{ fontSize: '1.2rem', fontWeight: 600, marginBottom: 16 }}>
                  My Canteen Date Bookings
                </h2>

                {!isAuthenticated ? (
                  <p style={{ color: 'var(--text-muted)', fontSize: '0.9rem' }}>
                    Sign in to view and manage your upcoming canteen meetups.
                  </p>
                ) : bookings.length === 0 ? (
                  <EmptyState
                    icon={Calendar}
                    title="No canteen bookings yet"
                    description="Send a canteen table invite on the left to set up a coffee or lunch meetup."
                  />
                ) : (
                  <div style={{ display: 'flex', flexDirection: 'column', gap: 12 }}>
                    {bookings.map((b) => {
                      const isPartner = b.partnerId === user?.id
                      return (
                        <div
                          key={b.id}
                          style={{
                            border: '1px solid var(--border-light)',
                            borderRadius: 'var(--radius-sm)',
                            padding: 14,
                            background: 'var(--bg-page)',
                          }}
                        >
                          <div style={{ display: 'flex', justifyContent: 'space-between', gap: 8, marginBottom: 6 }}>
                            <div>
                              <span style={{ fontSize: '0.75rem', fontWeight: 600, color: 'var(--text-muted)' }}>
                                {b.bookingCode}
                              </span>
                              <div style={{ fontWeight: 600, color: 'var(--bg-navy)' }}>
                                {b.canteenSpotName}
                              </div>
                            </div>
                            <StatusBadge value={b.status} />
                          </div>

                          <div style={{ fontSize: '0.86rem', color: 'var(--text-secondary)', display: 'flex', flexDirection: 'column', gap: 4 }}>
                            <div>
                              <strong>With:</strong> {isPartner ? b.requesterName : b.partnerName}{' '}
                              ({isPartner ? 'Invited you' : 'You invited'})
                            </div>
                            <div className="meta-line">
                              <Utensils size={13} /> <span>{b.foodChoice}</span>
                            </div>
                            <div className="meta-line">
                              <Clock size={13} />{' '}
                              <span>
                                {formatDate(b.bookingDate)} · {b.timeSlot}
                                {b.tablePreference ? ` · ${b.tablePreference}` : ''}
                              </span>
                            </div>
                            {b.note && (
                              <div style={{ color: 'var(--text-muted)', fontStyle: 'italic' }}>
                                &ldquo;{b.note}&rdquo;
                              </div>
                            )}
                          </div>

                          <div style={{ display: 'flex', gap: 8, marginTop: 10, flexWrap: 'wrap' }}>
                            {isPartner && b.status === 'PENDING' && (
                              <>
                                <button
                                  type="button"
                                  className="btn btn-success btn-sm"
                                  onClick={() => handleStatusUpdate(b.id, 'CONFIRMED')}
                                >
                                  <CheckCircle2 size={14} /> Confirm Date
                                </button>
                                <button
                                  type="button"
                                  className="btn btn-danger btn-sm"
                                  onClick={() => handleStatusUpdate(b.id, 'DECLINED')}
                                >
                                  Decline
                                </button>
                              </>
                            )}
                            {b.status === 'CONFIRMED' && (
                              <button
                                type="button"
                                className="btn btn-primary btn-sm"
                                onClick={() => handleStatusUpdate(b.id, 'COMPLETED')}
                              >
                                Mark Meetup Completed
                              </button>
                            )}
                            {(b.status === 'PENDING' || b.status === 'CONFIRMED') && (
                              <button
                                type="button"
                                className="btn btn-secondary btn-sm"
                                onClick={() => handleStatusUpdate(b.id, 'CANCELLED')}
                              >
                                Cancel
                              </button>
                            )}
                          </div>
                        </div>
                      )
                    })}
                  </div>
                )}
              </div>
            </div>
          </div>
        </>
      )}
    </div>
  )
}
