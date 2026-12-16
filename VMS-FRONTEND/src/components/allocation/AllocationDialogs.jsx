import { useState } from 'react'
import Alert from '../common/Alert'
import Modal from '../common/Modal'
import Spinner from '../common/Spinner'
import { SelectField, TextAreaField, TextField } from '../forms/FormField'
import { useLoader } from '../../hooks/useLoader'
import { allocationService } from '../../services/allocationService'
import { dateInputValue, formatDate, inRange, toIntOrNull } from '../../utils/allocationUtils'

const LIVE = ['PENDING', 'ACCEPTED']

function useSubmit(onSubmit) {
    const [busy, setBusy] = useState(false)
    const [serverError, setServerError] = useState('')
    const [serverFieldErrors, setServerFieldErrors] = useState({})
    const run = async (payload) => {
        setBusy(true)
        setServerError('')
        setServerFieldErrors({})
        try {
            await onSubmit(payload)
        } catch (e) {
            setServerError(e.message)
            setServerFieldErrors(e.errors || {})
            setBusy(false)
        }
    }
    return { busy, serverError, serverFieldErrors, run }
}

/** Change the deadline, cap or SLA of a live allocation, or give the vendor more time to respond. */
export function TermsDialog({ allocation, onSubmit, onClose }) {
    const [deadline, setDeadline] = useState(allocation.submissionDeadline)
    const [cap, setCap] = useState(String(allocation.submissionCap))
    const [sla, setSla] = useState(String(allocation.slaHours))
    const [extend, setExtend] = useState('')
    const [reason, setReason] = useState('')
    const [errors, setErrors] = useState({})
    const { busy, serverError, serverFieldErrors, run } = useSubmit(onSubmit)
    const pending = allocation.status === 'PENDING'

    const submit = (event) => {
        event.preventDefault()
        const next = {}
        const capValue = toIntOrNull(cap)
        const slaValue = toIntOrNull(sla)
        const extendValue = toIntOrNull(extend)
        if (!deadline) next.deadline = 'Choose a submission deadline'
        else if (deadline < dateInputValue(0)) next.deadline = 'The deadline cannot be in the past'
        if (!inRange(capValue, 1, 1000)) next.cap = 'Enter a whole number from 1 to 1000'
        else if (capValue < allocation.submissionsCount) next.cap = `${allocation.submissionsCount} candidates are already submitted`
        if (slaValue !== null && !inRange(slaValue, 1, 2160)) next.sla = 'Enter a whole number from 1 to 2160'
        if (extendValue !== null && !inRange(extendValue, 1, 720)) next.extend = 'Enter a whole number from 1 to 720'
        if (reason.trim().length < 3) next.reason = 'Enter at least 3 characters'
        setErrors(next)
        if (Object.keys(next).length) return
        run({
            submissionDeadline: deadline,
            submissionCap: capValue,
            slaHours: slaValue,
            extendResponseHours: pending ? extendValue : null,
            reason: reason.trim(),
        })
    }

    const err = (field, key) => errors[key] || serverFieldErrors[field]
    return (
        <Modal
            title="Change allocation terms"
            onClose={busy ? () => {} : onClose}
            footer={
                <>
                    <button type="button" className="btn btn-ghost" onClick={onClose} disabled={busy}>Cancel</button>
                    <button type="submit" form="terms-form" className="btn btn-primary" disabled={busy}>{busy ? 'Please wait…' : 'Save changes'}</button>
                </>
            }
        >
            <form id="terms-form" onSubmit={submit} noValidate>
                <Alert>{serverError}</Alert>
                <p className="muted">The vendor is notified of the new terms.</p>
                <div className="form-grid">
                    <TextField label="Submission deadline" type="date" min={dateInputValue(0)} value={deadline} onChange={(e) => setDeadline(e.target.value)} error={err('submissionDeadline', 'deadline')} required />
                    <TextField label="Submission cap" type="number" min="1" max="1000" value={cap} onChange={(e) => setCap(e.target.value)} error={err('submissionCap', 'cap')} hint={`${allocation.submissionsCount} submitted so far`} required />
                    <TextField label="SLA (hours to first submission)" type="number" min="1" max="2160" value={sla} onChange={(e) => setSla(e.target.value)} error={err('slaHours', 'sla')} />
                    {pending && (
                        <TextField label="Extend response window by (hours)" type="number" min="1" max="720" value={extend} onChange={(e) => setExtend(e.target.value)} error={err('extendResponseHours', 'extend')} hint="Counted from now. Leave blank to keep the current window." />
                    )}
                </div>
                <TextAreaField label="Reason for the change" value={reason} maxLength={500} onChange={(e) => setReason(e.target.value)} error={err('reason', 'reason')} required />
            </form>
        </Modal>
    )
}

