const STATUS_MAP = {
  LOST: { label: 'Lost', className: 'badge-lost' },
  FOUND: { label: 'Found', className: 'badge-found' },

  ACTIVE: { label: 'Active', className: 'badge-success' },
  PENDING_REVIEW: { label: 'Pending Review', className: 'badge-warning' },
  REJECTED: { label: 'Rejected', className: 'badge-danger' },
  RETURNED: { label: 'Returned', className: 'badge-info' },
  CLOSED: { label: 'Closed', className: 'badge-neutral' },

  PENDING: { label: 'Pending', className: 'badge-warning' },
  MORE_INFORMATION_REQUIRED: { label: 'More Info Needed', className: 'badge-warning' },
  APPROVED: { label: 'Approved', className: 'badge-success' },
  COMPLETED: { label: 'Completed', className: 'badge-info' },

  SUSPENDED: { label: 'Suspended', className: 'badge-danger' },

  OPEN: { label: 'Open', className: 'badge-warning' },
  REVIEWED: { label: 'Reviewed', className: 'badge-info' },
  DISMISSED: { label: 'Dismissed', className: 'badge-neutral' },
  ACTION_TAKEN: { label: 'Action Taken', className: 'badge-success' },

  CAMPUS_DATING: { label: 'Campus Dating', className: 'badge-danger' },
  COFFEE_CHAT: { label: 'Coffee Chat', className: 'badge-info' },
  STUDY_BUDDY: { label: 'Study Buddy', className: 'badge-success' },
  ALL: { label: 'Open to All', className: 'badge-neutral' },

  MATCHED: { label: 'Matched', className: 'badge-success' },
  DECLINED: { label: 'Declined', className: 'badge-neutral' },
  CONFIRMED: { label: 'Confirmed', className: 'badge-success' },
  CANCELLED: { label: 'Cancelled', className: 'badge-neutral' },
}

export default function StatusBadge({ value }) {
  const entry = STATUS_MAP[value] || { label: value || 'Unknown', className: 'badge-neutral' }
  return <span className={`badge ${entry.className}`}>{entry.label}</span>
}
