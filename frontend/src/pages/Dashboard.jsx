import { useCallback, useEffect, useState } from 'react'
import { Link, useSearchParams } from 'react-router-dom'
import {
  CheckCircle2,
  ClipboardList,
  Edit3,
  Flag,
  LayoutDashboard,
  MessageSquare,
  PackageSearch,
  PlusCircle,
  SearchCheck,
  Settings,
  Trash2,
} from 'lucide-react'
import { authService } from '../services/authService'
import { itemService } from '../services/itemService'
import { claimService } from '../services/claimService'
import { messageService } from '../services/messageService'
import { formatCategory, formatDate, formatDateTime } from '../utils/formatters'
import { useToast } from '../hooks/useToast'
import StatusBadge from '../components/StatusBadge'
import LoadingSpinner from '../components/LoadingSpinner'
import EmptyState from '../components/EmptyState'
import ReportContentModal from '../components/ReportContentModal'
import { ProfilePanel } from './Profile'

const TABS = [
  { id: 'overview', label: 'Overview', icon: LayoutDashboard },
  { id: 'lost', label: 'My Lost Items', icon: PackageSearch },
  { id: 'found', label: 'My Found Items', icon: SearchCheck },
  { id: 'claims-submitted', label: 'My Submitted Claims', icon: ClipboardList },
  { id: 'claims-received', label: 'Claims Received', icon: CheckCircle2 },
  { id: 'conversations', label: 'My Conversations', icon: MessageSquare },
  { id: 'profile', label: 'Profile Settings', icon: Settings },
]