/** Reassign a declined, expired or revoked allocation to another approved vendor. */
export function ReallocateDialog({ allocation, onSubmit, onClose }) {
    const { data: suggestions, loading, error } = useLoader(() => allocationService.suggestions(allocation.requirementId, true), [allocation.requirementId])
    const stillValid = allocation.submissionDeadline >= dateInputValue(0)
    const [vendorId, setVendorId] = useState('')
    const [deadline, setDeadline] = useState(stillValid ? allocation.submissionDeadline : '')
    const [cap, setCap] = useState(String(allocation.submissionCap))
    const [sla, setSla] = useState(String(allocation.slaHours))
    const [reason, setReason] = useState('')
    const [errors, setErrors] = useState({})
    const { busy, serverError, serverFieldErrors, run } = useSubmit(onSubmit)

    const options = (suggestions || []).filter((s) => !LIVE.includes(s.existingAllocationStatus)
        && !(allocation.status === 'DECLINED' && s.vendorId === allocation.vendorId))

    const submit = (event) => {
        event.preventDefault()
        const next = {}
        const capValue = toIntOrNull(cap)
        const slaValue = toIntOrNull(sla)
        if (!vendorId) next.vendorId = 'Choose the vendor to reassign to'
        if (!deadline) next.deadline = 'Choose a submission deadline'
        else if (deadline < dateInputValue(0)) next.deadline = 'The deadline cannot be in the past'
        if (!inRange(capValue, 1, 1000)) next.cap = 'Enter a whole number from 1 to 1000'
        if (!inRange(slaValue, 1, 2160)) next.sla = 'Enter a whole number from 1 to 2160'
        if (reason.trim().length < 3) next.reason = 'Enter at least 3 characters'
        setErrors(next)
        if (Object.keys(next).length) return
        run({ vendorId: Number(vendorId), reason: reason.trim(), submissionDeadline: deadline, submissionCap: capValue, slaHours: slaValue })
    }

    const err = (field, key) => errors[key] || serverFieldErrors[field]
    return (
        <Modal
            title="Reassign to another vendor"
            wide
            onClose={busy ? () => {} : onClose}
            footer={
                <>
                    <button type="button" className="btn btn-ghost" onClick={onClose} disabled={busy}>Cancel</button>
                    <button type="submit" form="reallocate-form" className="btn btn-primary" disabled={busy || loading}>{busy ? 'Please wait…' : 'Reassign'}</button>
                </>
            }
        >
            <form id="reallocate-form" onSubmit={submit} noValidate>
                <Alert>{serverError || error}</Alert>
                <p className="muted">
                    {allocation.vendorName}&rsquo;s allocation is {allocation.status.toLowerCase()}. The new vendor gets a fresh response window and the history keeps both records.
                </p>
                {loading ? (
                    <Spinner />
                ) : (
                    <SelectField label="Vendor" value={vendorId} onChange={(e) => setVendorId(e.target.value)} error={err('vendorId', 'vendorId')} required>
                        <option value="">Choose a vendor…</option>
                        {options.map((s) => (
                            <option key={s.vendorId} value={s.vendorId}>
                                {s.agencyName} · match {s.matchScore}{s.eligible ? '' : ' (below matching rules)'}
                            </option>
                        ))}
                    </SelectField>
                )}
                <div className="form-grid">
                    <TextField label="Submission deadline" type="date" min={dateInputValue(0)} value={deadline} onChange={(e) => setDeadline(e.target.value)} error={err('submissionDeadline', 'deadline')} hint={stillValid ? undefined : `The previous deadline (${formatDate(allocation.submissionDeadline)}) has passed`} required />
                    <TextField label="Submission cap" type="number" min="1" max="1000" value={cap} onChange={(e) => setCap(e.target.value)} error={err('submissionCap', 'cap')} required />
                    <TextField label="SLA (hours to first submission)" type="number" min="1" max="2160" value={sla} onChange={(e) => setSla(e.target.value)} error={err('slaHours', 'sla')} required />
                </div>
                <TextAreaField label="Reason for reassigning" value={reason} maxLength={500} onChange={(e) => setReason(e.target.value)} error={err('reason', 'reason')} required />
            </form>
        </Modal>
    )
}
