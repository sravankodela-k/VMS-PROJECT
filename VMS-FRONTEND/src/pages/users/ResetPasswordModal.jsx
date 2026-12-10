import { useState } from 'react'
import Alert from '../../components/common/Alert'
import Modal from '../../components/common/Modal'
import { TextField } from '../../components/forms/FormField'
import { useToast } from '../../hooks/useToast'
import { userService } from '../../services/userService'
import { generatePassword, PASSWORD_MESSAGE, PASSWORD_RE } from '../../utils/validators'

export default function ResetPasswordModal({ user, onClose, onDone }) {
  const toast = useToast()
  const [password, setPassword] = useState(() => generatePassword())
  const [error, setError] = useState('')
  const [serverError, setServerError] = useState('')
  const [busy, setBusy] = useState(false)

  const copy = async () => {
    try {
      await navigator.clipboard.writeText(password)
      toast.info('Password copied to clipboard')
    } catch {
      toast.error('Could not copy. Select the text and copy it manually.')
    }
  }

  const submit = async (event) => {
    event.preventDefault()
    if (!PASSWORD_RE.test(password)) {
      setError(PASSWORD_MESSAGE)
      return
    }
    setBusy(true)
    setServerError('')
    try {
      toast.success(await userService.resetPassword(user.id, password))
      onDone()
    } catch (e) {
      setServerError(e.message)
    } finally {
      setBusy(false)
    }
  }

  return (
    <Modal
      title={`Reset password for ${user.fullName}`}
      onClose={onClose}
      footer={
        <>
          <button type="button" className="btn btn-ghost" onClick={onClose} disabled={busy}>Cancel</button>
          <button type="submit" form="reset-form" className="btn btn-primary" disabled={busy}>{busy ? 'Saving…' : 'Set temporary password'}</button>
        </>
      }
    >
      <form id="reset-form" onSubmit={submit} noValidate>
        <Alert>{serverError}</Alert>
        <p className="muted">The user is signed out of every device and must choose a new password at next sign-in. Share the temporary password securely.</p>
        <TextField label="Temporary password" value={password} onChange={(e) => { setPassword(e.target.value); setError('') }} error={error} required />
        <div className="row-gap">
          <button type="button" className="btn btn-ghost btn-sm" onClick={() => { setPassword(generatePassword()); setError('') }}>Generate another</button>
          <button type="button" className="btn btn-ghost btn-sm" onClick={copy}>Copy</button>
        </div>
      </form>
    </Modal>
  )
}
