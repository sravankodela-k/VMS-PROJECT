import { useState } from 'react'
import CapabilityPicker from '../../components/allocation/CapabilityPicker'
import Alert from '../../components/common/Alert'
import EmptyState from '../../components/common/EmptyState'
import Modal from '../../components/common/Modal'
import PageHeader from '../../components/common/PageHeader'
import Spinner from '../../components/common/Spinner'
import { CheckboxField, SelectField, TextField } from '../../components/forms/FormField'
import DataTable from '../../components/tables/DataTable'
import { VendorTierBadge } from '../../components/vendor/VendorBadges'
import { useLoader } from '../../hooks/useLoader'
import { useToast } from '../../hooks/useToast'
import { allocationService } from '../../services/allocationService'
import { masterDataService } from '../../services/masterDataService'
import { REALLOCATION_POLICIES, inRange } from '../../utils/allocationUtils'
import { VENDOR_TIERS } from '../../utils/vendorConstants'
import '../../styles/allocation.css'

const NUMBER_FIELDS = [
    ['skillWeight', 'Skills weight', 0, 100],
    ['locationWeight', 'Location weight', 0, 100],
    ['tierWeight', 'Tier weight', 0, 100],
    ['performanceWeight', 'Performance weight', 0, 100],
    ['minMatchScore', 'Minimum match score', 0, 100],
    ['minPerformanceScore', 'Minimum performance score', 0, 100],
    ['defaultResponseHours', 'Default response window (hours)', 1, 720],
    ['defaultSlaHours', 'Default SLA (hours to first submission)', 1, 2160],
    ['defaultSubmissionCap', 'Default submission cap per vendor', 1, 1000],
    ['maxVendorsPerRequirement', 'Most vendors per requirement', 1, 20],
    ['maxAutoReallocations', 'Most automatic reassignments', 0, 10],
]

export default function AllocationRulesPage() {
    const [tab, setTab] = useState('rules')
    return (
        <>
            <PageHeader title="Allocation rules" subtitle="How vendors are matched to requirements, and what each vendor is set up to serve." />
            <section className="card">
                <div className="tabs" role="tablist">
                    {[['rules', 'Matching rules'], ['vendors', 'Vendor skills and locations']].map(([key, label]) => (
                        <button key={key} type="button" role="tab" aria-selected={tab === key} className={`tab ${tab === key ? 'active' : ''}`} onClick={() => setTab(key)}>
                            {label}
                        </button>
                    ))}
                </div>
                {tab === 'rules' ? <RulesTab /> : <VendorsTab />}
            </section>
        </>
    )
}

function RulesTab() {
    const { data: rule, loading, error, reload } = useLoader(() => allocationService.rules.get(), [])
    if (loading && !rule) return <Spinner />
    if (error) return <Alert>{error}</Alert>
    return <RulesForm rule={rule} onSaved={reload} />
}

