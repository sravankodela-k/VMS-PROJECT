import { useState } from 'react'
import { Link } from 'react-router-dom'
import Alert from '../../components/common/Alert'
import Badge from '../../components/common/Badge'
import PageHeader from '../../components/common/PageHeader'
import { TextField } from '../../components/forms/FormField'
import { useAuth } from '../../hooks/useAuth'
import { useToast } from '../../hooks/useToast'
import { authService } from '../../services/authService'
import { ROLE_LABELS } from '../../utils/constants'
import { formatDateTime } from '../../utils/format'
import { PHONE_RE } from '../../utils/validators'

export default function ProfilePage() {
  const { user, refreshProfile } = useAuth()
  const toast = useToast()
  const [form, setForm] = useState({ fullName: user.fullName, phone: user.phone || '' })
  const [errors, setErrors] = useState({})
  const [serverError, setServerError] = useState('')
  const [busy, setBusy] = useState(false)

  const submit = async (event) => {
    event.preventDefault()
    const next = {}
    if (!form.fullName.trim()) next.fullName = 'Full name is required'
    if (!PHONE_RE.test(form.phone.trim())) next.phone = 'Enter a valid phone number'
    setErrors(next)
    if (Object.keys(next).length) return
    setBusy(true)
    setServerError('')
    try {
      await authService.updateProfile(form.fullName.trim(), form.phone.trim())
      await refreshProfile()
      toast.success('Profile updated')
    } catch (e) {
      setServerError(e.message)
      setErrors(e.errors || {})
    } finally {
      setBusy(false)
    }
  }

  return (
    <>
      <PageHeader title="My profile" subtitle="Your account details and access." actions={<Link className="btn btn-ghost" to="/change-password">Change password</Link>} />
      <div className="two-col">
        <section className="card">
          <h2>Personal details</h2>
          <form onSubmit={submit} noValidate>
            <Alert>{serverError}</Alert>
            <TextField label="Email" value={user.email} disabled hint="Your email is your sign-in name and cannot be changed here." />
            <TextField label="Full name" value={form.fullName} onChange={(e) => setForm({ ...form, fullName: e.target.value })} error={errors.fullName} required />
            <TextField label="Phone" value={form.phone} onChange={(e) => setForm({ ...form, phone: e.target.value })} error={errors.phone} />
            <button className="btn btn-primary" disabled={busy}>{busy ? 'Saving…' : 'Save changes'}</button>
          </form>
        </section>
        <section className="card">
          <h2>Access</h2>
          <p><span className="muted">Role</span><br /><Badge tone="info">{ROLE_LABELS[user.role] || user.roleDisplayName}</Badge></p>
          <p><span className="muted">Last sign-in</span><br />{formatDateTime(user.lastLoginAt)}</p>
          <p className="muted">Permissions ({user.permissions.length})</p>
          <div className="chips">
            {user.permissions.length === 0 && <span className="muted">No administrative permissions</span>}
            {user.permissions.map((p) => <span key={p} className="chip">{p}</span>)}
          </div>
        </section>
      </div>
    </>
  )
}
