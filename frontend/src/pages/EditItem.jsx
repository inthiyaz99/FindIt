import { useEffect, useState } from 'react'
import { useNavigate, useParams } from 'react-router-dom'
import { Upload } from 'lucide-react'
import { itemService } from '../services/itemService'
import { resolveAssetUrl } from '../services/apiClient'
import { ITEM_CATEGORIES } from '../utils/formatters'
import { useAuth } from '../hooks/useAuth'
import { useToast } from '../hooks/useToast'
import LoadingSpinner from '../components/LoadingSpinner'

export default function EditItem() {
  const { id } = useParams()
  const { user } = useAuth()
  const { showToast } = useToast()
  const navigate = useNavigate()

  const [form, setForm] = useState(null)
  const [currentImage, setCurrentImage] = useState('')
  const [loading, setLoading] = useState(true)
  const [saving, setSaving] = useState(false)
  const [error, setError] = useState('')

  useEffect(() => {
    itemService
      .getItemById(id)
      .then((item) => {
        if (item.reporterId !== user?.id) {
          navigate(`/items/${id}`, { replace: true })
          return
        }
        setForm({
          type: item.type,
          title: item.title,
          category: item.category,
          description: item.description,
          privateVerificationNote: item.privateVerificationNote || '',
          location: item.location,
          incidentDate: item.incidentDate,
        })
        setCurrentImage(item.imageUrl || '')
      })
      .catch((err) => setError(err.message || 'Unable to load listing.'))
      .finally(() => setLoading(false))
  }, [id, user?.id, navigate])

  async function handleSubmit(e) {
    e.preventDefault()
    setError('')
    setSaving(true)
    try {
      await itemService.updateItem(id, form)
      showToast('Listing updated successfully.', 'success')
      navigate(`/items/${id}`)
    } catch (err) {
      setError(err.message || 'Failed to update listing.')
    } finally {
      setSaving(false)
    }
  }

  async function handleImageReplace(e) {
    const file = e.target.files?.[0]
    if (!file) return
    try {
      const updated = await itemService.uploadItemImage(id, file)
      setCurrentImage(updated.imageUrl || '')
      showToast('Item photo updated.', 'success')
    } catch (err) {
      showToast(err.message || 'Failed to upload image.', 'error')
    }
  }

  if (loading) {
    return (
      <div className="container page-section">
        <LoadingSpinner label="Loading listing..." />
      </div>
    )
  }

  if (!form) {
    return (
      <div className="container page-section">
        <div className="alert alert-error">{error || 'Listing not found.'}</div>
      </div>
    )
  }

  return (
    <div className="container page-section" style={{ maxWidth: 760 }}>
      <div className="page-header">
        <div>
          <h1 className="page-title">Edit Item Listing</h1>
          <p className="page-subtitle">Update your listing details or replace the item photo.</p>
        </div>
      </div>

      <div className="card">
        <div className="card-body">
          <form onSubmit={handleSubmit} className="form-stack">
            {error && <div className="alert alert-error">{error}</div>}

            <div className="form-row">
              <div className="form-group">
                <label className="form-label" htmlFor="edit-type">Report Type</label>
                <select
                  id="edit-type"
                  className="form-control"
                  value={form.type}
                  onChange={(e) => setForm({ ...form, type: e.target.value })}
                >
                  <option value="LOST">Lost Item</option>
                  <option value="FOUND">Found Item</option>
                </select>
              </div>
              <div className="form-group">
                <label className="form-label" htmlFor="edit-category">Category</label>
                <select
                  id="edit-category"
                  className="form-control"
                  value={form.category}
                  onChange={(e) => setForm({ ...form, category: e.target.value })}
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
              <label className="form-label" htmlFor="edit-title">Item Name</label>
              <input
                id="edit-title"
                className="form-control"
                value={form.title}
                onChange={(e) => setForm({ ...form, title: e.target.value })}
                required
              />
            </div>

            <div className="form-group">
              <label className="form-label" htmlFor="edit-desc">Description</label>
              <textarea
                id="edit-desc"
                className="form-control"
                rows={4}
                value={form.description}
                onChange={(e) => setForm({ ...form, description: e.target.value })}
                required
              />
            </div>

            {form.type === 'FOUND' && (
              <div className="form-group">
                <label className="form-label" htmlFor="edit-private">Private Verification Note</label>
                <textarea
                  id="edit-private"
                  className="form-control"
                  rows={2}
                  value={form.privateVerificationNote}
                  onChange={(e) => setForm({ ...form, privateVerificationNote: e.target.value })}
                />
              </div>
            )}

            <div className="form-row">
              <div className="form-group">
                <label className="form-label" htmlFor="edit-location">Location</label>
                <input
                  id="edit-location"
                  className="form-control"
                  value={form.location}
                  onChange={(e) => setForm({ ...form, location: e.target.value })}
                  required
                />
              </div>
              <div className="form-group">
                <label className="form-label" htmlFor="edit-date">Date</label>
                <input
                  id="edit-date"
                  type="date"
                  className="form-control"
                  value={form.incidentDate}
                  onChange={(e) => setForm({ ...form, incidentDate: e.target.value })}
                  required
                />
              </div>
            </div>

            <div className="form-group">
              <label className="form-label">Item Photo</label>
              {currentImage && (
                <img
                  src={resolveAssetUrl(currentImage)}
                  alt="Current"
                  style={{ maxHeight: 180, borderRadius: 8, marginBottom: 8, objectFit: 'cover' }}
                />
              )}
              <label className="btn btn-secondary btn-sm" style={{ width: 'fit-content' }}>
                <Upload size={15} /> Upload New Photo
                <input
                  type="file"
                  accept="image/jpeg,image/png,image/webp,image/gif"
                  onChange={handleImageReplace}
                  style={{ display: 'none' }}
                />
              </label>
            </div>

            <div style={{ display: 'flex', justifyContent: 'flex-end', gap: 10 }}>
              <button type="button" className="btn btn-secondary" onClick={() => navigate(`/items/${id}`)}>
                Cancel
              </button>
              <button type="submit" className="btn btn-primary" disabled={saving}>
                {saving ? 'Saving...' : 'Save Changes'}
              </button>
            </div>
          </form>
        </div>
      </div>
    </div>
  )
}
