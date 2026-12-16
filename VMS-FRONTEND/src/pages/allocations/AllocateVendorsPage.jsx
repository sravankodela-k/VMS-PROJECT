import { useMemo, useState } from 'react'
import { Link, useNavigate, useParams } from 'react-router-dom'
import { AllocationStatusBadge, ScoreMeter } from '../../components/allocation/AllocationBadges'
import Alert from '../../components/common/Alert'
import PageHeader from '../../components/common/PageHeader'
import Spinner from '../../components/common/Spinner'
import { TextAreaField, TextField } from '../../components/forms/FormField'
import RequirementStatusBadge from '../../components/requirement/RequirementStatusBadge'
import DataTable from '../../components/tables/DataTable'
import { VendorTierBadge } from '../../components/vendor/VendorBadges'
import { useLoader } from '../../hooks/useLoader'
import { useToast } from '../../hooks/useToast'
import { allocationService } from '../../services/allocationService'
import { requirementService } from '../../services/requirementService'
import { LOCATION_MATCH_LABELS, dateInputValue, inRange, toIntOrNull } from '../../utils/allocationUtils'
import '../../styles/allocation.css'

const LIVE = ['PENDING', 'ACCEPTED']
const NOT_APPROVED = ['DRAFT', 'PENDING_APPROVAL', 'REJECTED']

