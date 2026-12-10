import { useState } from 'react'
import Alert from '../common/Alert'
import Modal from '../common/Modal'
import { TextAreaField, TextField } from '../forms/FormField'
import { useToast } from '../../hooks/useToast'

const NUMBER_RE = /^[A-Za-z0-9/\-_.]{3,50}$/

export default function AgreementFormModal({ agreement, scope, onClose, onSaved }) {
  const toast = useToast()
  const editing = Boolean(agreement)
  const [form, setForm] = useState({
    agreementNumber: agreement?.agreementNumber || '',
    title: agreement?.title || '',
    effectiveDate: agreement?.effectiveDate || '',
    expiryDate: agreement?.expiryDate || '',
    replacementGuaranteeDays: agreement?.replacementGuaranteeDays ?? 90,
    notes: agreement?.notes || '',
  })
  const [errors, setErrors] = useState({})
  const [serverError, setServerError] = useState('')
  const [busy, setBusy] = useState(false)

  const update = (name) => (event) => {
    setForm((f) => ({ ...f, [name]: event.target.value }))
    setErrors((e) => ({ ...e, [name]: undefined }))
  }

  const submit = async (event) => {
    event.preventDefault()
    const next = {}
    if (!NUMBER_RE.test(form.agreementNumber.trim())) next.agreementNumber = 'Use 3-50 letters, digits or / - _ .'
    if (!form.title.trim()) next.title = 'Title is required'
    if (!form.effectiveDate) next.effectiveDate = 'Effective date is required'
    if (form.expiryDate && form.effectiveDate && form.expiryDate < form.effectiveDate) next.expiryDate = 'Expiry cannot be before the effective date'
    const days = Number(form.replacementGuaranteeDays)
    if (!Number.isInteger(days) || days < 0 || days > 365) next.replacementGuaranteeDays = 'Enter 0 to 365 days'
    setErrors(next)
    if (Object.keys(next).length) return

    setBusy(true)
    setServerError('')
    const payload = {
      agreementNumber: form.agreementNumber.trim(),
      title: form.title.trim(),
      effectiveDate: form.effectiveDate,
      expiryDate: form.expiryDate || null,
      replacementGuaranteeDays: days,
      notes: form.notes.trim(),
    }
    try {
      if (editing) await scope.agreements.update(agreement.id, payload)
      else await scope.agreements.create(payload)
      toast.success(editing ? 'Agreement updated' : 'Agreement added')
      onSaved()
    } catch (e) {
      setServerError(e.message)
      setErrors(e.errors || {})
    } finally {
      setBusy(false)
    }
  }

  return (
    <Modal
      title={editing ? `Edit ${agreement.agreementNumber}` : 'Add agreement'}
      onClose={onClose}
      footer={
        <>
          <button type="button" className="btn btn-ghost" onClick={onClose} disabled={busy}>Cancel</button>
          <button type="submit" form="agreement-form" className="btn btn-primary" disabled={busy}>{busy ? 'Saving…' : 'Save agreement'}</button>
        </>
      }
    >
      <form id="agreement-form" onSubmit={submit} noValidate>
        <Alert>{serverError}</Alert>
        <TextField label="Agreement number" value={form.agreementNumber} onChange={update('agreementNumber')} error={errors.agreementNumber} required />
        <TextField label="Title" value={form.title} onChange={update('title')} error={errors.title} required />
        <div className="form-grid">
          <TextField label="Effective date" type="date" value={form.effectiveDate} onChange={update('effectiveDate')} error={errors.effectiveDate} required />
          <TextField label="Expiry date" type="date" value={form.expiryDate} onChange={update('expiryDate')} error={errors.expiryDate} />
        </div>
        <TextField label="Replacement guarantee (days)" type="number" min="0" max="365" value={form.replacementGuaranteeDays} onChange={update('replacementGuaranteeDays')} error={errors.replacementGuaranteeDays} hint="How long a joined candidate is guaranteed; used when a replacement is requested." required />
        <TextAreaField label="Notes" value={form.notes} onChange={update('notes')} error={errors.notes} maxLength={500} />
      </form>
    </Modal>
  )
}
