import { useState } from 'react'
import { Link, useSearchParams } from 'react-router-dom'
import { AllocationStatusBadge, DeadlineBadge, SlaBadge } from '../../components/allocation/AllocationBadges'
import Alert from '../../components/common/Alert'
import ConfirmDialog from '../../components/common/ConfirmDialog'
import PageHeader from '../../components/common/PageHeader'
import Pagination from '../../components/common/Pagination'
import ReasonDialog from '../../components/client/ReasonDialog'
import DataTable from '../../components/tables/DataTable'
import { VendorTierBadge } from '../../components/vendor/VendorBadges'
import { useAuth } from '../../hooks/useAuth'
import { useDebounce } from '../../hooks/useDebounce'
import { useLoader } from '../../hooks/useLoader'
import { useToast } from '../../hooks/useToast'
import { allocationService } from '../../services/allocationService'
import { ALLOCATION_STATUS, formatDate } from '../../utils/allocationUtils'
import { formatDateTime } from '../../utils/format'
import '../../styles/allocation.css'

/** Vendor allocations. Staff see every allocation, a vendor sees its own agency's, a client sees its own requirements'. */
export default function AllocationsPage() {
    const { user, hasPermission } = useAuth()
    const toast = useToast()
    const isVendor = user.role === 'VENDOR'
    const isClient = Boolean(user.clientId)
    const canRespond = isVendor && hasPermission('ALLOCATION_RESPOND')

    const [params, setParams] = useSearchParams()
    const status = params.get('status') || ''
    const [q, setQ] = useState('')
    const debouncedQ = useDebounce(q)
    const [sort, setSort] = useState({ field: 'allocatedAt', dir: 'desc' })
    const [page, setPage] = useState(0)
    const [size, setSize] = useState(10)
    const [dialog, setDialog] = useState(null) // { type: 'accept' | 'decline', allocation }
    const [busy, setBusy] = useState(false)

    const { data: stats, reload: reloadStats } = useLoader(() => allocationService.stats(), [])
    const { data, loading, error, reload } = useLoader(
        () => allocationService.search({ q: debouncedQ, status, page, size, sort: `${sort.field},${sort.dir}` }),
        [debouncedQ, status, page, size, sort],
    )

    const onSort = (field) => {
        setSort((s) => (s.field === field ? { field, dir: s.dir === 'asc' ? 'desc' : 'asc' } : { field, dir: 'asc' }))
        setPage(0)
    }
    const setStatus = (value) => {
        setParams(value ? { status: value } : {})
        setPage(0)
    }
    const refresh = () => {
        reload()
        reloadStats()
    }

    const accept = async () => {
        setBusy(true)
        try {
            await allocationService.accept(dialog.allocation.id)
            toast.success('Allocation accepted')
            setDialog(null)
            refresh()
        } catch (e) {
            toast.error(e.message)
        } finally {
            setBusy(false)
        }
    }

    const columns = [
        {
            key: 'requirement',
            header: 'Requirement',
            sortField: 'id',
            render: (a) => (
                <>
                    <strong>{a.requirementTitle}</strong>
                    <span className="alloc-sub">{a.requirementCode}{!isVendor ? ` · ${a.clientName}` : ''}</span>
                </>
            ),
        },
        ...(isVendor
            ? []
            : [
                  {
                      key: 'vendor',
                      header: 'Vendor',
                      render: (a) => (
                          <>
                              <strong>{a.vendorName}</strong>
                              <span className="alloc-sub"><VendorTierBadge tier={a.vendorTier} /></span>
                          </>
                      ),
                  },
              ]),
        {
            key: 'status',
            header: 'Status',
            sortField: 'status',
            render: (a) => (
                <>
                    <AllocationStatusBadge status={a.status} />
                    {a.status === 'PENDING' && (
                        <span className={`alloc-sub ${a.responseOverdue ? 'text-danger' : ''}`}>
                            {a.responseOverdue ? 'Response overdue' : `Reply by ${formatDateTime(a.responseDeadline)}`}
                        </span>
                    )}
                </>
            ),
        },
        {
            key: 'deadline',
            header: 'Submission deadline',
            sortField: 'submissionDeadline',
            render: (a) => (
                <>
                    {formatDate(a.submissionDeadline)} <DeadlineBadge state={a.deadlineState} />
                </>
            ),
        },
        { key: 'submissions', header: 'Submissions', render: (a) => `${a.submissionsCount} of ${a.submissionCap}` },
        { key: 'sla', header: 'SLA', render: (a) => <SlaBadge status={a.slaStatus} /> },
        {
            key: 'actions',
            header: '',
            render: (a) => (
                <div className="row-actions">
                    {canRespond && a.status === 'PENDING' && !a.responseOverdue && (
                        <>
                            <button type="button" className="btn btn-primary btn-sm" onClick={() => setDialog({ type: 'accept', allocation: a })} aria-label={`Accept ${a.requirementCode}`}>
                                Accept
                            </button>
                            <button type="button" className="btn btn-ghost btn-sm" onClick={() => setDialog({ type: 'decline', allocation: a })} aria-label={`Decline ${a.requirementCode}`}>
                                Decline
                            </button>
                        </>
                    )}
                    <Link className="btn btn-ghost btn-sm" to={`/allocations/${a.id}`}>
                        View
                    </Link>
                </div>
            ),
        },
    ]

    const card = (label, value, filter, hint) => (
        <div className="stat-card">
            <span>{label}</span>
            <strong>{value ?? 0}</strong>
            {filter !== undefined && (
                <button type="button" className="link-btn" onClick={() => setStatus(filter)} aria-label={hint || `Show ${label.toLowerCase()}`}>
                    {filter === '' ? 'View all' : 'Show'}
                </button>
            )}
        </div>
    )

    return (
        <>
            <PageHeader
                title={isVendor ? 'My allocations' : 'Vendor allocations'}
                subtitle={
                    isVendor
                        ? 'Requirements offered to your agency. Accept or decline before the response deadline.'
                        : isClient
                          ? 'The vendors working on your requirements and where each stands.'
                          : 'Track what each vendor was offered, their answers, deadlines and SLAs.'
                }
            />
            <Alert>{error}</Alert>

            {stats && (
                <div className="stat-grid">
                    {card('All allocations', stats.total, '')}
                    {card('Awaiting response', stats.pending, 'PENDING')}
                    {card('Accepted', stats.accepted, 'ACCEPTED')}
                    {card('Declined', stats.declined, 'DECLINED')}
                    {card('Expired', stats.expired, 'EXPIRED')}
                    {!isVendor && !isClient && card('Revoked', stats.revoked, 'REVOKED')}
                    <div className="stat-card">
                        <span>Past submission deadline</span>
                        <strong>{stats.overdue}</strong>
                        <button type="button" className="link-btn" onClick={() => setStatus('ACCEPTED')}>
                            Show accepted
                        </button>
                    </div>
                </div>
            )}

            <section className="card">
                <div className="toolbar">
                    <input
                        type="search"
                        placeholder={isVendor ? 'Search requirement or code…' : 'Search requirement, code, vendor or client…'}
                        value={q}
                        onChange={(e) => {
                            setQ(e.target.value)
                            setPage(0)
                        }}
                        aria-label="Search allocations"
                    />
                    <select value={status} onChange={(e) => setStatus(e.target.value)} aria-label="Filter by status">
                        <option value="">All statuses</option>
                        {Object.entries(ALLOCATION_STATUS).map(([value, [label]]) => (
                            <option key={value} value={value}>
                                {label}
                            </option>
                        ))}
                    </select>
                </div>
                <DataTable
                    columns={columns}
                    rows={data?.content || []}
                    loading={loading}
                    sort={sort}
                    onSort={onSort}
                    emptyTitle={status || debouncedQ ? 'No allocations match your filters' : isVendor ? 'Nothing allocated to your agency yet' : 'No allocations yet'}
                    emptyMessage={!status && !debouncedQ && isVendor ? 'New requirements offered to you appear here and in your notifications.' : undefined}
                />
                <Pagination
                    page={page}
                    size={size}
                    totalPages={data?.totalPages || 0}
                    totalElements={data?.totalElements || 0}
                    onPageChange={setPage}
                    onSizeChange={(s) => {
                        setSize(s)
                        setPage(0)
                    }}
                />
            </section>

            {dialog?.type === 'accept' && (
                <ConfirmDialog
                    title="Accept this allocation?"
                    message={`You will be able to submit up to ${dialog.allocation.submissionCap} candidates for "${dialog.allocation.requirementTitle}" until ${formatDate(dialog.allocation.submissionDeadline)}. The ${dialog.allocation.slaHours}-hour SLA for your first submission starts now.`}
                    confirmLabel="Accept allocation"
                    busy={busy}
                    onConfirm={accept}
                    onCancel={() => setDialog(null)}
                />
            )}
            {dialog?.type === 'decline' && (
                <ReasonDialog
                    title="Decline this allocation"
                    intro={`Tell the VMS team why ${dialog.allocation.requirementCode} is not a fit for your agency.`}
                    label="Reason for declining"
                    confirmLabel="Decline allocation"
                    minLength={3}
                    onSubmit={async (reason) => {
                        await allocationService.decline(dialog.allocation.id, reason)
                        toast.success('Allocation declined')
                        setDialog(null)
                        refresh()
                    }}
                    onClose={() => setDialog(null)}
                />
            )}
        </>
    )
}
