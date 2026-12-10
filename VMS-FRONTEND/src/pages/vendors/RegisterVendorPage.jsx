import { useEffect, useMemo, useState } from 'react'
import { Link } from 'react-router-dom'
import Alert from '../../components/common/Alert'
import { CheckboxField, PasswordField, SelectField, TextAreaField, TextField } from '../../components/forms/FormField'
import PasswordStrength from '../../components/forms/PasswordStrength'
import AuthLayout from '../../layouts/AuthLayout'
import { vendorService } from '../../services/vendorService'
import { formatBytes } from '../../utils/format'
import { ACCOUNT_RE, BANK_ACCOUNT_TYPES, IFSC_RE, VENDOR_DOCUMENT_TYPES } from '../../utils/vendorConstants'
import { EMAIL_RE, GST_RE, PAN_RE, PASSWORD_MESSAGE, PASSWORD_RE, PHONE_RE, POSTAL_RE, REGISTRATION_RE, WEBSITE_RE } from '../../utils/validators'

const DEFAULT_CONFIG = {
  requiredDocuments: ['AGREEMENT'],
  conditionalDocuments: { panNumber: 'PAN_CARD', gstNumber: 'GST_CERTIFICATE', bank: 'BANK_PROOF' },
  maxFileSizeMb: 5,
  allowedExtensions: ['pdf', 'jpg', 'jpeg', 'png'],
}
const OPTIONAL_DOCUMENTS = ['INCORPORATION_CERTIFICATE', 'OTHER']

const emptyAgency = { agencyName: '', registrationNumber: '', panNumber: '', gstNumber: '', website: '', description: '', addressLine1: '', addressLine2: '', city: '', state: '', postalCode: '', country: 'India', contactName: '', contactEmail: '', contactPhone: '' }
const emptyAdmin = { fullName: '', email: '', phone: '', password: '', confirm: '' }
const emptyBank = { accountHolderName: '', bankName: '', branchName: '', accountNumber: '', ifscCode: '', accountType: 'CURRENT' }

