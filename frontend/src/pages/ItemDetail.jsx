import { useEffect, useState } from 'react'
import { Link, useNavigate, useParams } from 'react-router-dom'
import {
  ArrowLeft,
  CheckCircle,
  Edit3,
  Flag,
  MessageSquare,
  Package,
  ShieldAlert,
} from 'lucide-react'
import { itemService } from '../services/itemService'
import { messageService } from '../services/messageService'
import { claimService } from '../services/claimService'
import { resolveAssetUrl } from '../services/apiClient'
import { formatCategory, formatDate, formatDateTime } from '../utils/formatters'
import { useAuth } from '../hooks/useAuth'
import { useToast } from '../hooks/useToast'
import StatusBadge from '../components/StatusBadge'
import LoadingSpinner from '../components/LoadingSpinner'
import ReportContentModal from '../components/ReportContentModal'

export default function ItemDetail() {
  const { id } = useParams()
  const { isAuthenticated, user } = useAuth()
  const { showToast } = useToast()
  const navigate = useNavigate()

  const [item, setItem] = useState(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [startingChat, setStartingChat] = useState(false)

  const [showClaimModal, setShowClaimModal] = useState(false)
  const [ownershipDetails, setOwnershipDetails] = useState('')
  const [claimSubmitting, setClaimSubmitting] = useState(false)
  const [claimError, setClaimError] = useState('')

  const [showReportModal, setShowReportModal] = useState(false)

  useEffect(() => {
    let active = true
    Promise.resolve().then(() => {
      if (active) setLoading(true)
      return itemService.getItemById(id)
    })
      .then((res) => {
        if (active) setItem(res)
      })
      .catch((err) => {
        if (active) setError(err.message || 'Item listing not found.')
      })
      .finally(() => {
        if (active) setLoading(false)
      })
    return () => {
      active = false
    }
  }, [id])

  const isOwner = Boolean(user && item && user.id === item.reporterId)

  async function handleContact() {
    if (!isAuthenticated) {
      navigate('/login', { state: { from: { pathname: `/items/${id}` } } })
      return
    }
    setStartingChat(true)
    try {
      const detail = await messageService.startOrGetConversation(item.id, null)
      navigate(`/messages?conversationId=${detail.conversation.id}`)
    } catch (err) {
      showToast(err.message || 'Unable to start conversation.', 'error')
    } finally {
      setStartingChat(false)
    }
  }

  async function handleClaimSubmit(e) {
    e.preventDefault()
    setClaimError('')
    setClaimSubmitting(true)
    try {
      await claimService.submitClaim(item.id, ownershipDetails)
      showToast('Ownership claim submitted! Track its status in your Dashboard.', 'success')
      setShowClaimModal(false)
      setOwnershipDetails('')
    } catch (err) {
      setClaimError(err.message || 'Unable to submit ownership claim.')
    } finally {
      setClaimSubmitting(false)
    }
  }

  async function handleOwnerStatusChange(nextStatus) {
    try {
      const updated = await itemService.updateItemStatus(item.id, nextStatus)
      setItem(updated)
      showToast(`Listing status updated to ${nextStatus}.`, 'success')
    } catch (err) {
      showToast(err.message || 'Failed to update status.', 'error')
    }
  }

  if (loading) {
    return (
      <div className="container page-section">
        <LoadingSpinner label="Loading item details..." />
      </div>
    )
  }

  if (error || !item) {
    return (
      <div className="container page-section">
        <div className="alert alert-error">{error || 'Item not found.'}</div>
        <Link to="/browse" className="btn btn-secondary" style={{ marginTop: 16 }}>
          <ArrowLeft size={16} /> Back to Browse
        </Link>
      </div>
    )
  }

  const imageSrc = resolveAssetUrl(item.imageUrl)

  return (
    <div className="container page-section">
      <div style={{ marginBottom: 20 }}>
        <Link to="/browse" className="btn btn-ghost btn-sm">
          <ArrowLeft size={15} /> Back to Browse Items
        </Link>
      </div>

      <div className="detail-grid">
        <div className="detail-media">
          {imageSrc ? (
            <img src={imageSrc} alt={item.title} />
          ) : (
            <div style={{ textAlign: 'center', padding: 40 }}>
              <Package size={48} strokeWidth={1.3} />
              <p style={{ marginTop: 10, fontSize: '0.9rem' }}>No photo uploaded for this item</p>
            </div>
          )}
        </div>

        <div className="card">
          <div className="card-body">
            <div style={{ display: 'flex', alignItems: 'center', gap: 8, flexWrap: 'wrap', marginBottom: 10 }}>
              <StatusBadge value={item.type} />
              <StatusBadge value={item.status} />
              <span style={{ fontSize: '0.82rem', color: 'var(--text-muted)', fontWeight: 600 }}>
                {item.publicCode}
              </span>
            </div>

            <h1 style={{ fontSize: '1.65rem', fontWeight: 700, color: 'var(--bg-navy)', marginBottom: 12 }}>
              {item.title}
            </h1>

            <p style={{ color: 'var(--text-secondary)', whiteSpace: 'pre-line', lineHeight: 1.65 }}>
              {item.description}
            </p>

            {item.privateVerificationNote && (
              <div className="alert alert-info" style={{ marginTop: 16 }}>
                <ShieldAlert size={18} style={{ flexShrink: 0, marginTop: 2 }} />
                <div>
                  <strong>Private Verification Note (Only visible to you &amp; admins):</strong>
                  <div style={{ marginTop: 4 }}>{item.privateVerificationNote}</div>
                </div>
              </div>
            )}

            {item.moderationNote && (
              <div className="alert alert-warning" style={{ marginTop: 14 }}>
                <strong>Moderation Note:</strong> {item.moderationNote}
              </div>
            )}

            <div className="detail-meta-grid">
              <div>
                <div className="meta-item-label">Category</div>
                <div className="meta-item-value">{formatCategory(item.category)}</div>
              </div>
              <div>
                <div className="meta-item-label">General Location</div>
                <div className="meta-item-value">{item.location}</div>
              </div>
              <div>
                <div className="meta-item-label">
                  {item.type === 'LOST' ? 'Date Lost' : 'Date Found'}
                </div>
                <div className="meta-item-value">{formatDate(item.incidentDate)}</div>
              </div>
              <div>
                <div className="meta-item-label">Reported By</div>
                <div className="meta-item-value">{item.reporterName}</div>
              </div>
              <div>
                <div className="meta-item-label">Reported On</div>
                <div className="meta-item-value">{formatDateTime(item.createdAt)}</div>
              </div>
            </div>

            {/* Action Buttons */}
            <div style={{ display: 'flex', flexDirection: 'column', gap: 10 }}>
              {!isOwner && item.status === 'ACTIVE' && (
                <div style={{ display: 'flex', gap: 10, flexWrap: 'wrap' }}>
                  <button
                    type="button"
                    className="btn btn-primary"
                    onClick={handleContact}
                    disabled={startingChat}
                    style={{ flex: 1 }}
                  >
                    <MessageSquare size={16} />
                    {startingChat
                      ? 'Opening Chat...'
                      : item.type === 'FOUND'
                        ? 'Contact Finder'
                        : 'Contact Owner'}
                  </button>

                  {item.type === 'FOUND' && (
                    <button
                      type="button"
                      className="btn btn-navy"
                      onClick={() => {
                        if (!isAuthenticated) {
                          navigate('/login', { state: { from: { pathname: `/items/${id}` } } })
                          return
                        }
                        setShowClaimModal(true)
                      }}
                      style={{ flex: 1 }}
                    >
                      <CheckCircle size={16} /> Submit Ownership Claim
                    </button>
                  )}
                </div>
              )}

              {!isOwner && item.status !== 'ACTIVE' && (
                <div className="alert alert-info">
                  This listing is currently <strong>{item.status}</strong> and no longer accepting new claims.
                </div>
              )}

              {isOwner && (
                <div style={{ display: 'flex', gap: 10, flexWrap: 'wrap' }}>
                  {item.status !== 'RETURNED' && item.status !== 'REJECTED' && (
                    <Link to={`/items/${item.id}/edit`} className="btn btn-secondary">
                      <Edit3 size={15} /> Edit Listing
                    </Link>
                  )}
                  {item.status === 'ACTIVE' && item.type === 'LOST' && (
                    <button
                      type="button"
                      className="btn btn-success"
                      onClick={() => handleOwnerStatusChange('RETURNED')}
                    >
                      Mark as Returned
                    </button>
                  )}
                  {item.status === 'ACTIVE' && (
                    <button
                      type="button"
                      className="btn btn-secondary"
                      onClick={() => handleOwnerStatusChange('CLOSED')}
                    >
                      Close Listing
                    </button>
                  )}
                  {item.status === 'CLOSED' && (
                    <button
                      type="button"
                      className="btn btn-primary"
                      onClick={() => handleOwnerStatusChange('ACTIVE')}
                    >
                      Reopen Listing
                    </button>
                  )}
                  <Link to="/dashboard?tab=claims-received" className="btn btn-ghost">
                    View Claims in Dashboard
                  </Link>
                </div>
              )}

              {isAuthenticated && !isOwner && (
                <button
                  type="button"
                  className="btn btn-ghost btn-sm"
                  style={{ alignSelf: 'flex-start', color: 'var(--text-muted)' }}
                  onClick={() => setShowReportModal(true)}
                >
                  <Flag size={14} /> Report suspicious or inappropriate listing
                </button>
              )}
            </div>
          </div>
        </div>
      </div>

      {/* Ownership Claim Modal */}
      {showClaimModal && (
        <div className="modal-backdrop" role="dialog" aria-modal="true">
          <div className="modal-panel">
            <div className="modal-header">
              <h2>Submit Ownership Claim</h2>
              <button
                type="button"
                className="btn btn-ghost btn-sm"
                onClick={() => setShowClaimModal(false)}
              >
                Close
              </button>
            </div>

            <form onSubmit={handleClaimSubmit} className="form-stack">
              {claimError && <div className="alert alert-error">{claimError}</div>}

              <p style={{ fontSize: '0.9rem', color: 'var(--text-secondary)' }}>
                Provide specific details that only the true owner would know (serial numbers, contents,
                distinctive scratches, custom stickers, or exact loss circumstances).
              </p>

              <div className="form-group">
                <label className="form-label" htmlFor="claim-proof">
                  Identifying Ownership Details
                </label>
                <textarea
                  id="claim-proof"
                  className="form-control"
                  rows={5}
                  placeholder="Describe unique identifying proof..."
                  value={ownershipDetails}
                  onChange={(e) => setOwnershipDetails(e.target.value)}
                  required
                />
              </div>

              <div style={{ display: 'flex', justifyContent: 'flex-end', gap: 10 }}>
                <button
                  type="button"
                  className="btn btn-secondary"
                  onClick={() => setShowClaimModal(false)}
                >
                  Cancel
                </button>
                <button type="submit" className="btn btn-primary" disabled={claimSubmitting}>
                  {claimSubmitting ? 'Submitting...' : 'Submit Claim'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}

      {showReportModal && (
        <ReportContentModal itemId={item.id} onClose={() => setShowReportModal(false)} />
      )}
    </div>
  )
}
