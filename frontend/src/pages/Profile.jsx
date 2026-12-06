import { useState } from 'react'
import { Camera, KeyRound, User as UserIcon } from 'lucide-react'
import { authService } from '../services/authService'
import { resolveAssetUrl } from '../services/apiClient'
import { formatDate } from '../utils/formatters'
import { useAuth } from '../hooks/useAuth'
import { useToast } from '../hooks/useToast'
import StatusBadge from '../components/StatusBadge'

export function ProfilePanel() {
  const { user, updateUserState } = useAuth()
  const { showToast } = useToast()

  const [fullName, setFullName] = useState(user?.fullName || '')
  const [phoneNumber, setPhoneNumber] = useState(user?.phoneNumber || '')
  const [savingProfile, setSavingProfile] = useState(false)
  const [profileError, setProfileError] = useState('')

  const [pwForm, setPwForm] = useState({
    currentPassword: '',
    newPassword: '',
    confirmNewPassword: '',
  })
  const [savingPw, setSavingPw] = useState(false)
  const [pwError, setPwError] = useState('')

  const avatarSrc = resolveAssetUrl(user?.profileImageUrl)

  async function handleProfileSubmit(e) {
    e.preventDefault()
    setProfileError('')
    setSavingProfile(true)
    try {
      const updated = await authService.updateProfile({
        fullName: fullName.trim(),
        phoneNumber: phoneNumber.trim(),
      })
      updateUserState(updated)
      showToast('Profile details updated.', 'success')
    } catch (err) {
      setProfileError(err.message || 'Failed to update profile.')
    } finally {
      setSavingProfile(false)
    }
  }

  async function handleAvatarUpload(e) {
    const file = e.target.files?.[0]
    if (!file) return
    try {
      const updated = await authService.uploadAvatar(file)
      updateUserState(updated)
      showToast('Profile picture updated.', 'success')
    } catch (err) {
      showToast(err.message || 'Unable to upload profile picture.', 'error')
    }
  }

  async function handlePasswordSubmit(e) {
    e.preventDefault()
    setPwError('')
    if (pwForm.newPassword.length < 8) {
      setPwError('New password must be at least 8 characters long.')
      return
    }
    if (pwForm.newPassword !== pwForm.confirmNewPassword) {
      setPwError('New passwords do not match.')
      return
    }
    setSavingPw(true)
    try {
      await authService.changePassword(pwForm)
      setPwForm({ currentPassword: '', newPassword: '', confirmNewPassword: '' })
      showToast('Password updated successfully.', 'success')
    } catch (err) {
      setPwError(err.message || 'Failed to change password.')
    } finally {
      setSavingPw(false)
    }
  }

  return (
    <div style={{ display: 'flex', flexDirection: 'column', gap: 24 }}>
      {/* Account Summary & Avatar */}
      <div className="card">
        <div className="card-body" style={{ display: 'flex', alignItems: 'center', gap: 20, flexWrap: 'wrap' }}>
          <div
            style={{
              width: 80,
              height: 80,
              borderRadius: '50%',
              background: 'var(--bg-subtle)',
              border: '1px solid var(--border-light)',
              overflow: 'hidden',
              display: 'flex',
              alignItems: 'center',
              justifyContent: 'center',
              flexShrink: 0,
            }}
          >
            {avatarSrc ? (
              <img
                src={avatarSrc}
                alt={user?.fullName}
                style={{ width: '100%', height: '100%', objectFit: 'cover' }}
              />
            ) : (
              <UserIcon size={32} color="var(--text-muted)" />
            )}
          </div>

          <div style={{ flex: 1, minWidth: 220 }}>
            <h2 style={{ fontSize: '1.2rem', fontWeight: 600 }}>{user?.fullName}</h2>
            <p style={{ color: 'var(--text-muted)', fontSize: '0.9rem', marginBottom: 8 }}>
              {user?.email}
            </p>
            <div style={{ display: 'flex', gap: 8, alignItems: 'center', flexWrap: 'wrap' }}>
              <StatusBadge value={user?.status} />
              <span className="badge badge-neutral">Role: {user?.role}</span>
              <span style={{ fontSize: '0.8rem', color: 'var(--text-muted)' }}>
                Member since {formatDate(user?.createdAt)}
              </span>
            </div>
          </div>

          <label className="btn btn-secondary btn-sm">
            <Camera size={15} /> Change Photo
            <input
              type="file"
              accept="image/jpeg,image/png,image/webp,image/gif"
              onChange={handleAvatarUpload}
              style={{ display: 'none' }}
            />
          </label>
        </div>
      </div>

      {/* Personal Details */}
      <div className="card">
        <div className="card-body">
          <h3 style={{ fontSize: '1.05rem', fontWeight: 600, marginBottom: 16 }}>
            Personal Information
          </h3>
          <form onSubmit={handleProfileSubmit} className="form-stack">
            {profileError && <div className="alert alert-error">{profileError}</div>}

            <div className="form-row">
              <div className="form-group">
                <label className="form-label" htmlFor="prof-name">Full Name</label>
                <input
                  id="prof-name"
                  className="form-control"
                  value={fullName}
                  onChange={(e) => setFullName(e.target.value)}
                  required
                />
              </div>

              <div className="form-group">
                <label className="form-label" htmlFor="prof-phone">Phone Number (Private)</label>
                <input
                  id="prof-phone"
                  className="form-control"
                  placeholder="Optional contact number"
                  value={phoneNumber}
                  onChange={(e) => setPhoneNumber(e.target.value)}
                />
                <span className="form-hint">Never shown publicly on item listings.</span>
              </div>
            </div>

            <div className="form-group">
              <label className="form-label" htmlFor="prof-email">Email Address</label>
              <input
                id="prof-email"
                className="form-control"
                value={user?.email || ''}
                disabled
                style={{ background: 'var(--bg-subtle)' }}
              />
            </div>

            <div>
              <button type="submit" className="btn btn-primary" disabled={savingProfile}>
                {savingProfile ? 'Saving...' : 'Save Changes'}
              </button>
            </div>
          </form>
        </div>
      </div>

      {/* Change Password */}
      <div className="card">
        <div className="card-body">
          <h3 style={{ fontSize: '1.05rem', fontWeight: 600, marginBottom: 16, display: 'flex', alignItems: 'center', gap: 8 }}>
            <KeyRound size={17} /> Security &amp; Password
          </h3>
          <form onSubmit={handlePasswordSubmit} className="form-stack">
            {pwError && <div className="alert alert-error">{pwError}</div>}

            <div className="form-group">
              <label className="form-label" htmlFor="pw-current">Current Password</label>
              <input
                id="pw-current"
                type="password"
                className="form-control"
                value={pwForm.currentPassword}
                onChange={(e) => setPwForm({ ...pwForm, currentPassword: e.target.value })}
                required
              />
            </div>

            <div className="form-row">
              <div className="form-group">
                <label className="form-label" htmlFor="pw-new">New Password</label>
                <input
                  id="pw-new"
                  type="password"
                  className="form-control"
                  value={pwForm.newPassword}
                  onChange={(e) => setPwForm({ ...pwForm, newPassword: e.target.value })}
                  required
                />
              </div>

              <div className="form-group">
                <label className="form-label" htmlFor="pw-confirm">Confirm New Password</label>
                <input
                  id="pw-confirm"
                  type="password"
                  className="form-control"
                  value={pwForm.confirmNewPassword}
                  onChange={(e) => setPwForm({ ...pwForm, confirmNewPassword: e.target.value })}
                  required
                />
              </div>
            </div>

            <div>
              <button type="submit" className="btn btn-secondary" disabled={savingPw}>
                {savingPw ? 'Updating Password...' : 'Update Password'}
              </button>
            </div>
          </form>
        </div>
      </div>
    </div>
  )
}

export default function Profile() {
  return (
    <div className="container page-section" style={{ maxWidth: 820 }}>
      <div className="page-header">
        <div>
          <h1 className="page-title">Profile Settings</h1>
          <p className="page-subtitle">Manage your account details, profile picture, and password.</p>
        </div>
      </div>
      <ProfilePanel />
    </div>
  )
}
