import { useEffect, useMemo, useState } from 'react'
import { Link } from 'react-router-dom'
import Alert from '../../components/common/Alert'
import { PasswordField, TextAreaField, TextField } from '../../components/forms/FormField'
import PasswordStrength from '../../components/forms/PasswordStrength'
import AuthLayout from '../../layouts/AuthLayout'
import { clientService } from '../../services/clientService'
import { DOCUMENT_TYPES } from '../../utils/constants'
import { formatBytes } from '../../utils/format'
import { EMAIL_RE, GST_RE, PAN_RE, PASSWORD_MESSAGE, PASSWORD_RE, PHONE_RE, POSTAL_RE, REGISTRATION_RE, WEBSITE_RE } from '../../utils/validators'

const DEFAULT_CONFIG = {
  requiredDocuments: ['INCORPORATION_CERTIFICATE'],
  conditionalDocuments: { panNumber: 'PAN_CARD', gstNumber: 'GST_CERTIFICATE' },
  maxFileSizeMb: 5,
  allowedExtensions: ['pdf', 'jpg', 'jpeg', 'png'],
}
const OPTIONAL_DOCUMENTS = ['ADDRESS_PROOF', 'AUTHORIZATION_LETTER']

const emptyCompany = { companyName: '', registrationNumber: '', panNumber: '', gstNumber: '', industry: '', website: '', description: '', addressLine1: '', addressLine2: '', city: '', state: '', postalCode: '', country: 'India' }
const emptyAdmin = { fullName: '', email: '', phone: '', designation: '', password: '', confirm: '' }

