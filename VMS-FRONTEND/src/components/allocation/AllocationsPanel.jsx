import { Link } from 'react-router-dom'
import Alert from '../common/Alert'
import EmptyState from '../common/EmptyState'
import Spinner from '../common/Spinner'
import DataTable from '../tables/DataTable'
import { VendorTierBadge } from '../vendor/VendorBadges'
import { useAuth } from '../../hooks/useAuth'
import { useLoader } from '../../hooks/useLoader'
import { allocationService } from '../../services/allocationService'
import { formatDate } from '../../utils/allocationUtils'
import { AllocationStatusBadge, DeadlineBadge, SlaBadge } from './AllocationBadges'
import '../../styles/allocation.css'

/** "Vendor allocations" tab of a requirement: who it was offered to and where each allocation stands. */
export default function AllocationsPanel({ requirement }) {
    const { user, hasPermission } = useAuth()
    const { data, loading, error } = useLoader(() => allocationService.forRequirement(requirement.id), [requirement.id])
    const canAllocate = hasPermission('ALLOCATION_CREATE') && requirement.eligibleForAllocation
    const isClient = Boolean(user.clientId)

    const columns = [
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
        {
            key: 'status',
            header: 'Status',
            render: (a) => (
                <>
                    <AllocationStatusBadge status={a.status} />
                    {a.status === 'PENDING' && <span className="alloc-sub">Reply by {new Date(a.responseDeadline).toLocaleString()}</span>}
                </>
            ),
        },
        {
            key: 'deadline',
            header: 'Submission deadline',
            render: (a) => (
                <>
                    {formatDate(a.submissionDeadline)} <DeadlineBadge state={a.deadlineState} />
                </>
            ),
        },
        { key: 'submissions', header: 'Submissions', render: (a) => `${a.submissionsCount} of ${a.submissionCap}` },
        { key: 'sla', header: 'SLA', render: (a) => <SlaBadge status={a.slaStatus} /> },
        {
            key: 'open',
            header: '',
            render: (a) => (
                <Link className="btn btn-ghost btn-sm" to={`/allocations/${a.id}`}>
                    {a.canReallocate ? 'Review' : 'View'}
                </Link>
            ),
        },
    ]

    return (
        <div>
            {canAllocate && (
                <div className="row-actions" style={{ marginBottom: 12 }}>
                    <Link className="btn btn-primary btn-sm" to={`/requirements/${requirement.id}/allocate`}>
                        Allocate vendors
                    </Link>
                </div>
            )}
            <Alert>{error}</Alert>
            {loading ? (
                <Spinner />
            ) : (data || []).length === 0 ? (
                <EmptyState
                    title="Not allocated to any vendor yet"
                    message={
                        canAllocate
                            ? 'Choose vendors to offer this requirement to.'
                            : isClient
                              ? 'Once the VMS team allocates this requirement, the vendors working on it appear here.'
                              : requirement.eligibleForAllocation
                                ? 'Allocation has not started.'
                                : 'Only approved, open requirements can be allocated.'
                    }
                />
            ) : (
                <DataTable columns={columns} rows={data} loading={false} />
            )}
        </div>
    )
}