/** Workflow 9.4: pick an approved, open requirement's vendors, then set the deadline, SLA and submission cap. */
export default function AllocateVendorsPage() {
    const { id } = useParams()
    const navigate = useNavigate()
    const toast = useToast()
    const { data: req, loading: reqLoading, error: reqError } = useLoader(() => requirementService.get(id), [id])
    const { data: suggestions, loading: sugLoading, error: sugError } = useLoader(() => allocationService.suggestions(id, true), [id])
    const { data: rules } = useLoader(() => allocationService.rules.get().catch(() => null), [])

    const [selected, setSelected] = useState([])
    const [showAll, setShowAll] = useState(false)
    const [filter, setFilter] = useState('')
    const [deadline, setDeadline] = useState('')
    const [responseHours, setResponseHours] = useState('')
    const [slaHours, setSlaHours] = useState('')
    const [cap, setCap] = useState('')
    const [notes, setNotes] = useState('')
    const [errors, setErrors] = useState({})
    const [serverError, setServerError] = useState('')
    const [busy, setBusy] = useState(false)

    const rows = useMemo(() => {
        const text = filter.trim().toLowerCase()
        return (suggestions || [])
            .filter((s) => showAll || s.eligible)
            .filter((s) => !text || s.agencyName.toLowerCase().includes(text))
    }, [suggestions, showAll, filter])
    const hiddenCount = (suggestions || []).filter((s) => !s.eligible).length

    const open = req && req.eligibleForAllocation
    const toggle = (vendorId) =>
        setSelected((current) => (current.includes(vendorId) ? current.filter((v) => v !== vendorId) : [...current, vendorId]))

    const submit = async (event) => {
        event.preventDefault()
        const next = {}
        const responseValue = toIntOrNull(responseHours)
        const slaValue = toIntOrNull(slaHours)
        const capValue = toIntOrNull(cap)
        if (selected.length === 0) next.vendors = 'Select at least one vendor'
        if (!deadline) next.deadline = 'Choose the last day vendors can submit candidates'
        else if (deadline < dateInputValue(0)) next.deadline = 'The deadline cannot be in the past'
        if (responseValue !== null && !inRange(responseValue, 1, 720)) next.responseHours = 'Enter a whole number from 1 to 720'
        if (slaValue !== null && !inRange(slaValue, 1, 2160)) next.slaHours = 'Enter a whole number from 1 to 2160'
        if (capValue !== null && !inRange(capValue, 1, 1000)) next.cap = 'Enter a whole number from 1 to 1000'
        setErrors(next)
        setServerError('')
        if (Object.keys(next).length) return

        setBusy(true)
        try {
            const created = await allocationService.allocate(id, {
                vendorIds: selected,
                submissionDeadline: deadline,
                responseHours: responseValue,
                slaHours: slaValue,
                submissionCap: capValue,
                notes: notes.trim() || null,
            })
            toast.success(created.length === 1 ? 'Requirement allocated to 1 vendor' : `Requirement allocated to ${created.length} vendors`)
            navigate(`/requirements/${id}?tab=allocations`, { replace: true })
        } catch (e) {
            setServerError(e.message)
            setErrors((current) => ({ ...current, ...(e.errors || {}) }))
            setBusy(false)
        }
    }

    const columns = [
        {
            key: 'pick',
            header: 'Select',
            render: (s) => {
                const taken = LIVE.includes(s.existingAllocationStatus)
                return (
                    <input
                        type="checkbox"
                        aria-label={`Select ${s.agencyName}`}
                        checked={selected.includes(s.vendorId)}
                        disabled={taken || !open}
                        onChange={() => toggle(s.vendorId)}
                    />
                )
            },
        },
        {
            key: 'vendor',
            header: 'Vendor',
            render: (s) => (
                <>
                    <strong>{s.agencyName}</strong>
                    <span className="alloc-sub">
                        <VendorTierBadge tier={s.tier} /> {[s.city, s.state].filter(Boolean).join(', ')}
                    </span>
                </>
            ),
        },
        {
            key: 'match',
            header: 'Match',
            render: (s) => (
                <>
                    <ScoreMeter value={s.matchScore} />
                    <span className="alloc-sub">
                        Skills {s.skillScore} · Location {s.locationScore} · Tier {s.tierScore} · Performance {s.performanceScore}
                    </span>
                </>
            ),
        },
        {
            key: 'skills',
            header: 'Skills',
            render: (s) => (
                <>
                    {s.matchedSkills.length > 0 ? (
                        <div className="chips">
                            {s.matchedSkills.map((skill) => (
                                <span key={skill} className="chip">{skill}</span>
                            ))}
                        </div>
                    ) : (
                        <span className="muted">No matching skills configured</span>
                    )}
                    {s.missingMandatorySkills.length > 0 && (
                        <span className="alloc-sub text-danger">Missing: {s.missingMandatorySkills.join(', ')}</span>
                    )}
                </>
            ),
        },
        { key: 'location', header: 'Location', render: (s) => LOCATION_MATCH_LABELS[s.locationMatch] || s.locationMatch },
        {
            key: 'status',
            header: 'Availability',
            render: (s) => (
                <>
                    {s.existingAllocationStatus ? (
                        <>
                            <AllocationStatusBadge status={s.existingAllocationStatus} />
                            {LIVE.includes(s.existingAllocationStatus) && <span className="alloc-sub">Already allocated</span>}
                        </>
                    ) : (
                        <span className="muted">{s.activeAllocations} live allocation{s.activeAllocations === 1 ? '' : 's'}</span>
                    )}
                    {!s.eligible && (
                        <ul className="alloc-reasons">
                            {s.ineligibleReasons.map((reason) => (
                                <li key={reason}>{reason}</li>
                            ))}
                        </ul>
                    )}
                </>
            ),
        },
    ]

    if (reqLoading) return <Spinner />
    if (reqError) return <Alert>{reqError}</Alert>

    const blocker = !req
        ? ''
        : NOT_APPROVED.includes(req.status)
          ? 'This requirement has not completed approval yet. Only approved, open requirements can be allocated.'
          : !req.eligibleForAllocation
            ? `This requirement is ${req.status.toLowerCase().replace('_', ' ')}. Only open requirements can be allocated.`
            : ''

    return (
        <form onSubmit={submit} noValidate>
            <PageHeader
                title="Allocate vendors"
                subtitle={`${req.requirementCode} · ${req.title} · ${req.clientName}`}
                actions={
                    <Link className="btn btn-ghost" to={`/requirements/${req.id}`}>
                        Back to requirement
                    </Link>
                }
            />
            {blocker && <Alert type="warning">{blocker}</Alert>}
            <Alert>{serverError}</Alert>

            <section className="card">
                <div className="card-head">
                    <h2>Vendors</h2>
                    <div className="row-actions" style={{ alignItems: 'center' }}>
                        <RequirementStatusBadge status={req.status} />
                        <span className="muted">
                            {req.openings} opening{req.openings === 1 ? '' : 's'}, {req.filledOpenings} filled
                        </span>
                    </div>
                </div>
                <p className="muted">
                    Vendors are ranked by skills, location, tier and performance using the matching rules.
                    {rules ? ` Up to ${rules.maxVendorsPerRequirement} vendors can hold this requirement at a time.` : ''}
                </p>
                <div className="toolbar">
                    <input type="search" placeholder="Search vendors…" value={filter} onChange={(e) => setFilter(e.target.value)} aria-label="Search vendors" />
                    <label className="inline-label">
                        <input type="checkbox" checked={showAll} onChange={(e) => setShowAll(e.target.checked)} />
                        Also show vendors that miss the matching rules{hiddenCount > 0 ? ` (${hiddenCount})` : ''}
                    </label>
                </div>
                <Alert>{sugError}</Alert>
                {errors.vendors && <p className="error-text" role="alert">{errors.vendors}</p>}
                <DataTable
                    columns={columns}
                    rows={rows}
                    rowKey="vendorId"
                    loading={sugLoading}
                    emptyTitle={showAll ? 'No approved vendors available' : 'No vendor meets the matching rules'}
                    emptyMessage={showAll ? undefined : 'Show vendors that miss the matching rules to allocate one manually.'}
                />
            </section>

            <section className="card">
                <h2>Terms</h2>
                <div className="form-grid">
                    <TextField label="Submission deadline" type="date" min={dateInputValue(0)} value={deadline} onChange={(e) => setDeadline(e.target.value)} error={errors.deadline || errors.submissionDeadline} hint="Last day vendors can submit candidates" required disabled={!open} />
                    <TextField label="Response window (hours)" type="number" min="1" max="720" value={responseHours} onChange={(e) => setResponseHours(e.target.value)} error={errors.responseHours} placeholder={rules ? String(rules.defaultResponseHours) : ''} hint="Time vendors have to accept or decline" disabled={!open} />
                    <TextField label="SLA (hours to first submission)" type="number" min="1" max="2160" value={slaHours} onChange={(e) => setSlaHours(e.target.value)} error={errors.slaHours} placeholder={rules ? String(rules.defaultSlaHours) : ''} hint="Counted from acceptance" disabled={!open} />
                    <TextField label="Submission cap (per vendor)" type="number" min="1" max="1000" value={cap} onChange={(e) => setCap(e.target.value)} error={errors.cap || errors.submissionCap} placeholder={rules ? String(rules.defaultSubmissionCap) : ''} hint="Maximum candidates each vendor can submit" disabled={!open} />
                </div>
                <TextAreaField label="Notes for vendors" value={notes} maxLength={1000} onChange={(e) => setNotes(e.target.value)} disabled={!open} />
            </section>

            <div className="alloc-selected-bar">
                <span>
                    <strong>{selected.length}</strong> vendor{selected.length === 1 ? '' : 's'} selected
                </span>
                <button type="submit" className="btn btn-primary" disabled={!open || busy}>
                    {busy ? 'Allocating…' : selected.length > 1 ? `Allocate to ${selected.length} vendors` : 'Allocate'}
                </button>
            </div>
        </form>
    )
}
