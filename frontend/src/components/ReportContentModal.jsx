import { useState } from 'react'
import { X } from 'lucide-react'
import { reportService } from '../services/reportService'
import { useToast } from '../hooks/useToast'

export default function ReportContentModal({ itemId, claimId, title = 'Report Listing or Dispute', onClose }) {
  const [reason, setReason] = useState('Suspicious or misleading listing')
  const [details, setDetails] = useState('')
  const [submitting, setSubmitting] = useState(false)
  const [error, setError] = useState('')
  const { showToast } = useToast()

  async function handleSubmit(e) {
    e.preventDefault()
    setError('')
    setSubmitting(true)
    try {
      await reportService.submitReport({
        itemId: itemId || null,
        claimId: claimId || null,
        reason,
        details,
      })
      showToast('Report submitted for administrator review.', 'success')
      onClose()
    } catch (err) {
      setError(err.message || 'Unable to submit report.')
    } finally {
      setSubmitting(false)
    }
  }

  return (
    <div className="modal-backdrop" role="dialog" aria-modal="true">
      <div className="modal-panel">
        <div className="modal-header">
          <h2>{title}</h2>
          <button type="button" className="btn btn-ghost btn-sm" onClick={onClose} aria-label="Close">
            <X size={18} />
          </button>
        </div>

        <form onSubmit={handleSubmit} className="form-stack">
          {error && <div className="alert alert-error">{error}</div>}

          <div className="form-group">
            <label className="form-label" htmlFor="report-reason">Reason</label>
            <select
              id="report-reason"
              className="form-control"
              value={reason}
              onChange={(e) => setReason(e.target.value)}
            >
              <option value="Suspicious or misleading listing">Suspicious or misleading listing</option>
              <option value="Fraudulent ownership claim">Fraudulent ownership claim</option>
              <option value="Inappropriate or offensive content">Inappropriate or offensive content</option>
              <option value="Duplicate or spam report">Duplicate or spam report</option>
              <option value="Dispute during item handover">Dispute during item handover</option>
            </select>
          </div>

          <div className="form-group">
            <label className="form-label" htmlFor="report-details">Additional Details</label>
            <textarea
              id="report-details"
              className="form-control"
              rows={4}
              placeholder="Explain what happened or why an administrator should review this..."
              value={details}
              onChange={(e) => setDetails(e.target.value)}
            />
          </div>

          <div style={{ display: 'flex', justifyContent: 'flex-end', gap: 10 }}>
            <button type="button" className="btn btn-secondary" onClick={onClose}>
              Cancel
            </button>
            <button type="submit" className="btn btn-primary" disabled={submitting}>
              {submitting ? 'Submitting...' : 'Submit Report'}
            </button>
          </div>
        </form>
      </div>
    </div>
  )
}
