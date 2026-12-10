import { useState } from 'react'
import Alert from '../common/Alert'
import { TextAreaField, TextField } from '../forms/FormField'
import { useToast } from '../../hooks/useToast'
import { GST_RE, PAN_RE, POSTAL_RE, REGISTRATION_RE, WEBSITE_RE } from '../../utils/validators'

const FIELDS = ['companyName', 'registrationNumber', 'panNumber', 'gstNumber', 'industry', 'website', 'description',
  'addressLine1', 'addressLine2', 'city', 'state', 'postalCode', 'country']

function toForm(client) {
  return Object.fromEntries(FIELDS.map((f) => [f, client[f] || '']))
}

/** Company details and KYC identifiers. lockKyc = company name and tax identifiers cannot be changed (approved client). */
export default function ClientProfilePanel({ client, scope, canEdit, lockKyc, onSaved }) {
  const toast = useToast()
  const [form, setForm] = useState(() => toForm(client))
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
    if (!form.companyName.trim()) next.companyName = 'Company name is required'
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
    setErrors(next)
    if (Object.keys(next).length) return

    setBusy(true)
    setServerError('')
    try {
      const saved = await scope.update(Object.fromEntries(FIELDS.map((f) => [f, form[f].trim()])))
      toast.success('Company profile saved')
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
      {lockKyc && canEdit && <Alert type="info">Company name and tax identifiers are locked after approval. Contact the VMS team to change them.</Alert>}
      <h3>Company</h3>
      <div className="form-grid">
        <TextField label="Company name" value={form.companyName} onChange={update('companyName')} error={errors.companyName} disabled={readOnly || lockKyc} required />
        <TextField label="Industry" value={form.industry} onChange={update('industry')} error={errors.industry} disabled={readOnly} />
        <TextField label="Website" placeholder="https://" value={form.website} onChange={update('website')} error={errors.website} disabled={readOnly} />
      </div>
      <TextAreaField label="About the company" value={form.description} onChange={update('description')} error={errors.description} maxLength={1000} disabled={readOnly} />

      <h3>Registration and tax identifiers</h3>
      <div className="form-grid">
        <TextField label="PAN" value={form.panNumber} onChange={update('panNumber', true)} error={errors.panNumber} maxLength={10} disabled={readOnly || lockKyc} />
        <TextField label="GSTIN" value={form.gstNumber} onChange={update('gstNumber', true)} error={errors.gstNumber} maxLength={15} disabled={readOnly || lockKyc} />
        <TextField label="Company registration no. (CIN / LLPIN)" value={form.registrationNumber} onChange={update('registrationNumber', true)} error={errors.registrationNumber} maxLength={30} disabled={readOnly || lockKyc} />
      </div>

      <h3>Registered address</h3>
      <div className="form-grid">
        <TextField label="Address line 1" value={form.addressLine1} onChange={update('addressLine1')} error={errors.addressLine1} disabled={readOnly} required />
        <TextField label="Address line 2" value={form.addressLine2} onChange={update('addressLine2')} error={errors.addressLine2} disabled={readOnly} />
        <TextField label="City" value={form.city} onChange={update('city')} error={errors.city} disabled={readOnly} required />
        <TextField label="State" value={form.state} onChange={update('state')} error={errors.state} disabled={readOnly} />
        <TextField label="Postal code" value={form.postalCode} onChange={update('postalCode')} error={errors.postalCode} disabled={readOnly} />
        <TextField label="Country" value={form.country} onChange={update('country')} error={errors.country} disabled={readOnly} required />
      </div>
      {canEdit && <button className="btn btn-primary" disabled={busy}>{busy ? 'Saving…' : 'Save company profile'}</button>}
    </form>
  )
}