function RulesForm({ rule, onSaved }) {
    const toast = useToast()
    const [form, setForm] = useState(() => ({
        ...Object.fromEntries(NUMBER_FIELDS.map(([key]) => [key, String(rule[key])])),
        ruleName: rule.ruleName,
        minTier: rule.minTier || '',
        requireSkillOverlap: rule.requireSkillOverlap,
        reallocationPolicy: rule.reallocationPolicy,
    }))
    const [errors, setErrors] = useState({})
    const [serverError, setServerError] = useState('')
    const [busy, setBusy] = useState(false)
    const set = (key) => (e) => setForm((f) => ({ ...f, [key]: e.target.type === 'checkbox' ? e.target.checked : e.target.value }))

    const weights = ['skillWeight', 'locationWeight', 'tierWeight', 'performanceWeight'].map((k) => Number(form[k]) || 0)
    const weightSum = weights.reduce((a, b) => a + b, 0)
    const share = (value) => (weightSum > 0 ? `${Math.round((100 * (Number(value) || 0)) / weightSum)}% of the score` : '')

    const submit = async (event) => {
        event.preventDefault()
        const next = {}
        if (!form.ruleName.trim()) next.ruleName = 'Enter a name for the rule set'
        NUMBER_FIELDS.forEach(([key, label, min, max]) => {
            if (!inRange(Number(form[key]), min, max) || form[key] === '') next[key] = `Enter a whole number from ${min} to ${max}`
        })
        if (!next.skillWeight && !next.locationWeight && !next.tierWeight && !next.performanceWeight && weightSum <= 0) {
            next.skillWeight = 'At least one weight must be above zero'
        }
        setErrors(next)
        setServerError('')
        if (Object.keys(next).length) return
        setBusy(true)
        try {
            await allocationService.rules.update({
                ...Object.fromEntries(NUMBER_FIELDS.map(([key]) => [key, Number(form[key])])),
                ruleName: form.ruleName.trim(),
                minTier: form.minTier || null,
                requireSkillOverlap: form.requireSkillOverlap,
                reallocationPolicy: form.reallocationPolicy,
            })
            toast.success('Allocation rules saved')
            onSaved()
        } catch (e) {
            setServerError(e.message)
            setErrors(e.errors || {})
        } finally {
            setBusy(false)
        }
    }

    const num = (key) => {
        const [, label, min, max] = NUMBER_FIELDS.find(([k]) => k === key)
        const isWeight = key.endsWith('Weight')
        return (
            <TextField key={key} label={label} type="number" min={min} max={max} value={form[key]} onChange={set(key)} error={errors[key]} hint={isWeight ? share(form[key]) : undefined} required />
        )
    }

    return (
        <form onSubmit={submit} noValidate>
            <Alert>{serverError}</Alert>
            <TextField label="Rule set name" value={form.ruleName} maxLength={100} onChange={set('ruleName')} error={errors.ruleName} required />

            <h2>Scoring weights</h2>
            <p className="muted">A vendor&rsquo;s match score blends four scores from 0 to 100. Weights are relative, so they do not need to add up to 100.</p>
            <div className="form-grid">{['skillWeight', 'locationWeight', 'tierWeight', 'performanceWeight'].map(num)}</div>

            <h2>Who is suggested</h2>
            <div className="form-grid">
                {num('minMatchScore')}
                {num('minPerformanceScore')}
                <SelectField label="Minimum vendor tier" value={form.minTier} onChange={set('minTier')} error={errors.minTier}>
                    <option value="">Any tier</option>
                    {Object.entries(VENDOR_TIERS).map(([value, [label]]) => (
                        <option key={value} value={value}>{label}</option>
                    ))}
                </SelectField>
            </div>
            <CheckboxField label="Suggest only vendors with at least one matching skill" checked={form.requireSkillOverlap} onChange={set('requireSkillOverlap')} />

            <h2>Allocation defaults</h2>
            <div className="form-grid">
                {num('defaultResponseHours')}
                {num('defaultSlaHours')}
                {num('defaultSubmissionCap')}
                {num('maxVendorsPerRequirement')}
            </div>

            <h2>When a vendor declines or does not answer</h2>
            <div className="form-grid">
                <SelectField label="Reallocation policy" value={form.reallocationPolicy} onChange={set('reallocationPolicy')} error={errors.reallocationPolicy}>
                    {Object.entries(REALLOCATION_POLICIES).map(([value, label]) => (
                        <option key={value} value={value}>{label}</option>
                    ))}
                </SelectField>
                {num('maxAutoReallocations')}
            </div>
            <div className="row-actions" style={{ marginTop: 16 }}>
                <button type="submit" className="btn btn-primary" disabled={busy}>{busy ? 'Saving…' : 'Save rules'}</button>
            </div>
        </form>
    )
}

