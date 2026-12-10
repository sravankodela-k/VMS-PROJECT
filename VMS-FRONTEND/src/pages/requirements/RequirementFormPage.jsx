import { useEffect, useMemo, useState } from 'react'
import { Link, useNavigate, useParams } from 'react-router-dom'
import Alert from '../../components/common/Alert'
import PageHeader from '../../components/common/PageHeader'
import Spinner from '../../components/common/Spinner'
import { SelectField, TextAreaField, TextField } from '../../components/forms/FormField'
import { useAuth } from '../../hooks/useAuth'
import { useToast } from '../../hooks/useToast'
import { approvalLevelService } from '../../services/approvalLevelService'
import { clientService } from '../../services/clientService'
import { masterDataService } from '../../services/masterDataService'
import { requirementService } from '../../services/requirementService'
import { APPROVER_TYPES, CURRENCIES, EMPLOYMENT_TYPES, PROFICIENCY_LEVELS, REQUIREMENT_PRIORITIES, WORK_MODES } from '../../utils/constants'

const EMPTY_FORM = {
    clientId: '',
    title: '',
    department: '',
    jobDescription: '',
    responsibilities: '',
    educationRequirement: '',
    certifications: '',
    minExperienceYears: '0',
    maxExperienceYears: '5',
    location: '',
    workMode: 'HYBRID',
    employmentType: 'FULL_TIME',
    minCtc: '',
    maxCtc: '',
    currency: 'INR',
    openings: '1',
    noticePeriodDays: '30',
    priority: 'MEDIUM',
    targetDate: '',
}

