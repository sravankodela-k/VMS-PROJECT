import { useState } from 'react'
import { useNavigate } from 'react-router-dom'
import Alert from '../../components/common/Alert'
import PageHeader from '../../components/common/PageHeader'
import { PasswordField } from '../../components/forms/FormField'
import PasswordStrength from '../../components/forms/PasswordStrength'
import { useAuth } from '../../hooks/useAuth'
import { useToast } from '../../hooks/useToast'
import { authService } from '../../services/authService'
import { PASSWORD_MESSAGE, PASSWORD_RE } from '../../utils/validators'

export default function ChangePasswordPage() {
  const { user, refreshProfile } = useAuth()
  const toast = useToast()
  const navigate = useNavigate()
  const [form, setForm] = useState({ current: '', password: '', confirm: '' })
  const [errors, setErrors] = useState({})
  const [serverError, setServerError] = useState('')
  const [busy, setBusy] = useState(false)

  const update = (name) => (event) => {
    setForm((f) => ({ ...f, [name]: event.target.value }))
    setErrors({})
  }

  const submit = async (event) => {
    event.preventDefault()
    const next = {}
    if (!form.current) next.current = 'Current password is required'
    if (!PASSWORD_RE.test(form.password)) next.password = PASSWORD_MESSAGE
    if (form.confirm !== form.password) next.confirm = 'Passwords do not match'
    setErrors(next)
    if (Object.keys(next).length) return

    setBusy(true)
    setServerError('')
    try {
      const message = await authService.changePassword(form.current, form.password)
      toast.success(message)
      await refreshProfile()
      navigate('/dashboard', { replace: true })
    } catch (e) {
      setServerError(e.message)
      setErrors(e.errors || {})
    } finally {
      setBusy(false)
    }
  }

  return (
    <>
      <PageHeader title="Change password" subtitle="Changing your password signs you out of all other devices." />
      {user.mustChangePassword && <Alert type="warning">You must set a new password before you can continue.</Alert>}
      <section className="card narrow">
        <form onSubmit={submit} noValidate>
          <Alert>{serverError}</Alert>
          <PasswordField label="Current password" autoComplete="current-password" value={form.current} onChange={update('current')} error={errors.current || errors.currentPassword} required />
          <PasswordField label="New password" autoComplete="new-password" value={form.password} onChange={update('password')} error={errors.password || errors.newPassword} required />
          <PasswordStrength password={form.password} />
          <PasswordField label="Confirm new password" autoComplete="new-password" value={form.confirm} onChange={update('confirm')} error={errors.confirm} required />
          <button className="btn btn-primary" disabled={busy}>{busy ? 'Saving…' : 'Update password'}</button>
        </form>
      </section>
    </>
  )
}