function VendorsTab() {
    const toast = useToast()
    const { data: vendors, loading, error, reload } = useLoader(() => allocationService.rules.vendors(), [])
    const { data: master } = useLoader(() => masterDataService.grouped().catch(() => ({})), [])
    const [editing, setEditing] = useState(null)
    const [filter, setFilter] = useState('')
    const labels = (category) => (master?.[category] || []).map((item) => item.label)

    const rows = (vendors || []).filter((v) => !filter.trim() || v.agencyName.toLowerCase().includes(filter.trim().toLowerCase()))
    const chips = (items) =>
        items.length === 0 ? <span className="muted">None configured</span> : (
            <div className="chips">
                {items.map((item) => <span key={item} className="chip">{item}</span>)}
            </div>
        )

    const columns = [
        { key: 'agencyName', header: 'Vendor', render: (v) => <><strong>{v.agencyName}</strong><span className="alloc-sub">{[v.city, v.state].filter(Boolean).join(', ')}</span></> },
        { key: 'tier', header: 'Tier', render: (v) => <VendorTierBadge tier={v.tier} /> },
        { key: 'skills', header: 'Skills', render: (v) => chips(v.skills) },
        { key: 'locations', header: 'Locations', render: (v) => chips(v.locations) },
        { key: 'edit', header: '', render: (v) => <button type="button" className="btn btn-ghost btn-sm" onClick={() => setEditing(v)} aria-label={`Edit ${v.agencyName}`}>Edit</button> },
    ]

    return (
        <div>
            <p className="muted">Vendors are matched to a requirement&rsquo;s skills and location using what is set up here. Only approved vendors are listed.</p>
            <Alert>{error}</Alert>
            <div className="toolbar">
                <input type="search" placeholder="Search vendors…" value={filter} onChange={(e) => setFilter(e.target.value)} aria-label="Search vendors" />
            </div>
            {!loading && (vendors || []).length === 0 ? (
                <EmptyState title="No approved vendors yet" message="Vendors appear here once they are approved." />
            ) : (
                <DataTable columns={columns} rows={rows} rowKey="vendorId" loading={loading} emptyTitle="No vendors match your search" />
            )}
            {editing && (
                <CapabilityDialog
                    vendor={editing}
                    skillOptions={labels('SKILL')}
                    locationOptions={labels('LOCATION')}
                    onSubmit={async (payload) => {
                        await allocationService.rules.saveCapabilities(editing.vendorId, payload)
                        toast.success(`${editing.agencyName} updated`)
                        setEditing(null)
                        reload()
                    }}
                    onClose={() => setEditing(null)}
                />
            )}
        </div>
    )
}

function CapabilityDialog({ vendor, skillOptions, locationOptions, onSubmit, onClose }) {
    const [skills, setSkills] = useState(vendor.skills)
    const [locations, setLocations] = useState(vendor.locations)
    const [busy, setBusy] = useState(false)
    const [error, setError] = useState('')
    const save = async (event) => {
        event.preventDefault()
        setBusy(true)
        setError('')
        try {
            await onSubmit({ skills, locations })
        } catch (e) {
            setError(e.message)
            setBusy(false)
        }
    }
    return (
        <Modal
            title={`Skills and locations: ${vendor.agencyName}`}
            wide
            onClose={busy ? () => {} : onClose}
            footer={
                <>
                    <button type="button" className="btn btn-ghost" onClick={onClose} disabled={busy}>Cancel</button>
                    <button type="submit" form="capability-form" className="btn btn-primary" disabled={busy}>{busy ? 'Saving…' : 'Save'}</button>
                </>
            }
        >
            <form id="capability-form" onSubmit={save} noValidate>
                <Alert>{error}</Alert>
                <CapabilityPicker label="Skills" values={skills} onChange={setSkills} options={skillOptions} placeholder="Add a skill, e.g. Java" />
                <CapabilityPicker label="Locations served" values={locations} onChange={setLocations} options={locationOptions} placeholder="Add a city, or Remote" />
            </form>
        </Modal>
    )
}