export default function RegisterVendorPage() {
  const [config, setConfig] = useState(DEFAULT_CONFIG)
  const [configError, setConfigError] = useState('')
  const [agency, setAgency] = useState(emptyAgency)
  const [admin, setAdmin] = useState(emptyAdmin)
  const [sameContact, setSameContact] = useState(true)
  const [withBank, setWithBank] = useState(false)
  const [bank, setBank] = useState(emptyBank)
  const [files, setFiles] = useState({})
  const [errors, setErrors] = useState({})
  const [serverError, setServerError] = useState('')
  const [busy, setBusy] = useState(false)
  const [done, setDone] = useState(null)

  useEffect(() => {
    vendorService.registrationConfig().then(setConfig).catch((e) => setConfigError(`Could not load the latest registration rules (${e.message}). Default rules are shown.`))
  }, [])

  const requiredTypes = useMemo(() => {
    const types = [...config.requiredDocuments]
    const add = (t) => { if (t && !types.includes(t)) types.push(t) }
    if (agency.panNumber.trim()) add(config.conditionalDocuments.panNumber)
    if (agency.gstNumber.trim()) add(config.conditionalDocuments.gstNumber)
    if (withBank) add(config.conditionalDocuments.bank)
    return types
  }, [config, agency.panNumber, agency.gstNumber, withBank])
  const allTypes = [...requiredTypes, ...OPTIONAL_DOCUMENTS.filter((t) => !requiredTypes.includes(t))]

  const setG = (name, upper = false) => (event) => {
    const value = upper ? event.target.value.toUpperCase() : event.target.value
    setAgency((a) => ({ ...a, [name]: value }))
    setErrors((e) => ({ ...e, [`agency.${name}`]: undefined, identifier: undefined }))
  }
  const setA = (name) => (event) => {
    setAdmin((a) => ({ ...a, [name]: event.target.value }))
    setErrors((e) => ({ ...e, [`admin.${name}`]: undefined, confirm: undefined }))
  }
  const setB = (name, upper = false) => (event) => {
    const value = name === 'accountNumber' ? event.target.value.replace(/\D/g, '') : upper ? event.target.value.toUpperCase() : event.target.value
    setBank((b) => ({ ...b, [name]: value }))
    setErrors((e) => ({ ...e, [`bank.${name}`]: undefined }))
  }
  const chooseFile = (type) => (event) => {
    setFiles((f) => ({ ...f, [type]: event.target.files[0] || null }))
    setErrors((e) => ({ ...e, [`file.${type}`]: undefined }))
  }

  const contact = sameContact
    ? { contactName: admin.fullName.trim(), contactEmail: admin.email.trim(), contactPhone: admin.phone.trim() }
    : { contactName: agency.contactName.trim(), contactEmail: agency.contactEmail.trim(), contactPhone: agency.contactPhone.trim() }

  const validate = () => {
    const next = {}
    const need = (cond, key, message) => { if (!cond) next[key] = message }
    need(agency.agencyName.trim(), 'agency.agencyName', 'Agency name is required')
    need(PAN_RE.test(agency.panNumber.trim()), 'agency.panNumber', 'PAN must look like ABCDE1234F')
    need(GST_RE.test(agency.gstNumber.trim()), 'agency.gstNumber', 'GSTIN must be 15 characters, e.g. 29ABCDE1234F1Z5')
    need(REGISTRATION_RE.test(agency.registrationNumber.trim()), 'agency.registrationNumber', 'Use 5-30 letters, digits, "/" or "-"')
    need(agency.panNumber.trim() || agency.gstNumber.trim() || agency.registrationNumber.trim(), 'identifier', 'Provide at least one of PAN, GSTIN or registration number')
    need(WEBSITE_RE.test(agency.website.trim()), 'agency.website', 'Website must start with http:// or https://')
    need(agency.addressLine1.trim(), 'agency.addressLine1', 'Address is required')
    need(agency.city.trim(), 'agency.city', 'City is required')
    need(agency.country.trim(), 'agency.country', 'Country is required')
    need(POSTAL_RE.test(agency.postalCode.trim()), 'agency.postalCode', 'Enter a valid postal code')
    if (!sameContact) {
      need(contact.contactName, 'agency.contactName', 'Contact name is required')
      need(EMAIL_RE.test(contact.contactEmail), 'agency.contactEmail', 'Enter a valid email address')
      need(contact.contactPhone && PHONE_RE.test(contact.contactPhone), 'agency.contactPhone', 'Enter a valid phone number')
    }
    need(admin.fullName.trim(), 'admin.fullName', 'Your full name is required')
    need(EMAIL_RE.test(admin.email.trim()), 'admin.email', 'Enter a valid email address')
    need(admin.phone.trim() && PHONE_RE.test(admin.phone.trim()), 'admin.phone', 'Enter a valid phone number')
    need(PASSWORD_RE.test(admin.password), 'admin.password', PASSWORD_MESSAGE)
    need(admin.confirm === admin.password, 'confirm', 'Passwords do not match')
    if (withBank) {
      need(bank.accountHolderName.trim(), 'bank.accountHolderName', 'Account holder name is required')
      need(bank.bankName.trim(), 'bank.bankName', 'Bank name is required')
      need(bank.accountNumber && ACCOUNT_RE.test(bank.accountNumber), 'bank.accountNumber', 'Account number must be 9-18 digits')
      need(IFSC_RE.test(bank.ifscCode.trim()), 'bank.ifscCode', 'IFSC must look like HDFC0001234')
    }
    const maxBytes = config.maxFileSizeMb * 1024 * 1024
    allTypes.forEach((type) => {
      const file = files[type]
      if (!file) {
        if (requiredTypes.includes(type)) next[`file.${type}`] = `${VENDOR_DOCUMENT_TYPES[type]} is required`
        return
      }
      const ext = file.name.split('.').pop().toLowerCase()
      if (!config.allowedExtensions.includes(ext)) next[`file.${type}`] = 'Only PDF, JPG and PNG files are allowed'
      else if (file.size > maxBytes) next[`file.${type}`] = `The file is larger than ${config.maxFileSizeMb} MB`
    })
    return next
  }

  const submit = async (event) => {
    event.preventDefault()
    const next = validate()
    setErrors(next)
    if (Object.keys(next).length) return

    const trim = (obj) => Object.fromEntries(Object.entries(obj).map(([k, v]) => [k, typeof v === 'string' ? v.trim() : v]))
    const payload = {
      agency: { ...trim(agency), ...contact },
      admin: { fullName: admin.fullName.trim(), email: admin.email.trim(), phone: admin.phone.trim(), password: admin.password },
      bank: withBank ? trim(bank) : undefined,
    }
    const form = new FormData()
    form.append('data', new Blob([JSON.stringify(payload)], { type: 'application/json' }))
    allTypes.forEach((type) => {
      if (files[type]) {
        form.append('files', files[type])
        form.append('documentTypes', type)
      }
    })

    setBusy(true)
    setServerError('')
    try {
      const result = await vendorService.register(form)
      setDone(result.data)
    } catch (e) {
      setServerError(e.message)
      setErrors(e.errors || {})
    } finally {
      setBusy(false)
    }
  }

  if (done) {
    return (
      <AuthLayout title="Registration received" wide>
        <Alert type="success">
          Thank you. <strong>{done.agencyName}</strong> is now <strong>pending verification</strong>. Our team will review your details and
          documents, assign an empanelment tier on approval, and notify you by email.
        </Alert>
        <p className="muted">You can already sign in to follow the status, add documents or update your details.</p>
        <Link className="btn btn-primary" to="/login">Go to sign in</Link>
      </AuthLayout>
    )
  }

  const err = (key) => errors[key]
  return (
    <AuthLayout title="Register your staffing agency" subtitle="Tell us about your agency and upload the verification documents. The VMS team reviews every registration." wide footer={<>Already registered? <Link to="/login">Sign in</Link></>}>
      <form onSubmit={submit} noValidate>
        <Alert type="warning">{configError}</Alert>
        <Alert>{serverError}</Alert>

        <h3>1. Agency details</h3>
        <div className="form-grid">
          <TextField label="Agency name" value={agency.agencyName} onChange={setG('agencyName')} error={err('agency.agencyName')} required />
          <TextField label="Website" placeholder="https://" value={agency.website} onChange={setG('website')} error={err('agency.website')} />
        </div>
        <TextAreaField label="About the agency" value={agency.description} onChange={setG('description')} maxLength={1000} />

        <h3>2. Registration and tax identifiers</h3>
        <p className="muted">Provide at least one. A supporting document is required for each identifier you enter.</p>
        {err('identifier') && <Alert>{err('identifier')}</Alert>}
        <div className="form-grid">
          <TextField label="PAN" value={agency.panNumber} onChange={setG('panNumber', true)} error={err('agency.panNumber')} maxLength={10} />
          <TextField label="GSTIN" value={agency.gstNumber} onChange={setG('gstNumber', true)} error={err('agency.gstNumber')} maxLength={15} />
          <TextField label="Registration no. (CIN / LLPIN)" value={agency.registrationNumber} onChange={setG('registrationNumber', true)} error={err('agency.registrationNumber')} maxLength={30} />
        </div>

        <h3>3. Address</h3>
        <div className="form-grid">
          <TextField label="Address line 1" value={agency.addressLine1} onChange={setG('addressLine1')} error={err('agency.addressLine1')} required />
          <TextField label="Address line 2" value={agency.addressLine2} onChange={setG('addressLine2')} />
          <TextField label="City" value={agency.city} onChange={setG('city')} error={err('agency.city')} required />
          <TextField label="State" value={agency.state} onChange={setG('state')} />
          <TextField label="Postal code" value={agency.postalCode} onChange={setG('postalCode')} error={err('agency.postalCode')} />
          <TextField label="Country" value={agency.country} onChange={setG('country')} error={err('agency.country')} required />
        </div>

        <h3>4. Your account</h3>
        <p className="muted">You become the agency administrator and can add recruiters later.</p>
        <div className="form-grid">
          <TextField label="Your full name" value={admin.fullName} onChange={setA('fullName')} error={err('admin.fullName')} required />
          <TextField label="Work email" type="email" autoComplete="username" value={admin.email} onChange={setA('email')} error={err('admin.email')} required />
          <TextField label="Phone" value={admin.phone} onChange={setA('phone')} error={err('admin.phone')} required />
          <PasswordField label="Password" autoComplete="new-password" value={admin.password} onChange={setA('password')} error={err('admin.password')} required />
          <PasswordField label="Confirm password" autoComplete="new-password" value={admin.confirm} onChange={setA('confirm')} error={err('confirm')} required />
        </div>
        <PasswordStrength password={admin.password} />
        <CheckboxField label="Use my account details as the agency contact" checked={sameContact} onChange={(e) => setSameContact(e.target.checked)} />
        {!sameContact && (
          <div className="form-grid">
            <TextField label="Contact name" value={agency.contactName} onChange={setG('contactName')} error={err('agency.contactName')} required />
            <TextField label="Contact email" type="email" value={agency.contactEmail} onChange={setG('contactEmail')} error={err('agency.contactEmail')} required />
            <TextField label="Contact phone" value={agency.contactPhone} onChange={setG('contactPhone')} error={err('agency.contactPhone')} required />
          </div>
        )}

        <h3>5. Bank details (optional now)</h3>
        <CheckboxField label="Add bank details now" checked={withBank} onChange={(e) => setWithBank(e.target.checked)} hint="You can also add them later from your agency page. A bank proof document is then required." />
        {withBank && (
          <div className="form-grid">
            <TextField label="Account holder name" value={bank.accountHolderName} onChange={setB('accountHolderName')} error={err('bank.accountHolderName')} required />
            <TextField label="Bank name" value={bank.bankName} onChange={setB('bankName')} error={err('bank.bankName')} required />
            <TextField label="Branch" value={bank.branchName} onChange={setB('branchName')} />
            <TextField label="Account number" inputMode="numeric" autoComplete="off" value={bank.accountNumber} onChange={setB('accountNumber')} error={err('bank.accountNumber')} maxLength={18} required />
            <TextField label="IFSC code" value={bank.ifscCode} onChange={setB('ifscCode', true)} error={err('bank.ifscCode')} maxLength={11} required />
            <SelectField label="Account type" value={bank.accountType} onChange={setB('accountType')}>
              {Object.entries(BANK_ACCOUNT_TYPES).map(([value, label]) => <option key={value} value={value}>{label}</option>)}
            </SelectField>
          </div>
        )}

        <h3>6. Verification documents</h3>
        <p className="muted">PDF, JPG or PNG, up to {config.maxFileSizeMb} MB each.</p>
        {allTypes.map((type) => {
          const required = requiredTypes.includes(type)
          return (
            <div key={type} className={`field ${err(`file.${type}`) ? 'field-error' : ''}`}>
              <label htmlFor={`vfile-${type}`}>{VENDOR_DOCUMENT_TYPES[type] || type}{required ? <span className="req"> *</span> : <span className="muted"> (optional)</span>}</label>
              <input id={`vfile-${type}`} type="file" accept=".pdf,.jpg,.jpeg,.png" onChange={chooseFile(type)} />
              {files[type] && !err(`file.${type}`) && <small className="muted">{files[type].name} · {formatBytes(files[type].size)}</small>}
              {err(`file.${type}`) && <small className="error-text" role="alert">{err(`file.${type}`)}</small>}
            </div>
          )
        })}

        <button className="btn btn-primary btn-block" disabled={busy}>{busy ? 'Submitting…' : 'Submit registration'}</button>
      </form>
    </AuthLayout>
  )
}
