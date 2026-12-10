import { useState } from 'react'
import { Link, useSearchParams } from 'react-router-dom'
import Alert from '../../components/common/Alert'
import { PasswordField } from '../../components/forms/FormField'
import PasswordStrength from '../../components/forms/PasswordStrength'
import AuthLayout from '../../layouts/AuthLayout'
import { authService } from '../../services/authService'
import { PASSWORD_MESSAGE, PASSWORD_RE } from '../../utils/validators'

export default function ResetPasswordPage() {
  const [params] = useSearchParams()
  const token = params.get('token')
  const [form, setForm] = useState({ password: '', confirm: '' })
  const [errors, setErrors] = useState({})
  const [serverError, setServerError] = useState('')
  const [done, setDone] = useState('')
  const [busy, setBusy] = useState(false)

  const submit = async (event) => {
    event.preventDefault()
    const next = {}
    if (!PASSWORD_RE.test(form.password)) next.password = PASSWORD_MESSAGE
    if (form.confirm !== form.password) next.confirm = 'Passwords do not match'
    setErrors(next)
    if (Object.keys(next).length) return

    setBusy(true)
    setServerError('')
    try {
      setDone(await authService.resetPassword(token, form.password))
    } catch (e) {
      setServerError(e.message)
      setErrors(e.errors || {})
    } finally {
      setBusy(false)
    }
  }

  if (!token) {
    return (
      <AuthLayout title="Invalid reset link" footer={<Link to="/forgot-password">Request a new link</Link>}>
        <Alert>This password reset link is missing its token. Please request a new one.</Alert>
      </AuthLayout>
    )
  }

  return (
    <AuthLayout title="Choose a new password" subtitle="Your new password must meet the security policy below.">
      {done ? (
        <>
          <Alert type="success">{done}</Alert>
          <Link className="btn btn-primary btn-block" to="/login">Go to sign in</Link>
        </>
      ) : (
        <form onSubmit={submit} noValidate>
          <Alert>{serverError}</Alert>
          <PasswordField
            label="New password"
            autoComplete="new-password"
            value={form.password}
            onChange={(e) => { setForm({ ...form, password: e.target.value }); setErrors({}) }}
            error={errors.password || errors.newPassword}
            required
          />
          <PasswordStrength password={form.password} />
          <PasswordField
            label="Confirm new password"
            autoComplete="new-password"
            value={form.confirm}
            onChange={(e) => { setForm({ ...form, confirm: e.target.value }); setErrors({}) }}
            error={errors.confirm}
            required
          />
          <button className="btn btn-primary btn-block" disabled={busy}>
            {busy ? 'Saving…' : 'Reset password'}
          </button>
        </form>
      )}
    </AuthLayout>
  )
}
