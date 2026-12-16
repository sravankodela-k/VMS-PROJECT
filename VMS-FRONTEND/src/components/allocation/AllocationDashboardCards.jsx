import { Link } from 'react-router-dom'
import { useAuth } from '../../hooks/useAuth'
import { useLoader } from '../../hooks/useLoader'
import { allocationService } from '../../services/allocationService'

/** Allocation numbers for the dashboard (staff and vendors). Renders nothing when not applicable or unavailable. */
export default function AllocationDashboardCards() {
    const { user, hasAnyPermission } = useAuth()
    const applicable = !user.clientId && hasAnyPermission(['ALLOCATION_VIEW', 'ALLOCATION_VIEW_OWN'])
    const { data } = useLoader(() => (applicable ? allocationService.stats() : Promise.resolve(null)), [applicable])
    if (!applicable || !data) return null
    const vendor = user.role === 'VENDOR'
    return (
        <div className="stat-grid">
            <div className="stat-card">
                <span>{vendor ? 'Awaiting your response' : 'Allocations awaiting a vendor'}</span>
                <strong>{data.pending}</strong>
                <Link to="/allocations?status=PENDING">{vendor ? 'Respond now' : 'Review'}</Link>
            </div>
            <div className="stat-card">
                <span>{vendor ? 'Accepted allocations' : 'Accepted by vendors'}</span>
                <strong>{data.accepted}</strong>
                <Link to="/allocations?status=ACCEPTED">View</Link>
            </div>
            <div className="stat-card">
                <span>Past submission deadline</span>
                <strong>{data.overdue}</strong>
                <Link to="/allocations?status=ACCEPTED">Review</Link>
            </div>
        </div>
    )
}
