import { useState } from 'react'
import { Link, useLocation, useNavigate } from 'react-router-dom'
import Alert from '../../components/common/Alert'
import { PasswordField, TextField } from '../../components/forms/FormField'
import { useAuth } from '../../hooks/useAuth'
import AuthLayout from '../../layouts/AuthLayout'
import { EMAIL_RE } from '../../utils/validators'

export default function LoginPage() {
  const { login, verifyOtp, notice, clearNotice } = useAuth()
  const navigate = useNavigate()
  const location = useLocation()
  const redirectTo = location.state?.from?.pathname || '/dashboard'

  const [form, setForm] = useState({ email: '', password: '' })
  const [challenge, setChallenge] = useState(null) // { challengeId, maskedEmail, otpExpiryMinutes }
  const [otp, setOtp] = useState('')
  const [errors, setErrors] = useState({})
  const [serverError, setServerError] = useState('')
  const [busy, setBusy] = useState(false)

  const setField = (name) => (event) => {
    setForm((f) => ({ ...f, [name]: event.target.value }))
    setErrors((e) => ({ ...e, [name]: undefined }))
  }

  const submitCredentials = async (event) => {
    event.preventDefault()
    const next = {}
    if (!EMAIL_RE.test(form.email.trim())) next.email = 'Enter a valid email address'
    if (!form.password) next.password = 'Password is required'
    setErrors(next)
    if (Object.keys(next).length) return

    setBusy(true)
    setServerError('')
    clearNotice()
    try {
      const result = await login(form.email.trim(), form.password)
      if (result.otpRequired) {
        setChallenge(result)
      } else {
        navigate(redirectTo, { replace: true })
      }
    } catch (error) {
      setServerError(error.message)
      setErrors(error.errors || {})
    } finally {
      setBusy(false)
    }
  }

  const submitOtp = async (event) => {
    event.preventDefault()
    if (!/^\d{6}$/.test(otp)) {
      setErrors({ otp: 'Enter the 6-digit code' })
      return
    }
    setBusy(true)
    setServerError('')
    try {
      await verifyOtp(challenge.challengeId, otp)
      navigate(redirectTo, { replace: true })
    } catch (error) {
      setServerError(error.message)
      if (['OTP_ATTEMPTS_EXCEEDED', 'OTP_EXPIRED'].includes(error.code) || (error.code === 'OTP_INVALID' && error.message.includes('sign in again'))) {
        setChallenge(null)
        setOtp('')
      }
    } finally {
      setBusy(false)
    }
  }

  if (challenge) {
    return (
      <AuthLayout
        title="Verify it's you"
        subtitle={`We sent a 6-digit code to ${challenge.maskedEmail}. It expires in ${challenge.otpExpiryMinutes} minutes.`}
        footer={
          <button type="button" className="link-btn" onClick={() => { setChallenge(null); setOtp(''); setServerError('') }}>
            ← Back to sign in
          </button>
        }
      >
        <form onSubmit={submitOtp} noValidate>
          <Alert>{serverError}</Alert>
          <TextField
            label="Verification code"
            inputMode="numeric"
            autoComplete="one-time-code"
            maxLength={6}
            value={otp}
            onChange={(e) => { setOtp(e.target.value.replace(/\D/g, '')); setErrors({}) }}
            error={errors.otp}
            autoFocus
            required
          />
          <button className="btn btn-primary btn-block" disabled={busy}>
            {busy ? 'Verifying…' : 'Verify and sign in'}
          </button>
        </form>
      </AuthLayout>
    )
  }

  return (
    <AuthLayout
      title="Welcome back"
      subtitle="Sign in to your Vendor Management System account."
      footer={
        <>
          <Link to="/forgot-password">Forgot your password?</Link>
          <br />
          New client company? <Link to="/register">Register your company</Link>
          <br />
          Staffing agency? <Link to="/register-vendor">Register as a vendor</Link>
        </>
      }
    >
      <form onSubmit={submitCredentials} noValidate>
        <Alert type="info" onClose={clearNotice}>{notice}</Alert>
        <Alert>{serverError}</Alert>
        <TextField
          label="Email"
          type="email"
          autoComplete="username"
          value={form.email}
          onChange={setField('email')}
          error={errors.email}
          autoFocus
          required
        />
        <PasswordField
          label="Password"
          autoComplete="current-password"
          value={form.password}
          onChange={setField('password')}
          error={errors.password}
          required
        />
        <button className="btn btn-primary btn-block" disabled={busy}>
          {busy ? 'Signing in…' : 'Sign in'}
        </button>
      </form>
    </AuthLayout>
  )
}
