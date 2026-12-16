import { useState } from 'react'
import { Link, useParams } from 'react-router-dom'
import { AllocationStatusBadge, DeadlineBadge, ScoreMeter, SlaBadge } from '../../components/allocation/AllocationBadges'
import { ReallocateDialog, TermsDialog } from '../../components/allocation/AllocationDialogs'
import Alert from '../../components/common/Alert'
import ConfirmDialog from '../../components/common/ConfirmDialog'
import EmptyState from '../../components/common/EmptyState'
import PageHeader from '../../components/common/PageHeader'
import Spinner from '../../components/common/Spinner'
import ReasonDialog from '../../components/client/ReasonDialog'
import { VendorTierBadge } from '../../components/vendor/VendorBadges'
import { useAuth } from '../../hooks/useAuth'
import { useLoader } from '../../hooks/useLoader'
import { useToast } from '../../hooks/useToast'
import { allocationService } from '../../services/allocationService'
import { ALLOCATION_HISTORY_LABELS, SUBMIT_BLOCK_REASONS, formatDate } from '../../utils/allocationUtils'
import { formatDateTime } from '../../utils/format'
import '../../styles/allocation.css'

export default function AllocationDetailPage() {
    const { id } = useParams()
    const { user, hasPermission } = useAuth()
    const toast = useToast()
    const isVendor = user.role === 'VENDOR'
    const isClient = Boolean(user.clientId)

    const [tab, setTab] = useState('overview')
    const [version, setVersion] = useState(0)
    const [dialog, setDialog] = useState(null) // accept | decline | revoke | terms | reallocate
    const [busy, setBusy] = useState(false)

    const { data: a, loading, error, reload } = useLoader(() => allocationService.get(id), [id])
    const status = a?.status
    const { data: history, loading: historyLoading } = useLoader(
        () => (isClient ? Promise.resolve([]) : allocationService.history(id)),
        [id, isClient, version],
    )
    const { data: eligibility } = useLoader(
        () => (status === 'ACCEPTED' && !isClient ? allocationService.eligibility(id) : Promise.resolve(null)),
        [id, status, isClient, version],
    )

    const refresh = () => {
        setVersion((v) => v + 1)
        reload()
    }
    const close = () => setDialog(null)
    const done = (message) => {
        toast.success(message)
        close()
        refresh()
    }

    const accept = async () => {
        setBusy(true)
        try {
            await allocationService.accept(a.id)
            done('Allocation accepted')
        } catch (e) {
            toast.error(e.message)
        } finally {
            setBusy(false)
        }
    }

    if (loading && !a) return <Spinner />
    if (error) return <Alert>{error}</Alert>
    if (!a) return null

    const canRespond = isVendor && hasPermission('ALLOCATION_RESPOND') && a.status === 'PENDING' && !a.responseOverdue
    const canManage = !isVendor && !isClient && hasPermission('ALLOCATION_MANAGE')
    const live = a.status === 'PENDING' || a.status === 'ACCEPTED'
    const tabs = [['overview', 'Overview'], ...(isClient ? [] : [['history', 'History']])]

    return (
        <>
            <PageHeader
                title={`${a.requirementCode} · ${a.requirementTitle}`}
                subtitle={isVendor ? `Allocated to your agency · ${a.clientName}` : `${a.vendorName} · ${a.clientName}`}
                actions={
                    <Link className="btn btn-ghost" to="/allocations">
                        Back to allocations
                    </Link>
                }
            />

            <section className="card">
                <div className="card-head">
                    <div className="row-actions" style={{ alignItems: 'center' }}>
                        <AllocationStatusBadge status={a.status} />
                        <DeadlineBadge state={a.deadlineState} />
                        {a.status === 'ACCEPTED' && <SlaBadge status={a.slaStatus} />}
                    </div>
                    <div className="row-actions">
                        {canRespond && (
                            <>
                                <button type="button" className="btn btn-primary btn-sm" onClick={() => setDialog('accept')}>
                                    Accept allocation
                                </button>
                                <button type="button" className="btn btn-danger btn-sm" onClick={() => setDialog('decline')}>
                                    Decline
                                </button>
                            </>
                        )}
                        {canManage && live && (
                            <>
                                <button type="button" className="btn btn-ghost btn-sm" onClick={() => setDialog('terms')}>
                                    Change terms
                                </button>
                                <button type="button" className="btn btn-danger btn-sm" onClick={() => setDialog('revoke')}>
                                    Revoke
                                </button>
                            </>
                        )}
                        {canManage && a.canReallocate && (
                            <button type="button" className="btn btn-primary btn-sm" onClick={() => setDialog('reallocate')}>
                                Reassign to another vendor
                            </button>
                        )}
                    </div>
                </div>

                {a.status === 'PENDING' && (
                    <Alert type={a.responseOverdue ? 'warning' : 'info'}>
                        {a.responseOverdue
                            ? 'The response window has elapsed. This allocation will expire shortly.'
                            : isVendor
                              ? `Please accept or decline before ${formatDateTime(a.responseDeadline)}.`
                              : `Waiting for ${a.vendorName} to respond by ${formatDateTime(a.responseDeadline)}.`}
                    </Alert>
                )}
                {a.status === 'DECLINED' && !isClient && a.declineReason && (
                    <Alert type="warning"><strong>Decline reason: </strong>{a.declineReason}</Alert>
                )}
                {['REVOKED', 'EXPIRED'].includes(a.status) && !isClient && a.statusReason && (
                    <Alert type="warning"><strong>{a.status === 'REVOKED' ? 'Revocation reason: ' : 'Expired: '}</strong>{a.statusReason}</Alert>
                )}
                {eligibility && (
                    <Alert type={eligibility.eligible ? 'success' : 'warning'}>
                        {eligibility.eligible
                            ? `Submissions are open: ${eligibility.remainingSubmissions} of ${eligibility.submissionCap} slots left until ${formatDate(eligibility.submissionDeadline)}.`
                            : `Submissions are closed: ${SUBMIT_BLOCK_REASONS[eligibility.reasonCode] || eligibility.message}.`}
                    </Alert>
                )}
            </section>

            <section className="card">
                <div className="tabs" role="tablist">
                    {tabs.map(([key, label]) => (
                        <button key={key} type="button" role="tab" aria-selected={tab === key} className={`tab ${tab === key ? 'active' : ''}`} onClick={() => setTab(key)}>
                            {label}
                        </button>
                    ))}
                </div>

                {tab === 'overview' && (
                    <div className="two-col">
                        <dl className="details">
                            <dt>Requirement</dt>
                            <dd><Link to={`/requirements/${a.requirementId}`}>{a.requirementCode}</Link></dd>
                            {!isVendor && (
                                <>
                                    <dt>Vendor</dt>
                                    <dd>{a.vendorName} <VendorTierBadge tier={a.vendorTier} /></dd>
                                </>
                            )}
                            <dt>Allocated on</dt>
                            <dd>{formatDateTime(a.allocatedAt)}</dd>
                            <dt>{a.status === 'PENDING' ? 'Respond by' : 'Responded on'}</dt>
                            <dd>{a.status === 'PENDING' ? formatDateTime(a.responseDeadline) : formatDateTime(a.respondedAt)}</dd>
                            {!isClient && a.matchScore != null && (
                                <>
                                    <dt>Match score</dt>
                                    <dd><ScoreMeter value={a.matchScore} /></dd>
                                </>
                            )}
                            {a.reallocatedFromId && (
                                <>
                                    <dt>Reassigned from</dt>
                                    <dd><Link to={`/allocations/${a.reallocatedFromId}`}>Allocation #{a.reallocatedFromId}</Link></dd>
                                </>
                            )}
                            {a.reallocatedToId && (
                                <>
                                    <dt>Reassigned to</dt>
                                    <dd><Link to={`/allocations/${a.reallocatedToId}`}>Allocation #{a.reallocatedToId}</Link></dd>
                                </>
                            )}
                        </dl>
                        <dl className="details">
                            <dt>Submission deadline</dt>
                            <dd>{formatDate(a.submissionDeadline)}</dd>
                            <dt>Submissions</dt>
                            <dd>{a.submissionsCount} of {a.submissionCap} ({a.remainingSubmissions} left)</dd>
                            <dt>First-submission SLA</dt>
                            <dd>
                                {a.slaHours} hours
                                {a.slaDueAt && <> · due {formatDateTime(a.slaDueAt)}</>}
                            </dd>
                            <dt>SLA status</dt>
                            <dd><SlaBadge status={a.slaStatus} /></dd>
                            {a.notes && !isClient && (
                                <>
                                    <dt>Notes</dt>
                                    <dd>{a.notes}</dd>
                                </>
                            )}
                        </dl>
                    </div>
                )}

                {tab === 'history' && (
                    <div>
                        {historyLoading ? (
                            <Spinner />
                        ) : !history?.length ? (
                            <EmptyState title="No history yet" />
                        ) : (
                            <ol className="timeline">
                                {history.map((h) => (
                                    <li key={h.id}>
                                        <strong>{ALLOCATION_HISTORY_LABELS[h.action] || h.action}</strong>
                                        {h.oldStatus && h.newStatus && h.oldStatus !== h.newStatus && (
                                            <span className="muted"> · {h.oldStatus} → {h.newStatus}</span>
                                        )}
                                        {h.comments && <p className="timeline-reason">{h.comments}</p>}
                                        <small className="muted">
                                            {formatDateTime(h.createdAt)} · {h.performedByName || h.performedByEmail || 'System'}
                                        </small>
                                    </li>
                                ))}
                            </ol>
                        )}
                    </div>
                )}
            </section>

            {dialog === 'accept' && (
                <ConfirmDialog
                    title="Accept this allocation?"
                    message={`You will be able to submit up to ${a.submissionCap} candidates until ${formatDate(a.submissionDeadline)}. The ${a.slaHours}-hour SLA for your first submission starts now.`}
                    confirmLabel="Accept allocation"
                    busy={busy}
                    onConfirm={accept}
                    onCancel={close}
                />
            )}
            {dialog === 'decline' && (
                <ReasonDialog
                    title="Decline this allocation"
                    intro="Tell the VMS team why this requirement is not a fit for your agency."
                    label="Reason for declining"
                    confirmLabel="Decline allocation"
                    minLength={3}
                    onSubmit={async (reason) => {
                        await allocationService.decline(a.id, reason)
                        done('Allocation declined')
                    }}
                    onClose={close}
                />
            )}
            {dialog === 'revoke' && (
                <ReasonDialog
                    title="Revoke this allocation"
                    intro={`${a.vendorName} will be told the allocation was withdrawn and can no longer submit candidates.`}
                    label="Reason for revoking"
                    confirmLabel="Revoke allocation"
                    minLength={3}
                    onSubmit={async (reason) => {
                        await allocationService.revoke(a.id, reason)
                        done('Allocation revoked')
                    }}
                    onClose={close}
                />
            )}
            {dialog === 'terms' && (
                <TermsDialog
                    allocation={a}
                    onSubmit={async (payload) => {
                        await allocationService.updateTerms(a.id, payload)
                        done('Allocation terms updated')
                    }}
                    onClose={close}
                />
            )}
            {dialog === 'reallocate' && (
                <ReallocateDialog
                    allocation={a}
                    onSubmit={async (payload) => {
                        await allocationService.reallocate(a.id, payload)
                        done('Allocation reassigned')
                    }}
                    onClose={close}
                />
            )}
        </>
    )
}