export default function RegisterClientPage() {
  const [config, setConfig] = useState(DEFAULT_CONFIG)
  const [configError, setConfigError] = useState('')
  const [company, setCompany] = useState(emptyCompany)
  const [admin, setAdmin] = useState(emptyAdmin)
  const [files, setFiles] = useState({})
  const [errors, setErrors] = useState({})
  const [serverError, setServerError] = useState('')
  const [busy, setBusy] = useState(false)
  const [done, setDone] = useState(null)

  useEffect(() => {
    clientService.registrationConfig().then(setConfig).catch((e) => setConfigError(`Could not load the latest registration rules (${e.message}). Default rules are shown.`))
  }, [])

  const requiredTypes = useMemo(() => {
    const types = [...config.requiredDocuments]
    if (company.panNumber.trim() && !types.includes(config.conditionalDocuments.panNumber)) types.push(config.conditionalDocuments.panNumber)
    if (company.gstNumber.trim() && !types.includes(config.conditionalDocuments.gstNumber)) types.push(config.conditionalDocuments.gstNumber)
    return types
  }, [config, company.panNumber, company.gstNumber])

  const setC = (name, upper = false) => (event) => {
    const value = upper ? event.target.value.toUpperCase() : event.target.value
    setCompany((c) => ({ ...c, [name]: value }))
    setErrors((e) => ({ ...e, [`company.${name}`]: undefined, identifier: undefined }))
  }
  const setA = (name) => (event) => {
    setAdmin((a) => ({ ...a, [name]: event.target.value }))
    setErrors((e) => ({ ...e, [`admin.${name}`]: undefined, confirm: undefined }))
  }

  const chooseFile = (type) => (event) => {
    const file = event.target.files[0] || null
    setFiles((f) => ({ ...f, [type]: file }))
    setErrors((e) => ({ ...e, [`file.${type}`]: undefined }))
  }

  const validate = () => {
    const next = {}
    const need = (cond, key, message) => { if (!cond) next[key] = message }
    need(company.companyName.trim(), 'company.companyName', 'Company name is required')
    need(PAN_RE.test(company.panNumber.trim()), 'company.panNumber', 'PAN must look like ABCDE1234F')
    need(GST_RE.test(company.gstNumber.trim()), 'company.gstNumber', 'GSTIN must be 15 characters, e.g. 29ABCDE1234F1Z5')
    need(REGISTRATION_RE.test(company.registrationNumber.trim()), 'company.registrationNumber', 'Use 5-30 letters, digits, "/" or "-"')
    need(company.panNumber.trim() || company.gstNumber.trim() || company.registrationNumber.trim(), 'identifier', 'Provide at least one of PAN, GSTIN or company registration number')
    need(WEBSITE_RE.test(company.website.trim()), 'company.website', 'Website must start with http:// or https://')
    need(company.addressLine1.trim(), 'company.addressLine1', 'Address is required')
    need(company.city.trim(), 'company.city', 'City is required')
    need(company.country.trim(), 'company.country', 'Country is required')
    need(POSTAL_RE.test(company.postalCode.trim()), 'company.postalCode', 'Enter a valid postal code')
    need(admin.fullName.trim(), 'admin.fullName', 'Your full name is required')
    need(EMAIL_RE.test(admin.email.trim()), 'admin.email', 'Enter a valid email address')
    need(admin.phone.trim() && PHONE_RE.test(admin.phone.trim()), 'admin.phone', 'Enter a valid phone number')
    need(PASSWORD_RE.test(admin.password), 'admin.password', PASSWORD_MESSAGE)
    need(admin.confirm === admin.password, 'confirm', 'Passwords do not match')

    const maxBytes = config.maxFileSizeMb * 1024 * 1024
    ;[...requiredTypes, ...OPTIONAL_DOCUMENTS].forEach((type) => {
      const file = files[type]
      const isRequired = requiredTypes.includes(type)
      if (!file) {
        if (isRequired) next[`file.${type}`] = `${DOCUMENT_TYPES[type]} is required`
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

    const trimmed = (obj) => Object.fromEntries(Object.entries(obj).map(([k, v]) => [k, typeof v === 'string' ? v.trim() : v]))
    const payload = {
      company: trimmed(company),
      admin: { ...trimmed(admin), confirm: undefined },
    }
    const form = new FormData()
    form.append('data', new Blob([JSON.stringify(payload)], { type: 'application/json' }))
    ;[...requiredTypes, ...OPTIONAL_DOCUMENTS].forEach((type) => {
      if (files[type]) {
        form.append('files', files[type])
        form.append('documentTypes', type)
      }
    })

    setBusy(true)
    setServerError('')
    try {
      const result = await clientService.register(form)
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
          Thank you. <strong>{done.companyName}</strong> is now <strong>pending verification</strong>. Our team will review your details and
          documents, and you will be notified by email once the review is complete.
        </Alert>
        <p className="muted">You can already sign in with the email and password you chose to follow the status, add documents or update your details.</p>
        <Link className="btn btn-primary" to="/login">Go to sign in</Link>
      </AuthLayout>
    )
  }

  const err = (key) => errors[key]
  return (
    <AuthLayout title="Register your company" subtitle="Tell us about your company and upload the verification documents. The VMS team reviews every registration." wide footer={<>Already registered? <Link to="/login">Sign in</Link></>}>
      <form onSubmit={submit} noValidate>
        <Alert type="warning">{configError}</Alert>
        <Alert>{serverError}</Alert>

        <h3>1. Company details</h3>
        <div className="form-grid">
          <TextField label="Company name" value={company.companyName} onChange={setC('companyName')} error={err('company.companyName')} required />
          <TextField label="Industry" value={company.industry} onChange={setC('industry')} error={err('company.industry')} />
          <TextField label="Website" placeholder="https://" value={company.website} onChange={setC('website')} error={err('company.website')} />
        </div>
        <TextAreaField label="About the company" value={company.description} onChange={setC('description')} maxLength={1000} />

        <h3>2. Registration and tax identifiers</h3>
        <p className="muted">Provide at least one. A supporting document is required for each identifier you enter.</p>
        {err('identifier') && <Alert>{err('identifier')}</Alert>}
        <div className="form-grid">
          <TextField label="PAN" value={company.panNumber} onChange={setC('panNumber', true)} error={err('company.panNumber')} maxLength={10} />
          <TextField label="GSTIN" value={company.gstNumber} onChange={setC('gstNumber', true)} error={err('company.gstNumber')} maxLength={15} />
          <TextField label="Company registration no. (CIN / LLPIN)" value={company.registrationNumber} onChange={setC('registrationNumber', true)} error={err('company.registrationNumber')} maxLength={30} />
        </div>

        <h3>3. Registered address</h3>
        <div className="form-grid">
          <TextField label="Address line 1" value={company.addressLine1} onChange={setC('addressLine1')} error={err('company.addressLine1')} required />
          <TextField label="Address line 2" value={company.addressLine2} onChange={setC('addressLine2')} />
          <TextField label="City" value={company.city} onChange={setC('city')} error={err('company.city')} required />
          <TextField label="State" value={company.state} onChange={setC('state')} />
          <TextField label="Postal code" value={company.postalCode} onChange={setC('postalCode')} error={err('company.postalCode')} />
          <TextField label="Country" value={company.country} onChange={setC('country')} error={err('company.country')} required />
        </div>

        <h3>4. Your account</h3>
        <p className="muted">You become the company administrator and primary contact. You can add colleagues later.</p>
        <div className="form-grid">
          <TextField label="Your full name" value={admin.fullName} onChange={setA('fullName')} error={err('admin.fullName')} required />
          <TextField label="Designation" value={admin.designation} onChange={setA('designation')} />
          <TextField label="Work email" type="email" autoComplete="username" value={admin.email} onChange={setA('email')} error={err('admin.email')} required />
          <TextField label="Phone" value={admin.phone} onChange={setA('phone')} error={err('admin.phone')} required />
          <PasswordField label="Password" autoComplete="new-password" value={admin.password} onChange={setA('password')} error={err('admin.password')} required />
          <PasswordField label="Confirm password" autoComplete="new-password" value={admin.confirm} onChange={setA('confirm')} error={err('confirm')} required />
        </div>
        <PasswordStrength password={admin.password} />

        <h3>5. Verification documents</h3>
        <p className="muted">PDF, JPG or PNG, up to {config.maxFileSizeMb} MB each.</p>
        {requiredTypes.map((type) => (
          <div key={type} className={`field ${err(`file.${type}`) ? 'field-error' : ''}`}>
            <label htmlFor={`file-${type}`}>{DOCUMENT_TYPES[type] || type}<span className="req"> *</span></label>
            <input id={`file-${type}`} type="file" accept=".pdf,.jpg,.jpeg,.png" onChange={chooseFile(type)} />
            {files[type] && !err(`file.${type}`) && <small className="muted">{files[type].name} · {formatBytes(files[type].size)}</small>}
            {err(`file.${type}`) && <small className="error-text" role="alert">{err(`file.${type}`)}</small>}
          </div>
        ))}
        <details className="optional-docs">
          <summary>Additional documents (optional)</summary>
          {OPTIONAL_DOCUMENTS.map((type) => (
            <div key={type} className={`field ${err(`file.${type}`) ? 'field-error' : ''}`}>
              <label htmlFor={`file-${type}`}>{DOCUMENT_TYPES[type]}</label>
              <input id={`file-${type}`} type="file" accept=".pdf,.jpg,.jpeg,.png" onChange={chooseFile(type)} />
              {err(`file.${type}`) && <small className="error-text" role="alert">{err(`file.${type}`)}</small>}
            </div>
          ))}
        </details>

        <button className="btn btn-primary btn-block" disabled={busy}>{busy ? 'Submitting…' : 'Submit registration'}</button>
      </form>
    </AuthLayout>
  )
}
