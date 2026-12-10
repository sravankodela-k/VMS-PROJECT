import { useState } from 'react'
import Alert from '../common/Alert'
import Modal from '../common/Modal'
import { CheckboxField, SelectField, TextField } from '../forms/FormField'
import { useToast } from '../../hooks/useToast'
import { CONTACT_TYPES } from '../../utils/constants'
import { EMAIL_RE } from '../../utils/validators'

const PHONE = /^\+?[0-9\-\s]{7,20}$/

export default function ContactFormModal({ contact, scope, onClose, onSaved }) {
  const toast = useToast()
  const editing = Boolean(contact)
  const [form, setForm] = useState({
    contactType: contact?.contactType || 'GENERAL',
    name: contact?.name || '',
    designation: contact?.designation || '',
    email: contact?.email || '',
    phone: contact?.phone || '',
    primaryContact: contact?.primaryContact || false,
  })
  const [errors, setErrors] = useState({})
  const [serverError, setServerError] = useState('')
  const [busy, setBusy] = useState(false)

  const update = (name) => (event) => {
    const value = event.target.type === 'checkbox' ? event.target.checked : event.target.value
    setForm((f) => ({ ...f, [name]: value }))
    setErrors((e) => ({ ...e, [name]: undefined }))
  }

  const submit = async (event) => {
    event.preventDefault()
    const next = {}
    if (!form.name.trim()) next.name = 'Name is required'
    if (!EMAIL_RE.test(form.email.trim())) next.email = 'Enter a valid email address'
    if (!PHONE.test(form.phone.trim())) next.phone = 'Enter a valid phone number'
    setErrors(next)
    if (Object.keys(next).length) return

    setBusy(true)
    setServerError('')
    const payload = { ...form, name: form.name.trim(), designation: form.designation.trim(), email: form.email.trim(), phone: form.phone.trim() }
    try {
      if (editing) await scope.contacts.update(contact.id, payload)
      else await scope.contacts.create(payload)
      toast.success(editing ? 'Contact updated' : 'Contact added')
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
      title={editing ? `Edit ${contact.name}` : 'Add contact'}
      onClose={onClose}
      footer={
        <>
          <button type="button" className="btn btn-ghost" onClick={onClose} disabled={busy}>Cancel</button>
          <button type="submit" form="contact-form" className="btn btn-primary" disabled={busy}>{busy ? 'Saving…' : 'Save contact'}</button>
        </>
      }
    >
      <form id="contact-form" onSubmit={submit} noValidate>
        <Alert>{serverError}</Alert>
        <SelectField label="Contact type" value={form.contactType} onChange={update('contactType')}>
          {Object.entries(CONTACT_TYPES).map(([value, label]) => <option key={value} value={value}>{label}</option>)}
        </SelectField>
        <TextField label="Name" value={form.name} onChange={update('name')} error={errors.name} required />
        <TextField label="Designation" value={form.designation} onChange={update('designation')} error={errors.designation} />
        <TextField label="Email" type="email" value={form.email} onChange={update('email')} error={errors.email} required />
        <TextField label="Phone" value={form.phone} onChange={update('phone')} error={errors.phone} required />
        <CheckboxField label="Primary contact" checked={form.primaryContact} onChange={update('primaryContact')} hint="The primary contact receives approval, rejection and invoice emails." />
      </form>
    </Modal>
  )
}
