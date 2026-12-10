import { useState } from 'react'
import Alert from '../common/Alert'
import { TextAreaField, TextField } from '../forms/FormField'
import { useToast } from '../../hooks/useToast'
import { EMAIL_RE, GST_RE, PAN_RE, PHONE_RE, POSTAL_RE, REGISTRATION_RE, WEBSITE_RE } from '../../utils/validators'

const FIELDS = ['agencyName', 'registrationNumber', 'panNumber', 'gstNumber', 'website', 'description', 'addressLine1',
  'addressLine2', 'city', 'state', 'postalCode', 'country', 'contactName', 'contactEmail', 'contactPhone']

const toForm = (vendor) => Object.fromEntries(FIELDS.map((f) => [f, vendor[f] || '']))

/** Agency details, KYC identifiers and contact. lockKyc = agency name and tax identifiers are locked (approved vendor). */
export default function VendorProfilePanel({ vendor, scope, canEdit, lockKyc, onSaved }) {
  const toast = useToast()
  const [form, setForm] = useState(() => toForm(vendor))
  const [errors, setErrors] = useState({})
  const [serverError, setServerError] = useState('')
  const [busy, setBusy] = useState(false)
  const readOnly = !canEdit

  const update = (name, upper = false) => (event) => {
    const value = upper ? event.target.value.toUpperCase() : event.target.value
    setForm((f) => ({ ...f, [name]: value }))
    setErrors((e) => ({ ...e, [name]: undefined }))
  }

  const submit = async (event) => {
    event.preventDefault()
    const next = {}
    if (!form.agencyName.trim()) next.agencyName = 'Agency name is required'
    if (!PAN_RE.test(form.panNumber.trim())) next.panNumber = 'PAN must look like ABCDE1234F'
    if (!GST_RE.test(form.gstNumber.trim())) next.gstNumber = 'GSTIN must be 15 characters, e.g. 29ABCDE1234F1Z5'
    if (!REGISTRATION_RE.test(form.registrationNumber.trim())) next.registrationNumber = 'Use 5-30 letters, digits, "/" or "-"'
    if (!form.panNumber.trim() && !form.gstNumber.trim() && !form.registrationNumber.trim()) {
      next.panNumber = 'Provide at least one of PAN, GSTIN or registration number'
    }
    if (!WEBSITE_RE.test(form.website.trim())) next.website = 'Website must start with http:// or https://'
    if (!form.addressLine1.trim()) next.addressLine1 = 'Address is required'
    if (!form.city.trim()) next.city = 'City is required'
    if (!form.country.trim()) next.country = 'Country is required'
    if (!POSTAL_RE.test(form.postalCode.trim())) next.postalCode = 'Enter a valid postal code'
    if (!form.contactName.trim()) next.contactName = 'Contact name is required'
    if (!EMAIL_RE.test(form.contactEmail.trim())) next.contactEmail = 'Enter a valid email address'
    if (!PHONE_RE.test(form.contactPhone.trim())) next.contactPhone = 'Enter a valid phone number'
    setErrors(next)
    if (Object.keys(next).length) return

    setBusy(true)
    setServerError('')
    try {
      const saved = await scope.update(Object.fromEntries(FIELDS.map((f) => [f, form[f].trim()])))
      toast.success('Agency profile saved')
      onSaved(saved)
    } catch (e) {
      setServerError(e.message)
      setErrors(e.errors || {})
    } finally {
      setBusy(false)
    }
  }

  return (
    <form onSubmit={submit} noValidate>
      <Alert>{serverError}</Alert>
      {lockKyc && canEdit && <Alert type="info">Agency name and tax identifiers are locked after approval. Contact the VMS team to change them.</Alert>}
      <h3>Agency</h3>
      <div className="form-grid">
        <TextField label="Agency name" value={form.agencyName} onChange={update('agencyName')} error={errors.agencyName} disabled={readOnly || lockKyc} required />
        <TextField label="Website" placeholder="https://" value={form.website} onChange={update('website')} error={errors.website} disabled={readOnly} />
      </div>
      <TextAreaField label="About the agency" value={form.description} onChange={update('description')} error={errors.description} maxLength={1000} disabled={readOnly} />

      <h3>Registration and tax identifiers</h3>
      <div className="form-grid">
        <TextField label="PAN" value={form.panNumber} onChange={update('panNumber', true)} error={errors.panNumber} maxLength={10} disabled={readOnly || lockKyc} />
        <TextField label="GSTIN" value={form.gstNumber} onChange={update('gstNumber', true)} error={errors.gstNumber} maxLength={15} disabled={readOnly || lockKyc} />
        <TextField label="Registration no. (CIN / LLPIN)" value={form.registrationNumber} onChange={update('registrationNumber', true)} error={errors.registrationNumber} maxLength={30} disabled={readOnly || lockKyc} />
      </div>

      <h3>Address</h3>
      <div className="form-grid">
        <TextField label="Address line 1" value={form.addressLine1} onChange={update('addressLine1')} error={errors.addressLine1} disabled={readOnly} required />
        <TextField label="Address line 2" value={form.addressLine2} onChange={update('addressLine2')} disabled={readOnly} />
        <TextField label="City" value={form.city} onChange={update('city')} error={errors.city} disabled={readOnly} required />
        <TextField label="State" value={form.state} onChange={update('state')} disabled={readOnly} />
        <TextField label="Postal code" value={form.postalCode} onChange={update('postalCode')} error={errors.postalCode} disabled={readOnly} />
        <TextField label="Country" value={form.country} onChange={update('country')} error={errors.country} disabled={readOnly} required />
      </div>

      <h3>Agency contact</h3>
      <div className="form-grid">
        <TextField label="Contact name" value={form.contactName} onChange={update('contactName')} error={errors.contactName} disabled={readOnly} required />
        <TextField label="Contact email" type="email" value={form.contactEmail} onChange={update('contactEmail')} error={errors.contactEmail} disabled={readOnly} required />
        <TextField label="Contact phone" value={form.contactPhone} onChange={update('contactPhone')} error={errors.contactPhone} disabled={readOnly} required />
      </div>
      {canEdit && <button className="btn btn-primary" disabled={busy}>{busy ? 'Saving…' : 'Save agency profile'}</button>}
    </form>
  )
}
