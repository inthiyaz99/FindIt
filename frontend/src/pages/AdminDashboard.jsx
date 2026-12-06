import { useCallback, useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import {
  Activity,
  BarChart3,
  ClipboardCheck,
  Flag,
  Package,
  Users,
} from 'lucide-react'
import { adminService } from '../services/adminService'
import { formatDate, formatDateTime } from '../utils/formatters'
import { useToast } from '../hooks/useToast'
import StatusBadge from '../components/StatusBadge'
import LoadingSpinner from '../components/LoadingSpinner'

const ADMIN_TABS = [
  { id: 'overview', label: 'Platform Stats', icon: BarChart3 },
  { id: 'items', label: 'Manage Listings', icon: Package },
  { id: 'claims', label: 'Monitor Claims', icon: ClipboardCheck },
  { id: 'reports', label: 'Reported Content', icon: Flag },
  { id: 'users', label: 'Manage Users', icon: Users },
  { id: 'activity', label: 'Audit Activity', icon: Activity },
]

export default function AdminDashboard() {
  const [tab, setTab] = useState('overview')
  const [stats, setStats] = useState(null)
  const [users, setUsers] = useState([])
  const [items, setItems] = useState([])
  const [claims, setClaims] = useState([])
  const [reports, setReports] = useState([])
  const [auditLogs, setAuditLogs] = useState([])
  const [itemFilter, setItemFilter] = useState('')
  const [loading, setLoading] = useState(true)

  const { showToast } = useToast()

  const loadAll = useCallback(async () => {
    setLoading(true)
    try {
      const [st, us, it, cl, rp, al] = await Promise.all([
        adminService.getStats(),
        adminService.listUsers({ size: 50 }),
        adminService.listItems({ status: itemFilter, size: 50 }),
        adminService.listClaims({ size: 50 }),
        adminService.listReports({ size: 50 }),
        adminService.getAuditLogs(),
      ])
      setStats(st)
      setUsers(us.content || [])
      setItems(it.content || [])
      setClaims(cl.content || [])
      setReports(rp.content || [])
      setAuditLogs(al || [])
    } catch (err) {
      showToast(err.message || 'Failed to load admin console.', 'error')
    } finally {
      setLoading(false)
    }
  }, [itemFilter, showToast])

  useEffect(() => {
    const timer = setTimeout(() => {
      loadAll()
    }, 0)
    return () => clearTimeout(timer)
  }, [loadAll])

  async function handleUserStatus(userId, nextStatus) {
    try {
      await adminService.updateUserStatus(userId, nextStatus)
      showToast(`User status set to ${nextStatus}.`, 'success')
      loadAll()
    } catch (err) {
      showToast(err.message || 'Unable to update user status.', 'error')
    }
  }

  async function handleModerateItem(itemId, status, note) {
    try {
      await adminService.moderateItem(itemId, status, note)
      showToast(`Listing set to ${status}.`, 'success')
      loadAll()
    } catch (err) {
      showToast(err.message || 'Unable to moderate listing.', 'error')
    }
  }

  async function handleClaimDecision(claimId, status, note) {
    try {
      await adminService.decideClaim(claimId, status, note)
      showToast(`Claim decision updated to ${status}.`, 'success')
      loadAll()
    } catch (err) {
      showToast(err.message || 'Unable to update claim.', 'error')
    }
  }

  async function handleResolveReport(reportId, status, rejectItem = false) {
    try {
      await adminService.resolveReport(reportId, {
        status,
        adminNotes: rejectItem ? 'Listing removed by administrator.' : 'Reviewed by administrator.',
        rejectItem,
      })
      showToast('Content report updated.', 'success')
      loadAll()
    } catch (err) {
      showToast(err.message || 'Unable to resolve report.', 'error')
    }
  }

  return (
    <div className="container">
      <div className="dashboard-shell">
        <aside className="sidebar">
          <nav className="sidebar-nav" aria-label="Admin sections">
            {ADMIN_TABS.map((t) => {
              const Icon = t.icon
              return (
                <button
                  key={t.id}
                  type="button"
                  onClick={() => setTab(t.id)}
                  className={`sidebar-btn ${tab === t.id ? 'active' : ''}`}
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
              <h1 className="page-title">Admin Console</h1>
              <p className="page-subtitle">
                Platform oversight, listing moderation, claim supervision, and dispute resolution.
              </p>
            </div>
          </div>

          {loading ? (
            <LoadingSpinner label="Loading platform metrics..." />
          ) : (
            <>
              {tab === 'overview' && stats && (
                <div>
                  <div className="stats-grid">
                    <div className="stat-card">
                      <div className="stat-label">Total Users</div>
                      <div className="stat-value">{stats.totalUsers}</div>
                    </div>
                    <div className="stat-card">
                      <div className="stat-label">Total Lost Items</div>
                      <div className="stat-value">{stats.totalLostItems}</div>
                    </div>
                    <div className="stat-card">
                      <div className="stat-label">Total Found Items</div>
                      <div className="stat-value">{stats.totalFoundItems}</div>
                    </div>
                    <div className="stat-card">
                      <div className="stat-label">Active Listings</div>
                      <div className="stat-value">{stats.activeListings}</div>
                    </div>
                  </div>

                  <div className="stats-grid">
                    <div className="stat-card">
                      <div className="stat-label">Pending Claims</div>
                      <div className="stat-value">{stats.pendingClaims}</div>
                    </div>
                    <div className="stat-card">
                      <div className="stat-label">Approved Claims</div>
                      <div className="stat-value">{stats.approvedClaims}</div>
                    </div>
                    <div className="stat-card">
                      <div className="stat-label">Rejected Claims</div>
                      <div className="stat-value">{stats.rejectedClaims}</div>
                    </div>
                    <div className="stat-card">
                      <div className="stat-label">Completed Returns</div>
                      <div className="stat-value">{stats.completedReturns}</div>
                    </div>
                  </div>

                  <div className="stats-grid">
                    <div className="stat-card">
                      <div className="stat-label">Open Content Reports</div>
                      <div className="stat-value">{stats.openReports}</div>
                    </div>
                    <div className="stat-card">
                      <div className="stat-label">Pending Review Listings</div>
                      <div className="stat-value">{stats.pendingReviewListings}</div>
                    </div>
                    <div className="stat-card">
                      <div className="stat-label">Rejected Listings</div>
                      <div className="stat-value">{stats.rejectedListings}</div>
                    </div>
                    <div className="stat-card">
                      <div className="stat-label">Suspended Users</div>
                      <div className="stat-value">{stats.suspendedUsers}</div>
                    </div>
                  </div>
                </div>
              )}

              {tab === 'items' && (
                <div>
                  <div style={{ marginBottom: 16, display: 'flex', gap: 10, alignItems: 'center' }}>
                    <label htmlFor="admin-item-filter" style={{ fontSize: '0.88rem', color: 'var(--text-muted)' }}>
                      Filter Status:
                    </label>
                    <select
                      id="admin-item-filter"
                      className="form-control"
                      style={{ width: 220 }}
                      value={itemFilter}
                      onChange={(e) => setItemFilter(e.target.value)}
                    >
                      <option value="">All Statuses</option>
                      <option value="PENDING_REVIEW">Pending Review</option>
                      <option value="ACTIVE">Active</option>
                      <option value="REJECTED">Rejected</option>
                      <option value="RETURNED">Returned</option>
                      <option value="CLOSED">Closed</option>
                    </select>
                  </div>

                  <div className="table-wrap">
                    <table className="data-table">
                      <thead>
                        <tr>
                          <th>Item</th>
                          <th>Type</th>
                          <th>Reporter</th>
                          <th>Status</th>
                          <th>Moderation</th>
                        </tr>
                      </thead>
                      <tbody>
                        {items.map((item) => (
                          <tr key={item.id}>
                            <td>
                              <Link to={`/items/${item.id}`} style={{ fontWeight: 600 }}>
                                {item.title}
                              </Link>
                              <div style={{ fontSize: '0.76rem', color: 'var(--text-muted)' }}>
                                {item.publicCode} · {item.location}
                              </div>
                            </td>
                            <td><StatusBadge value={item.type} /></td>
                            <td>{item.reporterName}</td>
                            <td><StatusBadge value={item.status} /></td>
                            <td>
                              <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
                                {item.status !== 'ACTIVE' && item.status !== 'RETURNED' && (
                                  <button
                                    type="button"
                                    className="btn btn-success btn-sm"
                                    onClick={() => handleModerateItem(item.id, 'ACTIVE', 'Approved by admin')}
                                  >
                                    Approve
                                  </button>
                                )}
                                {item.status !== 'REJECTED' && item.status !== 'RETURNED' && (
                                  <button
                                    type="button"
                                    className="btn btn-danger btn-sm"
                                    onClick={() => handleModerateItem(item.id, 'REJECTED', 'Removed by moderator')}
                                  >
                                    Reject
                                  </button>
                                )}
                              </div>
                            </td>
                          </tr>
                        ))}
                      </tbody>
                    </table>
                  </div>
                </div>
              )}

              {tab === 'claims' && (
                <div className="table-wrap">
                  <table className="data-table">
                    <thead>
                      <tr>
                        <th>Item</th>
                        <th>Claimant</th>
                        <th>Finder</th>
                        <th>Proof</th>
                        <th>Status</th>
                        <th>Supervision</th>
                      </tr>
                    </thead>
                    <tbody>
                      {claims.map((c) => (
                        <tr key={c.id}>
                          <td>
                            <Link to={`/items/${c.itemId}`} style={{ fontWeight: 600 }}>
                              {c.itemTitle}
                            </Link>
                          </td>
                          <td>{c.claimantName}</td>
                          <td>{c.itemOwnerName}</td>
                          <td style={{ maxWidth: 260, fontSize: '0.84rem', color: 'var(--text-secondary)' }}>
                            {c.ownershipDetails}
                          </td>
                          <td><StatusBadge value={c.status} /></td>
                          <td>
                            {(c.status === 'PENDING' || c.status === 'MORE_INFORMATION_REQUIRED') && (
                              <div style={{ display: 'flex', gap: 6 }}>
                                <button
                                  type="button"
                                  className="btn btn-success btn-sm"
                                  onClick={() => handleClaimDecision(c.id, 'APPROVED', 'Verified by admin')}
                                >
                                  Approve
                                </button>
                                <button
                                  type="button"
                                  className="btn btn-danger btn-sm"
                                  onClick={() => handleClaimDecision(c.id, 'REJECTED', 'Rejected by admin review')}
                                >
                                  Reject
                                </button>
                              </div>
                            )}
                          </td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              )}

              {tab === 'reports' && (
                <div className="table-wrap">
                  <table className="data-table">
                    <thead>
                      <tr>
                        <th>Reason</th>
                        <th>Target</th>
                        <th>Reported By</th>
                        <th>Status</th>
                        <th>Actions</th>
                      </tr>
                    </thead>
                    <tbody>
                      {reports.map((r) => (
                        <tr key={r.id}>
                          <td>
                            <strong>{r.reason}</strong>
                            {r.details && (
                              <div style={{ fontSize: '0.82rem', color: 'var(--text-muted)' }}>
                                {r.details}
                              </div>
                            )}
                          </td>
                          <td>
                            {r.itemId ? (
                              <Link to={`/items/${r.itemId}`}>
                                {r.itemTitle} ({r.itemPublicCode})
                              </Link>
                            ) : (
                              `Claim #${r.claimId}`
                            )}
                          </td>
                          <td>{r.reporterName}</td>
                          <td><StatusBadge value={r.status} /></td>
                          <td>
                            {r.status === 'OPEN' && (
                              <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
                                {r.itemId && (
                                  <button
                                    type="button"
                                    className="btn btn-danger btn-sm"
                                    onClick={() => handleResolveReport(r.id, 'ACTION_TAKEN', true)}
                                  >
                                    Reject Listing
                                  </button>
                                )}
                                <button
                                  type="button"
                                  className="btn btn-secondary btn-sm"
                                  onClick={() => handleResolveReport(r.id, 'DISMISSED', false)}
                                >
                                  Dismiss
                                </button>
                              </div>
                            )}
                          </td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              )}

              {tab === 'users' && (
                <div className="table-wrap">
                  <table className="data-table">
                    <thead>
                      <tr>
                        <th>Name</th>
                        <th>Email</th>
                        <th>Role</th>
                        <th>Joined</th>
                        <th>Status</th>
                        <th>Action</th>
                      </tr>
                    </thead>
                    <tbody>
                      {users.map((u) => (
                        <tr key={u.id}>
                          <td><strong>{u.fullName}</strong></td>
                          <td>{u.email}</td>
                          <td><span className="badge badge-neutral">{u.role}</span></td>
                          <td>{formatDate(u.createdAt)}</td>
                          <td><StatusBadge value={u.status} /></td>
                          <td>
                            {u.role !== 'ADMIN' && (
                              u.status === 'ACTIVE' ? (
                                <button
                                  type="button"
                                  className="btn btn-danger btn-sm"
                                  onClick={() => handleUserStatus(u.id, 'SUSPENDED')}
                                >
                                  Suspend
                                </button>
                              ) : (
                                <button
                                  type="button"
                                  className="btn btn-success btn-sm"
                                  onClick={() => handleUserStatus(u.id, 'ACTIVE')}
                                >
                                  Activate
                                </button>
                              )
                            )}
                          </td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              )}

              {tab === 'activity' && (
                <div className="table-wrap">
                  <table className="data-table">
                    <thead>
                      <tr>
                        <th>Time</th>
                        <th>Entity</th>
                        <th>Action</th>
                        <th>Transition</th>
                        <th>Note</th>
                      </tr>
                    </thead>
                    <tbody>
                      {auditLogs.map((log) => (
                        <tr key={log.id}>
                          <td style={{ whiteSpace: 'nowrap' }}>{formatDateTime(log.createdAt)}</td>
                          <td>{log.entityType} #{log.entityId}</td>
                          <td><strong>{log.action}</strong></td>
                          <td>
                            {log.fromStatus || '—'} → {log.toStatus || '—'}
                          </td>
                          <td style={{ color: 'var(--text-muted)' }}>{log.note || '—'}</td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              )}
            </>
          )}
        </div>
      </div>
    </div>
  )
}
