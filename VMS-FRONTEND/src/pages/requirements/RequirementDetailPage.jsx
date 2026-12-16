
import { useMemo, useState } from 'react'
import { Link, useParams, useSearchParams } from 'react-router-dom'
import { useAuth } from '../../hooks/useAuth'
import AllocationsPanel from '../../components/allocation/AllocationsPanel'
import Alert from '../../components/common/Alert'

import Badge from '../../components/common/Badge'
import ConfirmDialog from '../../components/common/ConfirmDialog'
import EmptyState from '../../components/common/EmptyState'
import Modal from '../../components/common/Modal'
import PageHeader from '../../components/common/PageHeader'
import Spinner from '../../components/common/Spinner'
import { TextAreaField, TextField } from '../../components/forms/FormField'
import RequirementStatusBadge from '../../components/requirement/RequirementStatusBadge'
import ReasonDialog from '../../components/client/ReasonDialog'
import DataTable from '../../components/tables/DataTable'

import { useLoader } from '../../hooks/useLoader'
import { useToast } from '../../hooks/useToast'
import { saveBlob } from '../../services/clientService'
import { requirementService } from '../../services/requirementService'
import {
    APPROVAL_STATUS,
    APPROVER_TYPES,
    EMPLOYMENT_TYPES,
    PROFICIENCY_LEVELS,
    REQUIREMENT_HISTORY_LABELS,
    REQUIREMENT_PRIORITIES,
    WORK_MODES,
} from '../../utils/constants'
import { formatBytes, formatDateTime } from '../../utils/format'

const MAX_MB = 5
const EXTENSIONS = ['pdf', 'jpg', 'jpeg', 'png']