export default function Dashboard() {
  const [searchParams, setSearchParams] = useSearchParams()
  const activeTab = searchParams.get('tab') || 'overview'

  const [summary, setSummary] = useState(null)
  const [lostItems, setLostItems] = useState([])
  const [foundItems, setFoundItems] = useState([])
  const [submittedClaims, setSubmittedClaims] = useState([])
  const [receivedClaims, setReceivedClaims] = useState([])
  const [conversations, setConversations] = useState([])
  const [loading, setLoading] = useState(true)

  const [reviewModal, setReviewModal] = useState(null) // { claim, decision }
  const [reviewNote, setReviewNote] = useState('')
  const [respondModal, setRespondModal] = useState(null) // claim
  const [respondText, setRespondText] = useState('')
  const [reportClaimId, setReportClaimId] = useState(null)

  const { showToast } = useToast()

  const loadData = useCallback(async () => {
    setLoading(true)
    try {
      const [sum, lost, found, subClaims, recClaims, convs] = await Promise.all([
        authService.getDashboardSummary(),
        itemService.getMyItems({ type: 'LOST', size: 50 }),
        itemService.getMyItems({ type: 'FOUND', size: 50 }),
        claimService.getSubmittedClaims(),
        claimService.getReceivedClaims(),
        messageService.listConversations(),
      ])
      setSummary(sum)
      setLostItems(lost.content || [])
      setFoundItems(found.content || [])
      setSubmittedClaims(subClaims || [])
      setReceivedClaims(recClaims || [])
      setConversations(convs || [])
    } catch (err) {
      showToast(err.message || 'Failed to load dashboard data.', 'error')
    } finally {
      setLoading(false)
    }
  }, [showToast])

  useEffect(() => {
    const timer = setTimeout(() => {
      loadData()
    }, 0)
    return () => clearTimeout(timer)
  }, [loadData])

  function selectTab(id) {
    setSearchParams({ tab: id })
  }

  async function handleStatusChange(itemId, status) {
    try {
      await itemService.updateItemStatus(itemId, status)
      showToast(`Listing updated to ${status}.`, 'success')
      loadData()
    } catch (err) {
      showToast(err.message || 'Unable to update item status.', 'error')
    }
  }

  async function handleDeleteItem(itemId) {
    try {
      await itemService.deleteItem(itemId)
      showToast('Listing deleted.', 'success')
      loadData()
    } catch (err) {
      showToast(err.message || 'Cannot delete listing.', 'error')
    }
  }

  async function submitReview(e) {
    e.preventDefault()
    if (!reviewModal) return
    try {
      await claimService.reviewClaim(reviewModal.claim.id, reviewModal.decision, reviewNote)
      showToast(`Claim updated to ${reviewModal.decision}.`, 'success')
      setReviewModal(null)
      setReviewNote('')
      loadData()
    } catch (err) {
      showToast(err.message || 'Failed to update claim.', 'error')
    }
  }

  async function handleApproveDirectly(claimId) {
    try {
      await claimService.reviewClaim(claimId, 'APPROVED', 'Ownership verified by finder.')
      showToast('Claim approved! Coordinate handover and mark completed once returned.', 'success')
      loadData()
    } catch (err) {
      showToast(err.message || 'Failed to approve claim.', 'error')
    }
  }

  async function handleCompleteHandover(claimId) {
    try {
      await claimService.completeHandover(claimId)
      showToast('Handover completed! Item is now marked as RETURNED.', 'success')
      loadData()
    } catch (err) {
      showToast(err.message || 'Failed to complete handover.', 'error')
    }
  }

  async function submitMoreInfoResponse(e) {
    e.preventDefault()
    if (!respondModal) return
    try {
      await claimService.respondToMoreInfo(respondModal.id, respondText)
      showToast('Additional information sent to the finder.', 'success')
      setRespondModal(null)
      setRespondText('')
      loadData()
    } catch (err) {
      showToast(err.message || 'Failed to send response.', 'error')
    }
  }

  function renderItemsTable(items, itemType) {
    if (items.length === 0) {
      return (
        <EmptyState
          title={`No ${itemType.toLowerCase()} items reported yet`}
          description={`When you report a ${itemType.toLowerCase()} item, you can track and manage it here.`}
          action={
            <Link to={`/report?type=${itemType}`} className="btn btn-primary btn-sm">
              <PlusCircle size={15} /> Report {itemType === 'LOST' ? 'Lost' : 'Found'} Item
            </Link>
          }
        />
      )
    }

    return (
      <div className="table-wrap">
        <table className="data-table">
          <thead>
            <tr>
              <th>Item</th>
              <th>Category</th>
              <th>Location</th>
              <th>Date</th>
              <th>Status</th>
              <th>Actions</th>
            </tr>
          </thead>
          <tbody>
            {items.map((item) => (
              <tr key={item.id}>
                <td>
                  <Link to={`/items/${item.id}`} style={{ fontWeight: 600, color: 'var(--bg-navy)' }}>
                    {item.title}
                  </Link>
                  <div style={{ fontSize: '0.76rem', color: 'var(--text-muted)' }}>{item.publicCode}</div>
                </td>
                <td>{formatCategory(item.category)}</td>
                <td>{item.location}</td>
                <td>{formatDate(item.incidentDate)}</td>
                <td>
                  <StatusBadge value={item.status} />
                </td>
                <td>
                  <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
                    {item.status !== 'RETURNED' && item.status !== 'REJECTED' && (
                      <Link to={`/items/${item.id}/edit`} className="btn btn-secondary btn-sm">
                        <Edit3 size={14} /> Edit
                      </Link>
                    )}
                    {item.status === 'ACTIVE' && item.type === 'LOST' && (
                      <button
                        type="button"
                        className="btn btn-success btn-sm"
                        onClick={() => handleStatusChange(item.id, 'RETURNED')}
                      >
                        Mark Returned
                      </button>
                    )}
                    {item.status === 'ACTIVE' && (
                      <button
                        type="button"
                        className="btn btn-secondary btn-sm"
                        onClick={() => handleStatusChange(item.id, 'CLOSED')}
                      >
                        Close
                      </button>
                    )}
                    {item.status === 'CLOSED' && (
                      <button
                        type="button"
                        className="btn btn-primary btn-sm"
                        onClick={() => handleStatusChange(item.id, 'ACTIVE')}
                      >
                        Reopen
                      </button>
                    )}
                    <button
                      type="button"
                      className="btn btn-danger btn-sm"
                      onClick={() => handleDeleteItem(item.id)}
                      title="Delete listing"
                    >
                      <Trash2 size={14} />
                    </button>
                  </div>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    )
  }

  return (
    <div className="container">
      <div className="dashboard-shell">
        <aside className="sidebar">
          <nav className="sidebar-nav" aria-label="Dashboard sections">
            {TABS.map((t) => {
              const Icon = t.icon
              return (
                <button
                  key={t.id}
                  type="button"
                  onClick={() => selectTab(t.id)}
                  className={`sidebar-btn ${activeTab === t.id ? 'active' : ''}`}
                >
                  <span className="sidebar-btn-left">
                    <Icon size={16} />
                    {t.label}
                  </span>
                </button>
              )
            })}
          </nav>
        </aside>

        <div>
          <div className="page-header">
            <div>
              <h1 className="page-title">
                {TABS.find((t) => t.id === activeTab)?.label || 'Dashboard'}
              </h1>
              <p className="page-subtitle">Manage your reports, ownership claims, and account.</p>
            </div>
            <Link to="/report" className="btn btn-primary">
              <PlusCircle size={16} /> Report Item
            </Link>
          </div>

          {loading ? (
            <LoadingSpinner label="Loading your dashboard..." />
          ) : (
            <>
              {activeTab === 'overview' && summary && (
                <div>
                  <div className="stats-grid">
                    <div className="stat-card">
                      <div className="stat-label">Lost Reports</div>
                      <div className="stat-value">{summary.lostItemsCount}</div>
                    </div>
                    <div className="stat-card">
                      <div className="stat-label">Found Reports</div>
                      <div className="stat-value">{summary.foundItemsCount}</div>
                    </div>
                    <div className="stat-card">
                      <div className="stat-label">Returned Items</div>
                      <div className="stat-value">{summary.returnedItemsCount}</div>
                    </div>
                    <div className="stat-card">
                      <div className="stat-label">Unread Messages</div>
                      <div className="stat-value">{summary.unreadMessagesCount}</div>
                    </div>
                  </div>

                  <div className="stats-grid">
                    <div className="stat-card">
                      <div className="stat-label">Active Listings</div>
                      <div className="stat-value">{summary.activeItemsCount}</div>
                    </div>
                    <div className="stat-card">
                      <div className="stat-label">Submitted Claims</div>
                      <div className="stat-value">{summary.submittedClaimsCount}</div>
                    </div>
                    <div className="stat-card">
                      <div className="stat-label">Claims Received</div>
                      <div className="stat-value">{summary.receivedClaimsCount}</div>
                    </div>
                    <div className="stat-card">
                      <div className="stat-label">Conversations</div>
                      <div className="stat-value">{summary.conversationsCount}</div>
                    </div>
                  </div>
                </div>
              )}

              {activeTab === 'lost' && renderItemsTable(lostItems, 'LOST')}
              {activeTab === 'found' && renderItemsTable(foundItems, 'FOUND')}

              {activeTab === 'claims-submitted' && (
                submittedClaims.length === 0 ? (
                  <EmptyState
                    title="No claims submitted yet"
                    description="If you spot your lost item in Found listings, open it to submit an ownership claim."
                    action={
                      <Link to="/browse?type=FOUND" className="btn btn-primary btn-sm">
                        Browse Found Items
                      </Link>
                    }
                  />
                ) : (
                  <div style={{ display: 'flex', flexDirection: 'column', gap: 16 }}>
                    {submittedClaims.map((claim) => (
                      <div key={claim.id} className="card">
                        <div className="card-body">
                          <div style={{ display: 'flex', justifyContent: 'space-between', gap: 12, flexWrap: 'wrap', marginBottom: 10 }}>
                            <div>
                              <Link
                                to={`/items/${claim.itemId}`}
                                style={{ fontWeight: 600, fontSize: '1.05rem', color: 'var(--bg-navy)' }}
                              >
                                {claim.itemTitle} ({claim.itemPublicCode})
                              </Link>
                              <div style={{ fontSize: '0.84rem', color: 'var(--text-muted)' }}>
                                Finder: {claim.itemOwnerName} · Submitted {formatDateTime(claim.createdAt)}
                              </div>
                            </div>
                            <StatusBadge value={claim.status} />
                          </div>

                          <div style={{ fontSize: '0.9rem', color: 'var(--text-secondary)', marginBottom: 10 }}>
                            <strong>Your Proof:</strong> {claim.ownershipDetails}
                          </div>

                          {claim.additionalInfoRequest && (
                            <div className="alert alert-warning" style={{ marginBottom: 10 }}>
                              <div>
                                <strong>Finder requested more information:</strong> {claim.additionalInfoRequest}
                              </div>
                            </div>
                          )}

                          {claim.additionalInfoResponse && (
                            <div style={{ fontSize: '0.9rem', color: 'var(--text-secondary)', marginBottom: 10 }}>
                              <strong>Your Follow-up Response:</strong> {claim.additionalInfoResponse}
                            </div>
                          )}

                          {claim.rejectionReason && (
                            <div className="alert alert-error" style={{ marginBottom: 10 }}>
                              <div>
                                <strong>Rejection Reason:</strong> {claim.rejectionReason}
                              </div>
                            </div>
                          )}

                          {claim.status === 'APPROVED' && (
                            <div className="alert alert-success" style={{ marginBottom: 10 }}>
                              Your ownership claim has been approved! Coordinate pickup with the finder
                              via Private Messages.
                            </div>
                          )}

                          <div style={{ display: 'flex', gap: 10, flexWrap: 'wrap' }}>
                            {claim.status === 'MORE_INFORMATION_REQUIRED' && (
                              <button
                                type="button"
                                className="btn btn-primary btn-sm"
                                onClick={() => {
                                  setRespondModal(claim)
                                  setRespondText('')
                                }}
                              >
                                Provide Requested Details
                              </button>
                            )}
                            <Link to="/messages" className="btn btn-secondary btn-sm">
                              <MessageSquare size={14} /> Open Messages
                            </Link>
                            <button
                              type="button"
                              className="btn btn-ghost btn-sm"
                              onClick={() => setReportClaimId(claim.id)}
                            >
                              <Flag size={14} /> Report Dispute
                            </button>
                          </div>
                        </div>
                      </div>
                    ))}
                  </div>
                )
              )}

              {activeTab === 'claims-received' && (
                receivedClaims.length === 0 ? (
                  <EmptyState
                    title="No ownership claims received yet"
                    description="When someone claims a Found item you reported, you can review and verify their details here."
                  />
                ) : (
                  <div style={{ display: 'flex', flexDirection: 'column', gap: 16 }}>
                    {receivedClaims.map((claim) => (
                      <div key={claim.id} className="card">
                        <div className="card-body">
                          <div style={{ display: 'flex', justifyContent: 'space-between', gap: 12, flexWrap: 'wrap', marginBottom: 10 }}>
                            <div>
                              <Link
                                to={`/items/${claim.itemId}`}
                                style={{ fontWeight: 600, fontSize: '1.05rem', color: 'var(--bg-navy)' }}
                              >
                                {claim.itemTitle} ({claim.itemPublicCode})
                              </Link>
                              <div style={{ fontSize: '0.84rem', color: 'var(--text-muted)' }}>
                                Claimant: <strong>{claim.claimantName}</strong> · Submitted {formatDateTime(claim.createdAt)}
                              </div>
                            </div>
                            <StatusBadge value={claim.status} />
                          </div>

                          <div style={{ fontSize: '0.92rem', color: 'var(--text-secondary)', marginBottom: 10 }}>
                            <strong>Submitted Ownership Proof:</strong> {claim.ownershipDetails}
                          </div>

                          {claim.additionalInfoResponse && (
                            <div className="alert alert-info" style={{ marginBottom: 10 }}>
                              <div>
                                <strong>Claimant&apos;s Follow-up Response:</strong> {claim.additionalInfoResponse}
                              </div>
                            </div>
                          )}

                          {claim.rejectionReason && (
                            <div style={{ fontSize: '0.86rem', color: 'var(--text-muted)', marginBottom: 10 }}>
                              Rejection note: {claim.rejectionReason}
                            </div>
                          )}

                          <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap' }}>
                            {(claim.status === 'PENDING' || claim.status === 'MORE_INFORMATION_REQUIRED') && (
                              <>
                                <button
                                  type="button"
                                  className="btn btn-success btn-sm"
                                  onClick={() => handleApproveDirectly(claim.id)}
                                >
                                  Approve Claim
                                </button>
                                <button
                                  type="button"
                                  className="btn btn-secondary btn-sm"
                                  onClick={() => {
                                    setReviewModal({ claim, decision: 'MORE_INFORMATION_REQUIRED' })
                                    setReviewNote('')
                                  }}
                                >
                                  Request More Info
                                </button>
                                <button
                                  type="button"
                                  className="btn btn-danger btn-sm"
                                  onClick={() => {
                                    setReviewModal({ claim, decision: 'REJECTED' })
                                    setReviewNote('')
                                  }}
                                >
                                  Reject Claim
                                </button>
                              </>
                            )}

                            {claim.status === 'APPROVED' && (
                              <button
                                type="button"
                                className="btn btn-primary btn-sm"
                                onClick={() => handleCompleteHandover(claim.id)}
                              >
                                Complete Handover &amp; Mark Returned
                              </button>
                            )}

                            <button
                              type="button"
                              className="btn btn-ghost btn-sm"
                              onClick={() => setReportClaimId(claim.id)}
                            >
                              <Flag size={14} /> Flag Suspicious Claim
                            </button>
                          </div>
                        </div>
                      </div>
                    ))}
                  </div>
                )
              )}

              {activeTab === 'conversations' && (
                conversations.length === 0 ? (
                  <EmptyState
                    title="No conversations yet"
                    description="Start a conversation from any item listing page."
                  />
                ) : (
                  <div className="table-wrap">
                    <table className="data-table">
                      <thead>
                        <tr>
                          <th>Participant</th>
                          <th>Related Item</th>
                          <th>Last Message</th>
                          <th>Unread</th>
                          <th>Action</th>
                        </tr>
                      </thead>
                      <tbody>
                        {conversations.map((c) => (
                          <tr key={c.id}>
                            <td><strong>{c.otherUserName}</strong></td>
                            <td>
                              {c.itemTitle} ({c.itemPublicCode})
                            </td>
                            <td style={{ color: 'var(--text-muted)' }}>
                              {c.lastMessagePreview || 'No messages yet'}
                            </td>
                            <td>
                              {c.unreadCount > 0 ? (
                                <span className="nav-badge">{c.unreadCount}</span>
                              ) : (
                                '0'
                              )}
                            </td>
                            <td>
                              <Link
                                to={`/messages?conversationId=${c.id}`}
                                className="btn btn-primary btn-sm"
                              >
                                Open Chat
                              </Link>
                            </td>
                          </tr>
                        ))}
                      </tbody>
                    </table>
                  </div>
                )
              )}

              {activeTab === 'profile' && <ProfilePanel />}
            </>
          )}
        </div>
      </div>

      {/* Review Decision Modal */}
      {reviewModal && (
        <div className="modal-backdrop" role="dialog" aria-modal="true">
          <div className="modal-panel">
            <div className="modal-header">
              <h2>
                {reviewModal.decision === 'REJECTED'
                  ? 'Reject Ownership Claim'
                  : 'Request Additional Information'}
              </h2>
              <button
                type="button"
                className="btn btn-ghost btn-sm"
                onClick={() => setReviewModal(null)}
              >
                Close
              </button>
            </div>
            <form onSubmit={submitReview} className="form-stack">
              <div className="form-group">
                <label className="form-label" htmlFor="review-note">
                  {reviewModal.decision === 'REJECTED'
                    ? 'Reason for Rejection'
                    : 'What details should the claimant provide?'}
                </label>
                <textarea
                  id="review-note"
                  className="form-control"
                  rows={4}
                  value={reviewNote}
                  onChange={(e) => setReviewNote(e.target.value)}
                  required
                />
              </div>
              <div style={{ display: 'flex', justifyContent: 'flex-end', gap: 10 }}>
                <button
                  type="button"
                  className="btn btn-secondary"
                  onClick={() => setReviewModal(null)}
                >
                  Cancel
                </button>
                <button type="submit" className="btn btn-primary">
                  Confirm
                </button>
              </div>
            </form>
          </div>
        </div>
      )}

      {/* Claimant More Info Response Modal */}
      {respondModal && (
        <div className="modal-backdrop" role="dialog" aria-modal="true">
          <div className="modal-panel">
            <div className="modal-header">
              <h2>Provide Additional Verification Details</h2>
              <button
                type="button"
                className="btn btn-ghost btn-sm"
                onClick={() => setRespondModal(null)}
              >
                Close
              </button>
            </div>
            <form onSubmit={submitMoreInfoResponse} className="form-stack">
              <div className="alert alert-info">
                <strong>Finder&apos;s question:</strong> {respondModal.additionalInfoRequest}
              </div>
              <div className="form-group">
                <label className="form-label" htmlFor="respond-text">Your Response</label>
                <textarea
                  id="respond-text"
                  className="form-control"
                  rows={4}
                  value={respondText}
                  onChange={(e) => setRespondText(e.target.value)}
                  required
                />
              </div>
              <div style={{ display: 'flex', justifyContent: 'flex-end', gap: 10 }}>
                <button
                  type="button"
                  className="btn btn-secondary"
                  onClick={() => setRespondModal(null)}
                >
                  Cancel
                </button>
                <button type="submit" className="btn btn-primary">
                  Submit Details
                </button>
              </div>
            </form>
          </div>
        </div>
      )}

      {reportClaimId && (
        <ReportContentModal
          claimId={reportClaimId}
          title="Report Claim Dispute"
          onClose={() => setReportClaimId(null)}
        />
      )}
    </div>
  )
}
