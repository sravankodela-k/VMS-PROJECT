import { useState } from 'react'
import Alert from '../common/Alert'
import Modal from '../common/Modal'
import Spinner from '../common/Spinner'
import { SelectField, TextField } from '../forms/FormField'
import { useLoader } from '../../hooks/useLoader'
import { useToast } from '../../hooks/useToast'
import { ACCOUNT_RE, BANK_ACCOUNT_TYPES, IFSC_RE } from '../../utils/vendorConstants'

/** Bank-detail management. The account number is masked everywhere; staff with the permission can reveal it (audited). */
export default function VendorBankPanel({ scope, canEdit, canReveal }) {
  const { data, loading, error, reload } = useLoader(() => scope.bank.get(), [scope])
  if (loading) return <Spinner />
  if (error) return <Alert>{error}</Alert>
  return <BankForm key={data.configured ? `saved-${data.updatedAt}` : 'new'} bank={data} scope={scope} canEdit={canEdit} canReveal={canReveal} onSaved={reload} />
}

function BankForm({ bank, scope, canEdit, canReveal, onSaved }) {
  const toast = useToast()
  const [form, setForm] = useState({
    accountHolderName: bank.accountHolderName || '',
    bankName: bank.bankName || '',
    branchName: bank.branchName || '',
    accountNumber: '',
    ifscCode: bank.ifscCode || '',
    accountType: bank.accountType || 'CURRENT',
  })
  const [errors, setErrors] = useState({})
  const [serverError, setServerError] = useState('')
  const [busy, setBusy] = useState(false)
  const [revealed, setRevealed] = useState(null)
  const readOnly = !canEdit

  const update = (name, upper = false) => (event) => {
    setForm((f) => ({ ...f, [name]: upper ? event.target.value.toUpperCase() : event.target.value }))
    setErrors((e) => ({ ...e, [name]: undefined }))
  }

  const submit = async (event) => {
    event.preventDefault()
    const next = {}
    if (!form.accountHolderName.trim()) next.accountHolderName = 'Account holder name is required'
    if (!form.bankName.trim()) next.bankName = 'Bank name is required'
    if (!IFSC_RE.test(form.ifscCode.trim())) next.ifscCode = 'IFSC must look like HDFC0001234'
    if (!ACCOUNT_RE.test(form.accountNumber.trim())) next.accountNumber = 'Account number must be 9-18 digits'
    if (!bank.configured && !form.accountNumber.trim()) next.accountNumber = 'Enter the bank account number'
    setErrors(next)
    if (Object.keys(next).length) return

    setBusy(true)
    setServerError('')
    try {
      await scope.bank.save({
        accountHolderName: form.accountHolderName.trim(),
        bankName: form.bankName.trim(),
        branchName: form.branchName.trim(),
        accountNumber: form.accountNumber.trim(),
        ifscCode: form.ifscCode.trim(),
        accountType: form.accountType,
      })
      toast.success('Bank details saved')
      onSaved()
    } catch (e) {
      setServerError(e.message)
      setErrors(e.errors || {})
    } finally {
      setBusy(false)
    }
  }

  const reveal = async () => {
    try {
      setRevealed(await scope.bank.reveal())
    } catch (e) {
      toast.error(e.message)
    }
  }

  return (
    <>
      <form onSubmit={submit} noValidate>
        <Alert>{serverError}</Alert>
        {!bank.configured && <Alert type="info">No bank details yet. They are needed to pay commissions to this vendor.</Alert>}
        {bank.configured && (
          <p>
            Account number on file: <strong>{bank.accountNumberMasked}</strong>
            {canReveal && <> · <button type="button" className="link-btn" onClick={reveal}>Reveal full number</button></>}
          </p>
        )}
        <div className="form-grid">
          <TextField label="Account holder name" value={form.accountHolderName} onChange={update('accountHolderName')} error={errors.accountHolderName} disabled={readOnly} required />
          <TextField label="Bank name" value={form.bankName} onChange={update('bankName')} error={errors.bankName} disabled={readOnly} required />
          <TextField label="Branch" value={form.branchName} onChange={update('branchName')} disabled={readOnly} />
          <TextField label="IFSC code" value={form.ifscCode} onChange={update('ifscCode', true)} error={errors.ifscCode} maxLength={11} disabled={readOnly} required />
          <SelectField label="Account type" value={form.accountType} onChange={update('accountType')} disabled={readOnly}>
            {Object.entries(BANK_ACCOUNT_TYPES).map(([value, label]) => <option key={value} value={value}>{label}</option>)}
          </SelectField>
          {canEdit && (
            <TextField
              label={bank.configured ? 'New account number' : 'Account number'}
              inputMode="numeric"
              autoComplete="off"
              value={form.accountNumber}
              onChange={(e) => update('accountNumber')({ target: { value: e.target.value.replace(/\D/g, '') } })}
              error={errors.accountNumber}
              maxLength={18}
              hint={bank.configured ? 'Leave blank to keep the current number.' : undefined}
              required={!bank.configured}
            />
          )}
        </div>
        {canEdit && <button className="btn btn-primary" disabled={busy}>{busy ? 'Saving…' : 'Save bank details'}</button>}
      </form>
      {revealed && (
        <Modal title="Bank account (confidential)" onClose={() => setRevealed(null)} footer={<button type="button" className="btn btn-primary" onClick={() => setRevealed(null)}>Close</button>}>
          <Alert type="warning">This view was recorded in the audit trail. Do not share or store this number elsewhere.</Alert>
          <dl className="details">
            <dt>Account holder</dt><dd>{revealed.accountHolderName}</dd>
            <dt>Bank</dt><dd>{revealed.bankName}{revealed.branchName ? `, ${revealed.branchName}` : ''}</dd>
            <dt>Account number</dt><dd><strong>{revealed.accountNumber}</strong></dd>
            <dt>IFSC</dt><dd>{revealed.ifscCode}</dd>
            <dt>Type</dt><dd>{BANK_ACCOUNT_TYPES[revealed.accountType] || revealed.accountType}</dd>
          </dl>
        </Modal>
      )}
    </>
  )
}