export default function RequirementDetailPage() {
    const { id } = useParams()
    const toast = useToast()
    const { data: req, loading, error, reload } = useLoader(() => requirementService.get(id), [id])

    const { user, hasPermission } = useAuth()
    const [searchParams] = useSearchParams()
    const [tab, setTab] = useState(searchParams.get('tab') === 'allocations' ? 'allocations' : 'overview')
    const showAllocations = user.role !== 'VENDOR' && (Boolean(user.clientId) || hasPermission('ALLOCATION_VIEW'))

    // Vendors only see requirements allocated to them, never who else received them.

    const [historyKey, setHistoryKey] = useState(0)
    const [dialog, setDialog] = useState(null) // submit | approve | reject | hold | reopen | close
    const [decisionComment, setDecisionComment] = useState('')
    const [busy, setBusy] = useState(false)

    // Attachments upload state
    const [file, setFile] = useState(null)
    const [docType, setDocType] = useState('JOB_DESCRIPTION')
    const [docDesc, setDocDesc] = useState('')
    const [fileError, setFileError] = useState('')
    const [uploading, setUploading] = useState(false)
    const [fileKey, setFileKey] = useState(0)
    const [deletingDoc, setDeletingDoc] = useState(null)

    const { data: history, loading: historyLoading } = useLoader(
        () => requirementService.history(id),
        [id, historyKey],
    )

    const refresh = () => {
        reload()
        setHistoryKey((k) => k + 1)
    }

    const approvalCycles = useMemo(() => {
        if (!req?.approvals?.length) return []
        const map = new Map()
        for (const a of req.approvals) {
            if (!map.has(a.approvalCycle)) map.set(a.approvalCycle, [])
            map.get(a.approvalCycle).push(a)
        }
        return Array.from(map.entries())
    }, [req])

    if (loading && !req) return <Spinner />
    if (error) return <Alert>{error}</Alert>
    if (!req) return null

    const runAction = async (fn, successMsg) => {
        setBusy(true)
        try {
            await fn()
            toast.success(successMsg)
            setDialog(null)
            setDecisionComment('')
            refresh()
        } catch (e) {
            toast.error(e.message)
        } finally {
            setBusy(false)
        }
    }

    const chooseFile = (e) => {
        const picked = e.target.files[0] || null
        setFileError('')
        if (picked) {
            const ext = picked.name.split('.').pop().toLowerCase()
            if (!EXTENSIONS.includes(ext)) setFileError('Only PDF, JPG and PNG files are allowed')
            else if (picked.size > MAX_MB * 1024 * 1024) setFileError(`The file is larger than ${MAX_MB} MB`)
        }
        setFile(picked)
    }

    const uploadAttachment = async (e) => {
        e.preventDefault()
        if (!file) {
            setFileError('Choose a file to upload')
            return
        }
        if (fileError) return
        setUploading(true)
        try {
            await requirementService.attachments.upload(req.id, file, docType, docDesc)
            toast.success('Attachment uploaded')
            setFile(null)
            setDocDesc('')
            setFileKey((k) => k + 1)
            refresh()
        } catch (err) {
            setFileError(err.message)
        } finally {
            setUploading(false)
        }
    }

    const downloadAttachment = async (doc) => {
        try {
            const res = await requirementService.attachments.download(req.id, doc.id)
            saveBlob(res.data, res.filename || doc.fileName)
        } catch (e) {
            toast.error(e.message)
        }
    }

    const deleteAttachment = async () => {
        setBusy(true)
        try {
            await requirementService.attachments.remove(req.id, deletingDoc.id)
            toast.success('Attachment deleted')
            setDeletingDoc(null)
            refresh()
        } catch (e) {
            toast.error(e.message)
            setDeletingDoc(null)
        } finally {
            setBusy(false)
        }
    }

    const mandatorySkills = (req.skills || []).filter((s) => s.skillType === 'MANDATORY')
    const optionalSkills = (req.skills || []).filter((s) => s.skillType === 'OPTIONAL')
    const [pLabel, pTone] = REQUIREMENT_PRIORITIES[req.priority] || [req.priority, 'neutral']

    const attachmentCols = [
        { key: 'fileName', header: 'File', render: (d) => <><strong>{d.fileName}</strong><br /><span className="muted">{formatBytes(d.sizeBytes)}</span></> },
        { key: 'documentType', header: 'Type', render: (d) => d.documentType.replace(/_/g, ' ') },
        { key: 'description', header: 'Notes', render: (d) => d.description || '—' },
        { key: 'uploadedAt', header: 'Uploaded', render: (d) => <>{formatDateTime(d.uploadedAt)}<br /><span className="muted">{d.uploadedByEmail || ''}</span></> },
        {
            key: 'actions',
            header: 'Actions',
            render: (d) => (
                <div className="row-actions">
                    <button type="button" className="btn btn-ghost btn-sm" onClick={() => downloadAttachment(d)}>
                        Download
                    </button>
                    {req.eligibleForAllocation && hasPermission('ALLOCATION_CREATE') && (
                        <Link className="btn btn-primary btn-sm" to={`/requirements/${req.id}/allocate`}>Allocate vendors</Link>
                    )}
                    {req.canEdit && (
                        <button type="button" className="btn btn-ghost btn-sm text-danger" onClick={() => setDeletingDoc(d)}>
                            Delete
                        </button>
                    )}
                </div>
            ),
        },
    ]

    return (
        <>
            <PageHeader
                title={`${req.requirementCode} · ${req.title}`}
                subtitle={`${req.clientName} · ${req.location} · ${WORK_MODES[req.workMode] || req.workMode} · ${EMPLOYMENT_TYPES[req.employmentType] || req.employmentType}`}
                actions={
                    <Link className="btn btn-ghost" to="/requirements">
                        Back to requirements
                    </Link>
                }
            />

            <section className="card">
                <div className="card-head">
                    <div className="row-actions" style={{ alignItems: 'center' }}>
                        <RequirementStatusBadge status={req.status} />
                        <Badge tone={pTone}>{pLabel} priority</Badge>
                        {req.eligibleForAllocation && <Badge tone="success">Eligible for vendor allocation</Badge>}
                        {req.status === 'PENDING_APPROVAL' && req.totalApprovalLevels && (
                            <span className="muted">
                Awaiting level {req.currentApprovalLevel} of {req.totalApprovalLevels}
              </span>
                        )}
                    </div>
                    <div className="row-actions">
                        {req.eligibleForAllocation && hasPermission('ALLOCATION_CREATE') && (
                            <Link className="btn btn-primary btn-sm" to={`/requirements/${req.id}/allocate`}>
                                Allocate vendors
                            </Link>
                        )}
                        {req.canEdit && (
                            <Link className="btn btn-ghost btn-sm" to={`/requirements/${req.id}/edit`}>
                                Edit
                            </Link>
                        )}
                        {req.canSubmit && (
                            <button type="button" className="btn btn-primary btn-sm" onClick={() => setDialog('submit')}>
                                Submit for approval
                            </button>
                        )}
                        {req.canApproveCurrentLevel && (
                            <>
                                <button type="button" className="btn btn-primary btn-sm" onClick={() => setDialog('approve')}>
                                    Approve
                                </button>
                                <button type="button" className="btn btn-danger btn-sm" onClick={() => setDialog('reject')}>
                                    Reject
                                </button>
                            </>
                        )}
                        {req.canHold && (
                            <button type="button" className="btn btn-ghost btn-sm" onClick={() => setDialog('hold')}>
                                Put on hold
                            </button>
                        )}
                        {req.canReopen && (
                            <button type="button" className="btn btn-primary btn-sm" onClick={() => setDialog('reopen')}>
                                Reopen
                            </button>
                        )}
                        {req.canClose && (
                            <button type="button" className="btn btn-danger btn-sm" onClick={() => setDialog('close')}>
                                Close requirement
                            </button>
                        )}
                    </div>
                </div>

                {req.statusReason && ['REJECTED', 'ON_HOLD', 'CLOSED'].includes(req.status) && (
                    <Alert type={req.status === 'REJECTED' ? 'error' : 'warning'}>
                        <strong>
                            {req.status === 'REJECTED' ? 'Rejection comment: ' : req.status === 'ON_HOLD' ? 'On hold reason: ' : 'Closure reason: '}
                        </strong>
                        {req.statusReason}
                    </Alert>
                )}
            </section>

            <section className="card">
                <div className="tabs" role="tablist">
                    {[
                        ['overview', 'Overview'],
                        ['attachments', `Attachments (${req.attachments?.length || 0})`],
                        ['approvals', `Approvals (${req.approvals?.length || 0})`],
                        ['history', 'History'],
                        ...(showAllocations ? [['allocations', 'Vendor allocations']] : []),
                        ...(showAllocations ? [['allocations', 'Vendor allocations']] : []),
                    ].map(([key, label]) => (
                        <button
                            key={key}
                            type="button"
                            role="tab"
                            aria-selected={tab === key}
                            className={`tab ${tab === key ? 'active' : ''}`}
                            onClick={() => setTab(key)}
                        >
                            {label}
                        </button>
                    ))}
                </div>

                {tab === 'overview' && (
                    <div>
                        <div className="stat-grid">
                            <div className="stat-card">
                                <span>Openings</span>
                                <strong>{req.openings}</strong>
                                <small className="muted">{req.filledOpenings} filled</small>
                            </div>
                            <div className="stat-card">
                                <span>Experience range</span>
                                <strong>
                                    {req.minExperienceYears}–{req.maxExperienceYears} yrs
                                </strong>
                                <small className="muted">{req.educationRequirement || 'Any graduate'}</small>
                            </div>
                            <div className="stat-card">
                                <span>CTC budget</span>
                                <strong>
                                    {req.currency} {Number(req.minCtc).toLocaleString()}–{Number(req.maxCtc).toLocaleString()}
                                </strong>
                                <small className="muted">Notice period: {req.noticePeriodDays === 0 ? 'Immediate' : `${req.noticePeriodDays} days`}</small>
                            </div>
                            <div className="stat-card">
                                <span>Location & mode</span>
                                <strong>{req.location}</strong>
                                <small className="muted">
                                    {WORK_MODES[req.workMode]} · {EMPLOYMENT_TYPES[req.employmentType]}
                                </small>
                            </div>
                        </div>

                        <h3>Mandatory skills</h3>
                        <div className="chips" style={{ marginBottom: 14 }}>
                            {mandatorySkills.map((s) => (
                                <span key={s.id} className="chip">
                  {s.skillName}
                                    {s.minYears != null ? ` (${s.minYears}+ yrs)` : ''}
                                    {s.proficiencyLevel ? ` · ${PROFICIENCY_LEVELS[s.proficiencyLevel] || s.proficiencyLevel}` : ''}
                </span>
                            ))}
                        </div>

                        {optionalSkills.length > 0 && (
                            <>
                                <h3>Optional / good-to-have skills</h3>
                                <div className="chips" style={{ marginBottom: 14 }}>
                                    {optionalSkills.map((s) => (
                                        <span key={s.id} className="chip" style={{ background: '#eef2f5', color: '#44525f' }}>
                      {s.skillName}
                                            {s.minYears != null ? ` (${s.minYears}+ yrs)` : ''}
                    </span>
                                    ))}
                                </div>
                            </>
                        )}

                        <h3>Job description</h3>
                        <p style={{ whiteSpace: 'pre-wrap' }}>{req.jobDescription}</p>

                        {req.responsibilities && (
                            <>
                                <h3>Responsibilities</h3>
                                <p style={{ whiteSpace: 'pre-wrap' }}>{req.responsibilities}</p>
                            </>
                        )}

                        <div className="two-col" style={{ marginTop: 16 }}>
                            <div>
                                <strong>Department:</strong> {req.department || '—'}
                                <br />
                                <strong>Education:</strong> {req.educationRequirement || '—'}
                                <br />
                                <strong>Certifications:</strong> {req.certifications || '—'}
                            </div>
                            <div>
                                <strong>Target date:</strong> {req.targetDate || '—'}
                                <br />
                                <strong>Submitted:</strong> {formatDateTime(req.submittedAt)}
                                <br />
                                <strong>Approved:</strong> {formatDateTime(req.approvedAt)}
                            </div>
                        </div>
                    </div>
                )}

                {tab === 'attachments' && (
                    <div>
                        <DataTable columns={attachmentCols} rows={req.attachments || []} loading={false} emptyTitle="No attachments uploaded yet" />
                        {req.status !== 'CLOSED' && (req.canEdit || req.canHold) && (
                            <form className="upload-form" onSubmit={uploadAttachment} noValidate>
                                <h3>Upload JD or requirement attachment</h3>
                                <div className="form-grid">
                                    <div className="field">
                                        <label htmlFor="att-type">Document type</label>
                                        <select id="att-type" value={docType} onChange={(e) => setDocType(e.target.value)}>
                                            <option value="JOB_DESCRIPTION">Job description</option>
                                            <option value="REQUIREMENT_ATTACHMENT">Supporting attachment</option>
                                            <option value="OTHER">Other</option>
                                        </select>
                                    </div>
                                    <TextField label="Description" value={docDesc} onChange={(e) => setDocDesc(e.target.value)} placeholder="Optional note" />
                                    <div className="field">
                                        <label htmlFor="att-file">File (PDF, JPG or PNG, up to {MAX_MB} MB)</label>
                                        <input id="att-file" key={fileKey} type="file" accept=".pdf,.jpg,.jpeg,.png" onChange={chooseFile} />
                                        {fileError && (
                                            <small className="error-text" role="alert">
                                                {fileError}
                                            </small>
                                        )}
                                    </div>
                                </div>
                                <button className="btn btn-primary" disabled={uploading}>
                                    {uploading ? 'Uploading…' : 'Upload attachment'}
                                </button>
                            </form>
                        )}
                    </div>
                )}

                {tab === 'approvals' && (
                    <div>
                        {approvalCycles.length === 0 ? (
                            <EmptyState title="Not submitted for approval yet" description="Save and submit this requirement to start the approval workflow." />
                        ) : (
                            approvalCycles.map(([cycle, steps]) => (
                                <div key={cycle} style={{ marginBottom: 20 }}>
                                    <h3>Approval cycle #{cycle}</h3>
                                    <ol className="timeline">
                                        {steps.map((a) => {
                                            const [sLabel, sTone] = APPROVAL_STATUS[a.status] || [a.status, 'neutral']
                                            return (
                                                <li key={a.id}>
                                                    <div className="row-actions" style={{ alignItems: 'center' }}>
                                                        <strong>
                                                            Level {a.levelOrder}: {a.levelName}
                                                        </strong>
                                                        <Badge tone={sTone}>{sLabel}</Badge>
                                                        <span className="muted">({APPROVER_TYPES[a.approverType] || a.approverType})</span>
                                                    </div>
                                                    {a.comments && <p className="timeline-reason">{a.comments}</p>}
                                                    <small className="muted">
                                                        {a.decidedAt
                                                            ? `Decided ${formatDateTime(a.decidedAt)} by ${a.decidedByName || a.decidedByEmail || 'Approver'}`
                                                            : `Created ${formatDateTime(a.createdAt)}`}
                                                    </small>
                                                </li>
                                            )
                                        })}
                                    </ol>
                                </div>
                            ))
                        )}
                    </div>
                )}

                {tab === 'allocations' && showAllocations && <AllocationsPanel requirement={req} />}
                {tab === 'allocations' && showAllocations && <AllocationsPanel requirement={req} />}
                {tab === 'history' && (
                    <div>
                        {historyLoading ? (
                            <Spinner />
                        ) : !history?.length ? (
                            <EmptyState title="No history entries yet" />
                        ) : (
                            <ol className="timeline">
                                {history.map((h) => (
                                    <li key={h.id}>
                                        <strong>{REQUIREMENT_HISTORY_LABELS[h.action] || h.action}</strong>
                                        {h.oldStatus && h.newStatus && h.oldStatus !== h.newStatus && (
                                            <span className="muted">
                        {' '}
                                                · {h.oldStatus} → {h.newStatus}
                      </span>
                                        )}
                                        {h.fieldChanges && <div className="muted">{h.fieldChanges}</div>}
                                        {h.comments && <p className="timeline-reason">{h.comments}</p>}
                                        <small className="muted">
                                            {formatDateTime(h.createdAt)} · {h.performedByName || h.performedByEmail || 'system'}
                                        </small>
                                    </li>
                                ))}
                            </ol>
                        )}
                    </div>
                )}
            </section>

            {dialog === 'submit' && (
                <ConfirmDialog
                    title="Submit requirement for approval?"
                    message={`"${req.title}" will enter the configured approval workflow and notify the first approver.`}
                    confirmLabel="Submit"
                    busy={busy}
                    onConfirm={() => runAction(() => requirementService.submit(req.id), 'Requirement submitted for approval')}
                    onCancel={() => setDialog(null)}
                />
            )}

            {dialog === 'approve' && (
                <Modal
                    title={`Approve level ${req.currentApprovalLevel || ''}`}
                    onClose={() => !busy && setDialog(null)}
                    footer={
                        <>
                            <button type="button" className="btn btn-ghost" disabled={busy} onClick={() => setDialog(null)}>
                                Cancel
                            </button>
                            <button
                                type="button"
                                className="btn btn-primary"
                                disabled={busy}
                                onClick={() => runAction(() => requirementService.approve(req.id, decisionComment), 'Requirement approved')}
                            >
                                {busy ? 'Approving…' : 'Confirm approval'}
                            </button>
                        </>
                    }
                >
                    <p className="muted">Optionally add approval comments before advancing or opening this requirement.</p>
                    <TextAreaField
                        label="Approval comments (optional)"
                        value={decisionComment}
                        onChange={(e) => setDecisionComment(e.target.value)}
                        placeholder="Looks good to proceed…"
                    />
                </Modal>
            )}

            {dialog === 'reopen' && (
                <Modal
                    title="Reopen requirement"
                    onClose={() => !busy && setDialog(null)}
                    footer={
                        <>
                            <button type="button" className="btn btn-ghost" disabled={busy} onClick={() => setDialog(null)}>
                                Cancel
                            </button>
                            <button
                                type="button"
                                className="btn btn-primary"
                                disabled={busy}
                                onClick={() => runAction(() => requirementService.reopen(req.id, decisionComment), 'Requirement reopened')}
                            >
                                {busy ? 'Reopening…' : 'Reopen'}
                            </button>
                        </>
                    }
                >
                    <p className="muted">Reopening moves this requirement back to Open so allocations/submissions can resume.</p>
                    <TextAreaField
                        label="Reason (optional)"
                        value={decisionComment}
                        onChange={(e) => setDecisionComment(e.target.value)}
                        placeholder="Hiring resumed for Q1…"
                    />
                </Modal>
            )}

            {dialog === 'reject' && (
                <ReasonDialog
                    title="Reject requirement"
                    intro="Provide a rejection comment so the client can update the requirement and resubmit."
                    label="Rejection comments"
                    confirmLabel="Reject requirement"
                    onSubmit={async (reason) => {
                        await requirementService.reject(req.id, reason)
                        toast.success('Requirement rejected')
                        setDialog(null)
                        refresh()
                    }}
                    onClose={() => setDialog(null)}
                />
            )}

            {dialog === 'hold' && (
                <ReasonDialog
                    title="Put requirement on hold"
                    intro="Temporarily pause hiring on this requirement. It can be reopened later."
                    label="Hold reason"
                    confirmLabel="Put on hold"
                    onSubmit={async (reason) => {
                        await requirementService.hold(req.id, reason)
                        toast.success('Requirement put on hold')
                        setDialog(null)
                        refresh()
                    }}
                    onClose={() => setDialog(null)}
                />
            )}

            {dialog === 'close' && (
                <ReasonDialog
                    title="Close requirement"
                    intro="Close this requirement (e.g., positions filled or cancelled). It can be reopened later if needed."
                    label="Closure reason"
                    confirmLabel="Close requirement"
                    onSubmit={async (reason) => {
                        await requirementService.close(req.id, reason)
                        toast.success('Requirement closed')
                        setDialog(null)
                        refresh()
                    }}
                    onClose={() => setDialog(null)}
                />
            )}

            {deletingDoc && (
                <ConfirmDialog
                    title="Delete attachment?"
                    message={`${deletingDoc.fileName} will be permanently deleted.`}
                    confirmLabel="Delete"
                    danger
                    busy={busy}
                    onConfirm={deleteAttachment}
                    onCancel={() => setDeletingDoc(null)}
                />
            )}
        </>
    )
}