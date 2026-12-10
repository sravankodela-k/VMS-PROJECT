import { useState } from 'react'
import Alert from '../common/Alert'
import Spinner from '../common/Spinner'
import { SelectField, TextAreaField, TextField } from '../forms/FormField'
import { useLoader } from '../../hooks/useLoader'
import { useToast } from '../../hooks/useToast'
import { CURRENCIES } from '../../utils/constants'
import { EMAIL_RE, GST_RE, POSTAL_RE } from '../../utils/validators'

const FIELDS = ['billingName', 'addressLine1', 'addressLine2', 'city', 'state', 'postalCode', 'country', 'billingEmail',
  'billingPhone', 'gstNumber', 'paymentTermsDays', 'currency', 'invoiceInstructions']

export default function ClientBillingPanel({ scope, client, canEdit }) {
  const { data, loading, error, reload } = useLoader(() => scope.billing(), [scope])
  if (loading) return <Spinner />
  if (error) return <Alert>{error}</Alert>
  return <BillingForm key={data.configured ? 'saved' : 'new'} billing={data} scope={scope} client={client} canEdit={canEdit} onSaved={reload} />
}

function BillingForm({ billing, scope, client, canEdit, onSaved }) {
  const toast = useToast()
  const [form, setForm] = useState(() => Object.fromEntries(FIELDS.map((f) => [f, billing[f] ?? (f === 'paymentTermsDays' ? 30 : f === 'currency' ? 'INR' : '')])))
  const [errors, setErrors] = useState({})
  const [serverError, setServerError] = useState('')
  const [busy, setBusy] = useState(false)
  const readOnly = !canEdit

  const update = (name) => (event) => {
    setForm((f) => ({ ...f, [name]: event.target.value }))
    setErrors((e) => ({ ...e, [name]: undefined }))
  }

  const copyCompanyDetails = () => {
    setForm((f) => ({
      ...f,
      billingName: client.companyName,
      addressLine1: client.addressLine1,
      addressLine2: client.addressLine2 || '',
      city: client.city,
      state: client.state || '',
      postalCode: client.postalCode || '',
      country: client.country,
      gstNumber: client.gstNumber || '',
    }))
  }

  const submit = async (event) => {
    event.preventDefault()
    const next = {}
    if (!form.billingName.trim()) next.billingName = 'Billing name is required'
    if (!form.addressLine1.trim()) next.addressLine1 = 'Address is required'
    if (!form.city.trim()) next.city = 'City is required'
    if (!form.country.trim()) next.country = 'Country is required'
    if (!EMAIL_RE.test(form.billingEmail.trim())) next.billingEmail = 'Enter a valid billing email'
    if (!GST_RE.test(form.gstNumber.trim())) next.gstNumber = 'GSTIN must be 15 characters'
    if (!POSTAL_RE.test(form.postalCode.trim())) next.postalCode = 'Enter a valid postal code'
    const days = Number(form.paymentTermsDays)
    if (!Number.isInteger(days) || days < 0 || days > 180) next.paymentTermsDays = 'Enter 0 to 180 days'
    setErrors(next)
    if (Object.keys(next).length) return

    setBusy(true)
    setServerError('')
    try {
      await scope.saveBilling({
        ...Object.fromEntries(FIELDS.map((f) => [f, typeof form[f] === 'string' ? form[f].trim() : form[f]])),
        paymentTermsDays: days,
      })
      toast.success('Billing configuration saved')
      onSaved()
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
      {!billing.configured && <Alert type="info">Billing is not configured yet. Invoices cannot be addressed until it is.</Alert>}
      {canEdit && <button type="button" className="btn btn-ghost btn-sm" onClick={copyCompanyDetails}>Copy company name, address and GSTIN</button>}
      <div className="form-grid">
        <TextField label="Billing name" value={form.billingName} onChange={update('billingName')} error={errors.billingName} disabled={readOnly} required />
        <TextField label="Billing email" type="email" value={form.billingEmail} onChange={update('billingEmail')} error={errors.billingEmail} disabled={readOnly} required />
        <TextField label="Billing phone" value={form.billingPhone} onChange={update('billingPhone')} error={errors.billingPhone} disabled={readOnly} />
        <TextField label="GSTIN" value={form.gstNumber} onChange={(e) => update('gstNumber')({ target: { value: e.target.value.toUpperCase() } })} error={errors.gstNumber} maxLength={15} disabled={readOnly} />
        <TextField label="Address line 1" value={form.addressLine1} onChange={update('addressLine1')} error={errors.addressLine1} disabled={readOnly} required />
        <TextField label="Address line 2" value={form.addressLine2} onChange={update('addressLine2')} error={errors.addressLine2} disabled={readOnly} />
        <TextField label="City" value={form.city} onChange={update('city')} error={errors.city} disabled={readOnly} required />
        <TextField label="State" value={form.state} onChange={update('state')} error={errors.state} disabled={readOnly} />
        <TextField label="Postal code" value={form.postalCode} onChange={update('postalCode')} error={errors.postalCode} disabled={readOnly} />
        <TextField label="Country" value={form.country} onChange={update('country')} error={errors.country} disabled={readOnly} required />
        <TextField label="Payment terms (days)" type="number" min="0" max="180" value={form.paymentTermsDays} onChange={update('paymentTermsDays')} error={errors.paymentTermsDays} disabled={readOnly} required />
        <SelectField label="Currency" value={form.currency} onChange={update('currency')} error={errors.currency} disabled={readOnly}>
          {CURRENCIES.map((c) => <option key={c} value={c}>{c}</option>)}
        </SelectField>
      </div>
      <TextAreaField label="Invoice instructions" value={form.invoiceInstructions} onChange={update('invoiceInstructions')} error={errors.invoiceInstructions} maxLength={500} disabled={readOnly} hint="For example a purchase-order number format or an accounts-payable portal." />
      {canEdit && <button className="btn btn-primary" disabled={busy}>{busy ? 'Saving…' : 'Save billing configuration'}</button>}
    </form>
  )
}