export default function RequirementFormPage() {
    const { id } = useParams()
    const isEdit = Boolean(id)
    const navigate = useNavigate()
    const toast = useToast()
    const { user } = useAuth()

    const [form, setForm] = useState(EMPTY_FORM)
    const [skills, setSkills] = useState([{ skillName: '', skillType: 'MANDATORY', minYears: '', proficiencyLevel: '' }])
    const [master, setMaster] = useState({})
    const [clients, setClients] = useState([])
    const [workflow, setWorkflow] = useState([])
    const [loading, setLoading] = useState(true)
    const [saving, setSaving] = useState(false)
    const [error, setError] = useState('')
    const [fieldErrors, setFieldErrors] = useState({})

    useEffect(() => {
        let alive = true
        async function load() {
            setLoading(true)
            try {
                const jobs = { master: masterDataService.grouped().catch(() => ({})) }
                if (!user.clientId) {
                    jobs.clients = clientService.search({ status: 'APPROVED', page: 0, size: 100 }).catch(() => ({ content: [] }))
                }
                if (isEdit) {
                    jobs.req = requirementService.get(id)
                }
                const entries = await Promise.all(Object.entries(jobs).map(async ([k, p]) => [k, await p]))
                if (!alive) return
                const res = Object.fromEntries(entries)
                setMaster(res.master || {})
                if (res.clients?.content) setClients(res.clients.content)
                if (res.req) {
                    const r = res.req
                    setForm({
                        clientId: String(r.clientId || ''),
                        title: r.title || '',
                        department: r.department || '',
                        jobDescription: r.jobDescription || '',
                        responsibilities: r.responsibilities || '',
                        educationRequirement: r.educationRequirement || '',
                        certifications: r.certifications || '',
                        minExperienceYears: String(r.minExperienceYears ?? '0'),
                        maxExperienceYears: String(r.maxExperienceYears ?? '0'),
                        location: r.location || '',
                        workMode: r.workMode || 'HYBRID',
                        employmentType: r.employmentType || 'FULL_TIME',
                        minCtc: String(r.minCtc ?? ''),
                        maxCtc: String(r.maxCtc ?? ''),
                        currency: r.currency || 'INR',
                        openings: String(r.openings ?? '1'),
                        noticePeriodDays: String(r.noticePeriodDays ?? '30'),
                        priority: r.priority || 'MEDIUM',
                        targetDate: r.targetDate || '',
                    })
                    setSkills(
                        r.skills?.length
                            ? r.skills.map((s) => ({
                                skillName: s.skillName,
                                skillType: s.skillType,
                                minYears: s.minYears ?? '',
                                proficiencyLevel: s.proficiencyLevel || '',
                            }))
                            : [{ skillName: '', skillType: 'MANDATORY', minYears: '', proficiencyLevel: '' }],
                    )
                }
            } catch (e) {
                if (alive) setError(e.message)
            } finally {
                if (alive) setLoading(false)
            }
        }
        load()
        return () => {
            alive = false
        }
    }, [id, isEdit, user.clientId])

    useEffect(() => {
        const targetClientId = user.clientId || form.clientId || null
        if (!user.clientId && !targetClientId) {
            setWorkflow([])
            return
        }
        approvalLevelService
            .effective(targetClientId)
            .then(setWorkflow)
            .catch(() => setWorkflow([]))
    }, [user.clientId, form.clientId])

    const skillSuggestions = useMemo(() => (master.SKILL || []).map((m) => m.label), [master])
    const locationSuggestions = useMemo(() => (master.LOCATION || []).map((m) => m.label), [master])
    const educationOptions = useMemo(() => (master.EDUCATION || []).map((m) => m.label), [master])
    const noticeOptions = useMemo(
        () =>
            (master.NOTICE_PERIOD || []).length
                ? master.NOTICE_PERIOD.map((m) => ({ value: m.code, label: m.label }))
                : [
                    { value: '0', label: 'Immediate' },
                    { value: '15', label: '15 Days' },
                    { value: '30', label: '30 Days' },
                    { value: '60', label: '60 Days' },
                    { value: '90', label: '90 Days' },
                ],
        [master],
    )

    const set = (key) => (e) => {
        setForm((f) => ({ ...f, [key]: e.target.value }))
        setFieldErrors((fe) => ({ ...fe, [key]: '' }))
    }

    const updateSkill = (idx, key, value) => {
        setSkills((list) => list.map((item, i) => (i === idx ? { ...item, [key]: value } : item)))
        setFieldErrors((fe) => ({ ...fe, skills: '' }))
    }

    const addSkill = (skillType = 'MANDATORY') => {
        setSkills((list) => [...list, { skillName: '', skillType, minYears: '', proficiencyLevel: '' }])
    }

    const removeSkill = (idx) => {
        setSkills((list) => (list.length > 1 ? list.filter((_, i) => i !== idx) : list))
    }

    const validate = () => {
        const errs = {}
        if (!user.clientId && !form.clientId) errs.clientId = 'Select an approved client'
        if (!form.title.trim()) errs.title = 'Title is required'
        if (!form.jobDescription.trim()) errs.jobDescription = 'Job description is required'
        if (!form.location.trim()) errs.location = 'Location is required'

        const openings = Number(form.openings)
        if (!form.openings || Number.isNaN(openings) || openings <= 0) errs.openings = 'Openings must be greater than zero'

        const minExp = Number(form.minExperienceYears)
        const maxExp = Number(form.maxExperienceYears)
        if (form.minExperienceYears === '' || Number.isNaN(minExp) || minExp < 0) errs.minExperienceYears = 'Enter valid minimum experience'
        if (form.maxExperienceYears === '' || Number.isNaN(maxExp) || maxExp < 0) errs.maxExperienceYears = 'Enter valid maximum experience'
        if (!errs.minExperienceYears && !errs.maxExperienceYears && minExp > maxExp) {
            errs.minExperienceYears = 'Minimum experience must not be greater than maximum experience'
        }

        const minCtc = Number(form.minCtc)
        const maxCtc = Number(form.maxCtc)
        if (form.minCtc === '' || Number.isNaN(minCtc) || minCtc < 0) errs.minCtc = 'Enter valid minimum budget'
        if (form.maxCtc === '' || Number.isNaN(maxCtc) || maxCtc < 0) errs.maxCtc = 'Enter valid maximum budget'
        if (!errs.minCtc && !errs.maxCtc && minCtc > maxCtc) {
            errs.minCtc = 'Minimum budget must not be greater than maximum budget'
        }

        const cleanedSkills = skills.filter((s) => s.skillName.trim())
        const hasMandatory = cleanedSkills.some((s) => s.skillType === 'MANDATORY')
        if (cleanedSkills.length === 0 || !hasMandatory) {
            errs.skills = 'At least one mandatory skill must be present'
        }
        return errs
    }

    const handleSave = async (submitForApproval) => {
        setError('')
        const errs = validate()
        setFieldErrors(errs)
        if (Object.keys(errs).length > 0) return

        setSaving(true)
        try {
            const payload = {
                clientId: user.clientId ? null : Number(form.clientId),
                title: form.title.trim(),
                department: form.department.trim() || null,
                jobDescription: form.jobDescription.trim(),
                responsibilities: form.responsibilities.trim() || null,
                educationRequirement: form.educationRequirement.trim() || null,
                certifications: form.certifications.trim() || null,
                minExperienceYears: Number(form.minExperienceYears),
                maxExperienceYears: Number(form.maxExperienceYears),
                location: form.location.trim(),
                workMode: form.workMode,
                employmentType: form.employmentType,
                minCtc: Number(form.minCtc),
                maxCtc: Number(form.maxCtc),
                currency: form.currency,
                openings: Number(form.openings),
                noticePeriodDays: Number(form.noticePeriodDays),
                priority: form.priority,
                targetDate: form.targetDate || null,
                skills: skills
                    .filter((s) => s.skillName.trim())
                    .map((s) => ({
                        skillName: s.skillName.trim(),
                        skillType: s.skillType,
                        minYears: s.minYears === '' ? null : Number(s.minYears),
                        proficiencyLevel: s.proficiencyLevel || null,
                    })),
                submit: submitForApproval,
            }
            const saved = isEdit ? await requirementService.update(id, payload) : await requirementService.create(payload)
            toast.success(submitForApproval ? 'Requirement submitted for approval' : 'Requirement saved as draft')
            navigate(`/requirements/${saved.id}`, { replace: true })
        } catch (e) {
            if (e.errors && Object.keys(e.errors).length > 0) setFieldErrors(e.errors)
            setError(e.message)
        } finally {
            setSaving(false)
        }
    }

    if (loading) return <Spinner />

    return (
        <>
            <PageHeader
                title={isEdit ? 'Edit requirement' : 'New hiring requirement'}
                subtitle="Specify role details, mandatory/optional skills, experience, location and CTC budget."
                actions={
                    <Link className="btn btn-ghost" to={isEdit ? `/requirements/${id}` : '/requirements'}>
                        Cancel
                    </Link>
                }
            />

            <Alert>{error}</Alert>

            <form
                className="card"
                onSubmit={(e) => {
                    e.preventDefault()
                    handleSave(false)
                }}
                noValidate
            >
                <h3>Basic details</h3>
                <div className="form-grid">
                    {!user.clientId && (
                        <SelectField label="Client company" required value={form.clientId} onChange={set('clientId')} error={fieldErrors.clientId}>
                            <option value="">Select approved client…</option>
                            {clients.map((c) => (
                                <option key={c.id} value={c.id}>
                                    {c.companyName}
                                </option>
                            ))}
                        </SelectField>
                    )}
                    <TextField label="Requirement title" required value={form.title} onChange={set('title')} error={fieldErrors.title} placeholder="e.g. Java Developer" />
                    <TextField label="Department / team" value={form.department} onChange={set('department')} placeholder="e.g. Platform Engineering" />
                    <SelectField label="Priority" value={form.priority} onChange={set('priority')}>
                        {Object.entries(REQUIREMENT_PRIORITIES).map(([v, [lbl]]) => (
                            <option key={v} value={v}>
                                {lbl}
                            </option>
                        ))}
                    </SelectField>
                    <TextField label="Target onboarding date" type="date" value={form.targetDate} onChange={set('targetDate')} />
                </div>

                <h3>Job description & education</h3>
                <TextAreaField
                    label="Job description"
                    required
                    rows={4}
                    value={form.jobDescription}
                    onChange={set('jobDescription')}
                    error={fieldErrors.jobDescription}
                    placeholder="Describe role summary, core stack and day-to-day expectations…"
                />
                <TextAreaField
                    label="Key responsibilities"
                    rows={3}
                    value={form.responsibilities}
                    onChange={set('responsibilities')}
                    placeholder="Optional bullet points of responsibilities…"
                />
                <div className="form-grid">
                    <div className="field">
                        <label htmlFor="req-education">Education requirement</label>
                        <input
                            id="req-education"
                            list="education-options"
                            value={form.educationRequirement}
                            onChange={set('educationRequirement')}
                            placeholder="e.g. B.Tech / B.E."
                        />
                        <datalist id="education-options">
                            {educationOptions.map((opt) => (
                                <option key={opt} value={opt} />
                            ))}
                        </datalist>
                    </div>
                    <TextField label="Preferred certifications" value={form.certifications} onChange={set('certifications')} placeholder="e.g. AWS Certified Developer" />
                </div>

                <h3>Skills (mandatory & optional)</h3>
                {fieldErrors.skills && (
                    <p className="error-text" role="alert">
                        {fieldErrors.skills}
                    </p>
                )}
                <datalist id="skill-options">
                    {skillSuggestions.map((s) => (
                        <option key={s} value={s} />
                    ))}
                </datalist>
                {skills.map((skill, idx) => (
                    <div key={idx} className="form-grid" style={{ alignItems: 'end', marginBottom: 8 }}>
                        <div className="field">
                            <label htmlFor={`skill-name-${idx}`}>
                                Skill {idx + 1} {idx === 0 && <span className="req">*</span>}
                            </label>
                            <input
                                id={`skill-name-${idx}`}
                                list="skill-options"
                                value={skill.skillName}
                                onChange={(e) => updateSkill(idx, 'skillName', e.target.value)}
                                placeholder="e.g. Java, Spring Boot"
                            />
                        </div>
                        <div className="field">
                            <label htmlFor={`skill-type-${idx}`}>Requirement type</label>
                            <select id={`skill-type-${idx}`} value={skill.skillType} onChange={(e) => updateSkill(idx, 'skillType', e.target.value)}>
                                <option value="MANDATORY">Mandatory</option>
                                <option value="OPTIONAL">Optional</option>
                            </select>
                        </div>
                        <div className="field">
                            <label htmlFor={`skill-years-${idx}`}>Min years</label>
                            <input
                                id={`skill-years-${idx}`}
                                type="number"
                                step="0.5"
                                min="0"
                                value={skill.minYears}
                                onChange={(e) => updateSkill(idx, 'minYears', e.target.value)}
                                placeholder="Optional"
                            />
                        </div>
                        <div className="field">
                            <label htmlFor={`skill-prof-${idx}`}>Proficiency</label>
                            <select id={`skill-prof-${idx}`} value={skill.proficiencyLevel} onChange={(e) => updateSkill(idx, 'proficiencyLevel', e.target.value)}>
                                <option value="">Any level</option>
                                {Object.entries(PROFICIENCY_LEVELS).map(([v, lbl]) => (
                                    <option key={v} value={v}>
                                        {lbl}
                                    </option>
                                ))}
                            </select>
                        </div>
                        <div className="field">
                            <button type="button" className="btn btn-ghost btn-sm text-danger" disabled={skills.length <= 1} onClick={() => removeSkill(idx)}>
                                Remove
                            </button>
                        </div>
                    </div>
                ))}
                <div className="row-actions" style={{ marginBottom: 16 }}>
                    <button type="button" className="btn btn-ghost btn-sm" onClick={() => addSkill('MANDATORY')}>
                        + Add mandatory skill
                    </button>
                    <button type="button" className="btn btn-ghost btn-sm" onClick={() => addSkill('OPTIONAL')}>
                        + Add optional skill
                    </button>
                </div>

                <h3>Experience, location, work mode & budget</h3>
                <div className="form-grid">
                    <TextField
                        label="Minimum experience (years)"
                        type="number"
                        step="0.5"
                        min="0"
                        required
                        value={form.minExperienceYears}
                        onChange={set('minExperienceYears')}
                        error={fieldErrors.minExperienceYears}
                    />
                    <TextField
                        label="Maximum experience (years)"
                        type="number"
                        step="0.5"
                        min="0"
                        required
                        value={form.maxExperienceYears}
                        onChange={set('maxExperienceYears')}
                        error={fieldErrors.maxExperienceYears}
                    />
                    <div className={`field ${fieldErrors.location ? 'field-error' : ''}`}>
                        <label htmlFor="req-location">
                            Location <span className="req">*</span>
                        </label>
                        <input id="req-location" list="location-options" value={form.location} onChange={set('location')} placeholder="e.g. Bengaluru" />
                        <datalist id="location-options">
                            {locationSuggestions.map((loc) => (
                                <option key={loc} value={loc} />
                            ))}
                        </datalist>
                        {fieldErrors.location && (
                            <small className="error-text" role="alert">
                                {fieldErrors.location}
                            </small>
                        )}
                    </div>
                    <SelectField label="Work mode" required value={form.workMode} onChange={set('workMode')} error={fieldErrors.workMode}>
                        {Object.entries(WORK_MODES).map(([v, lbl]) => (
                            <option key={v} value={v}>
                                {lbl}
                            </option>
                        ))}
                    </SelectField>
                    <SelectField label="Employment type" required value={form.employmentType} onChange={set('employmentType')} error={fieldErrors.employmentType}>
                        {Object.entries(EMPLOYMENT_TYPES).map(([v, lbl]) => (
                            <option key={v} value={v}>
                                {lbl}
                            </option>
                        ))}
                    </SelectField>
                    <SelectField label="Currency" value={form.currency} onChange={set('currency')}>
                        {CURRENCIES.map((c) => (
                            <option key={c} value={c}>
                                {c}
                            </option>
                        ))}
                    </SelectField>
                    <TextField label="Minimum CTC budget" type="number" min="0" required value={form.minCtc} onChange={set('minCtc')} error={fieldErrors.minCtc} />
                    <TextField label="Maximum CTC budget" type="number" min="0" required value={form.maxCtc} onChange={set('maxCtc')} error={fieldErrors.maxCtc} />
                    <TextField label="Openings" type="number" min="1" required value={form.openings} onChange={set('openings')} error={fieldErrors.openings} />
                    <SelectField label="Max notice period" required value={form.noticePeriodDays} onChange={set('noticePeriodDays')}>
                        {noticeOptions.map((o) => (
                            <option key={o.value} value={o.value}>
                                {o.label}
                            </option>
                        ))}
                    </SelectField>
                </div>

                {workflow.length > 0 && (
                    <Alert type="info">
                        <strong>Approval sequence ({workflow.length}-level):</strong>{' '}
                        {workflow.map((w) => `L${w.levelOrder}: ${w.levelName} (${APPROVER_TYPES[w.approverType] || w.approverType})`).join(' → ')}
                    </Alert>
                )}

                <div className="row-actions" style={{ marginTop: 18 }}>
                    <button type="submit" className="btn btn-ghost" disabled={saving}>
                        {saving ? 'Saving…' : 'Save as draft'}
                    </button>
                    <button type="button" className="btn btn-primary" disabled={saving} onClick={() => handleSave(true)}>
                        {saving ? 'Submitting…' : 'Submit for approval'}
                    </button>
                </div>
            </form>
        </>
    )
}