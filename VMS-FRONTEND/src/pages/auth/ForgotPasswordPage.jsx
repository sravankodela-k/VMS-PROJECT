import { useState } from 'react'
import { Link } from 'react-router-dom'
import Alert from '../../components/common/Alert'
import { TextField } from '../../components/forms/FormField'
import AuthLayout from '../../layouts/AuthLayout'
import { authService } from '../../services/authService'
import { EMAIL_RE } from '../../utils/validators'

export default function ForgotPasswordPage() {
  const [email, setEmail] = useState('')
  const [error, setError] = useState('')
  const [serverError, setServerError] = useState('')
  const [done, setDone] = useState('')
  const [busy, setBusy] = useState(false)

  const submit = async (event) => {
    event.preventDefault()
    if (!EMAIL_RE.test(email.trim())) {
      setError('Enter a valid email address')
      return
    }
    setBusy(true)
    setServerError('')
    try {
      setDone(await authService.forgotPassword(email.trim()))
    } catch (e) {
      setServerError(e.message)
    } finally {
      setBusy(false)
    }
  }

  return (
    <AuthLayout
      title="Forgot your password?"
      subtitle="Enter your account email and we will send you a link to choose a new password."
      footer={<Link to="/login">← Back to sign in</Link>}
    >
      {done ? (
        <Alert type="success">{done}</Alert>
      ) : (
        <form onSubmit={submit} noValidate>
          <Alert>{serverError}</Alert>
          <TextField
            label="Email"
            type="email"
            autoComplete="username"
            value={email}
            onChange={(e) => { setEmail(e.target.value); setError('') }}
            error={error}
            autoFocus
            required
          />
          <button className="btn btn-primary btn-block" disabled={busy}>
            {busy ? 'Sending…' : 'Send reset link'}
          </button>
        </form>
      )}
    </AuthLayout>
  )
}
