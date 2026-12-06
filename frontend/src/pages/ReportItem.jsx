import { useState } from 'react'
import { useNavigate, useSearchParams } from 'react-router-dom'
import { Info, Upload } from 'lucide-react'
import { itemService } from '../services/itemService'
import { ITEM_CATEGORIES } from '../utils/formatters'
import { useToast } from '../hooks/useToast'

export default function ReportItem() {
  const [searchParams] = useSearchParams()
  const initialType = searchParams.get('type') === 'FOUND' ? 'FOUND' : 'LOST'

  const [form, setForm] = useState({
    type: initialType,
    title: '',
    category: 'ELECTRONICS',
    description: '',
    privateVerificationNote: '',
    location: '',
    incidentDate: new Date().toISOString().slice(0, 10),
  })
  const [imageFile, setImageFile] = useState(null)
  const [previewUrl, setPreviewUrl] = useState('')
  const [error, setError] = useState('')
  const [fieldErrors, setFieldErrors] = useState({})
  const [submitting, setSubmitting] = useState(false)

  const navigate = useNavigate()
  const { showToast } = useToast()

  function updateField(name, value) {
    setForm((prev) => ({ ...prev, [name]: value }))
  }

  function handleFileChange(e) {
    const file = e.target.files?.[0]
    if (!file) {
      setImageFile(null)
      setPreviewUrl('')
      return
    }
    if (file.size > 5 * 1024 * 1024) {
      setError('Image size must not exceed 5 MB.')
      return
    }
    setError('')
    setImageFile(file)
    setPreviewUrl(URL.createObjectURL(file))
  }

  async function handleSubmit(e) {
    e.preventDefault()
    setError('')
    setFieldErrors({})
    setSubmitting(true)
    try {
      const created = await itemService.createItem(form, imageFile)
      showToast(`Item reported (${created.publicCode})!`, 'success')
      navigate(`/items/${created.id}`)
    } catch (err) {
      setError(err.message || 'Failed to submit item report.')
      if (err.fieldErrors) setFieldErrors(err.fieldErrors)
    } finally {
      setSubmitting(false)
    }
  }

  return (
    <div className="container page-section" style={{ maxWidth: 760 }}>
      <div className="page-header">
        <div>
          <h1 className="page-title">Report a {form.type === 'LOST' ? 'Lost' : 'Found'} Item</h1>
          <p className="page-subtitle">
            Provide clear details so the community can match and return the belonging safely.
          </p>
        </div>
      </div>

      <div className="card">
        <div className="card-body">
          <form onSubmit={handleSubmit} className="form-stack">
            {error && <div className="alert alert-error">{error}</div>}

            {form.type === 'FOUND' && (
              <div className="alert alert-info">
                <Info size={18} style={{ flexShrink: 0, marginTop: 2 }} />
                <div>
                  <strong>Protect ownership verification:</strong> Keep sensitive details (such as
                  serial numbers, lockscreen wallpapers, or exact wallet contents) out of the public
                  description so claimants must prove ownership.
                </div>
              </div>
            )}

            <div className="form-row">
              <div className="form-group">
                <label className="form-label" htmlFor="report-type">Report Type</label>
                <select
                  id="report-type"
                  className="form-control"
                  value={form.type}
                  onChange={(e) => updateField('type', e.target.value)}
                >
                  <option value="LOST">I Lost an Item</option>
                  <option value="FOUND">I Found an Item</option>
                </select>
              </div>

              <div className="form-group">
                <label className="form-label" htmlFor="report-category">Category</label>
                <select
                  id="report-category"
                  className="form-control"
                  value={form.category}
                  onChange={(e) => updateField('category', e.target.value)}
                >
                  {ITEM_CATEGORIES.map((c) => (
                    <option key={c.value} value={c.value}>
                      {c.label}
                    </option>
                  ))}
                </select>
              </div>
            </div>

            <div className="form-group">
              <label className="form-label" htmlFor="report-title">Item Name</label>
              <input
                id="report-title"
                type="text"
                className={`form-control ${fieldErrors.title ? 'error' : ''}`}
                placeholder="Example: Black Leather Wallet"
                value={form.title}
                onChange={(e) => updateField('title', e.target.value)}
                required
              />
              {fieldErrors.title && <span className="field-error">{fieldErrors.title}</span>}
            </div>

            <div className="form-group">
              <label className="form-label" htmlFor="report-description">Public Description</label>
              <textarea
                id="report-description"
                className={`form-control ${fieldErrors.description ? 'error' : ''}`}
                rows={4}
                placeholder="Describe general appearance, color, brand, or recognizable features..."
                value={form.description}
                onChange={(e) => updateField('description', e.target.value)}
                required
              />
              {fieldErrors.description && (
                <span className="field-error">{fieldErrors.description}</span>
              )}
            </div>

            {form.type === 'FOUND' && (
              <div className="form-group">
                <label className="form-label" htmlFor="report-private-note">
                  Private Verification Note (Optional — Only visible to you &amp; admins)
                </label>
                <textarea
                  id="report-private-note"
                  className="form-control"
                  rows={2}
                  placeholder="Record hidden identifiers (e.g. initials inside wallet, ID card name) to verify claims..."
                  value={form.privateVerificationNote}
                  onChange={(e) => updateField('privateVerificationNote', e.target.value)}
                />
              </div>
            )}

            <div className="form-row">
              <div className="form-group">
                <label className="form-label" htmlFor="report-location">
                  {form.type === 'LOST' ? 'Last Seen Location' : 'General Found Location'}
                </label>
                <input
                  id="report-location"
                  type="text"
                  className={`form-control ${fieldErrors.location ? 'error' : ''}`}
                  placeholder="Example: Central Library, 2nd Floor"
                  value={form.location}
                  onChange={(e) => updateField('location', e.target.value)}
                  required
                />
                {fieldErrors.location && <span className="field-error">{fieldErrors.location}</span>}
              </div>

              <div className="form-group">
                <label className="form-label" htmlFor="report-date">
                  {form.type === 'LOST' ? 'Date Lost' : 'Date Found'}
                </label>
                <input
                  id="report-date"
                  type="date"
                  className={`form-control ${fieldErrors.incidentDate ? 'error' : ''}`}
                  max={new Date().toISOString().slice(0, 10)}
                  value={form.incidentDate}
                  onChange={(e) => updateField('incidentDate', e.target.value)}
                  required
                />
                {fieldErrors.incidentDate && (
                  <span className="field-error">{fieldErrors.incidentDate}</span>
                )}
              </div>
            </div>

            <div className="form-group">
              <label className="form-label" htmlFor="report-photo">Item Photo (Optional, max 5 MB)</label>
              <label
                htmlFor="report-photo"
                style={{
                  border: '1px dashed var(--border-medium)',
                  borderRadius: 'var(--radius-sm)',
                  padding: '18px',
                  display: 'flex',
                  alignItems: 'center',
                  gap: 12,
                  cursor: 'pointer',
                  background: 'var(--bg-page)',
                }}
              >
                <Upload size={18} color="var(--text-muted)" />
                <span style={{ fontSize: '0.9rem', color: 'var(--text-secondary)' }}>
                  {imageFile ? imageFile.name : 'Choose a JPEG, PNG, or WEBP image...'}
                </span>
                <input
                  id="report-photo"
                  type="file"
                  accept="image/jpeg,image/png,image/webp,image/gif"
                  onChange={handleFileChange}
                  style={{ display: 'none' }}
                />
              </label>
              {previewUrl && (
                <img
                  src={previewUrl}
                  alt="Preview"
                  style={{
                    marginTop: 10,
                    maxHeight: 220,
                    borderRadius: 'var(--radius-sm)',
                    border: '1px solid var(--border-light)',
                    objectFit: 'cover',
                  }}
                />
              )}
            </div>

            <div style={{ display: 'flex', justifyContent: 'flex-end', gap: 12 }}>
              <button type="button" className="btn btn-secondary" onClick={() => navigate(-1)}>
                Cancel
              </button>
              <button type="submit" className="btn btn-primary" disabled={submitting}>
                {submitting ? 'Submitting Report...' : 'Submit Report'}
              </button>
            </div>
          </form>
        </div>
      </div>
    </div>
  )
}
