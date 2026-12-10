import { useState } from 'react'
import Alert from '../common/Alert'
import Modal from '../common/Modal'
import { TextAreaField } from '../forms/FormField'

/** Asks for a written reason (reject / suspend a client, reject a document). onSubmit(reason) may throw. */
export default function ReasonDialog({ title, intro, label = 'Reason', confirmLabel = 'Confirm', minLength = 5, danger = true, onSubmit, onClose }) {
  const [reason, setReason] = useState('')
  const [error, setError] = useState('')
  const [serverError, setServerError] = useState('')
  const [busy, setBusy] = useState(false)

  const submit = async (event) => {
    event.preventDefault()
    if (reason.trim().length < minLength) {
      setError(`Enter at least ${minLength} characters`)
      return
    }
    setBusy(true)
    setServerError('')
    try {
      await onSubmit(reason.trim())
    } catch (e) {
      setServerError(e.message)
      setBusy(false)
    }
  }

  return (
    <Modal
      title={title}
      onClose={busy ? () => {} : onClose}
      footer={
        <>
          <button type="button" className="btn btn-ghost" onClick={onClose} disabled={busy}>Cancel</button>
          <button type="submit" form="reason-form" className={`btn ${danger ? 'btn-danger' : 'btn-primary'}`} disabled={busy}>{busy ? 'Please wait…' : confirmLabel}</button>
        </>
      }
    >
      <form id="reason-form" onSubmit={submit} noValidate>
        <Alert>{serverError}</Alert>
        {intro && <p className="muted">{intro}</p>}
        <TextAreaField label={label} value={reason} maxLength={500} onChange={(e) => { setReason(e.target.value); setError('') }} error={error} autoFocus required />
      </form>
    </Modal>
  )
}
