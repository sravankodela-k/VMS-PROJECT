import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import Alert from '../../components/common/Alert'
import PageHeader from '../../components/common/PageHeader'
import Spinner from '../../components/common/Spinner'
import ClientStatusBadge from '../../components/client/ClientStatusBadge'
import { VendorStatusBadge } from '../../components/vendor/VendorBadges'
import LoginHistoryTable from '../../components/tables/LoginHistoryTable'
import { useAuth } from '../../hooks/useAuth'
import { clientScope, clientService } from '../../services/clientService'
import { requirementService } from '../../services/requirementService'
import { vendorScope, vendorService } from '../../services/vendorService'
import { roleService } from '../../services/roleService'
import { securityEventService } from '../../services/securityEventService'
import { sessionService } from '../../services/sessionService'
import { userService } from '../../services/userService'
import { ROLE_LABELS } from '../../utils/constants'
import { formatDateTime } from '../../utils/format'
import AllocationDashboardCards from '../../components/allocation/AllocationDashboardCards'
export default function DashboardPage() {
  const { user, hasPermission, hasAnyPermission } = useAuth()
  const [stats, setStats] = useState(null)
  const [recent, setRecent] = useState([])
  const [error, setError] = useState('')

  useEffect(() => {
    let cancelled = false
    async function load() {
      try {
        const jobs = {
          sessions: sessionService.mine(),
          history: securityEventService.mine({ page: 0, size: 5 }),
        }
        if (hasPermission('USER_VIEW')) {
          jobs.users = userService.search({ page: 0, size: 1 })
          jobs.locked = userService.search({ page: 0, size: 1, status: 'LOCKED' })
        }
        if (hasPermission('ROLE_VIEW')) jobs.roles = roleService.list()
        if (hasPermission('CLIENT_VIEW')) jobs.pendingClients = clientService.search({ page: 0, size: 1, status: 'PENDING' })
        if (user.clientId) jobs.company = clientScope('me').get()
        if (hasPermission('VENDOR_VIEW')) jobs.pendingVendors = vendorService.search({ page: 0, size: 1, status: 'PENDING' })
        if (user.role === 'VENDOR') jobs.agency = vendorScope('me').get()
        if (user.clientId || hasAnyPermission(['REQUIREMENT_VIEW', 'REQUIREMENT_VIEW_ALLOCATED'])) {
          jobs.reqStats = requirementService.stats()
        }

        // Each card loads independently: one failing call must not take the whole dashboard down.
        const keys = Object.keys(jobs)
        const settled = await Promise.allSettled(Object.values(jobs))
        if (cancelled) return
        const byKey = {}
        settled.forEach((r, i) => { if (r.status === 'fulfilled') byKey[keys[i]] = r.value })
        if (settled.every((r) => r.status === 'rejected')) throw settled[0].reason
        setStats({
          sessions: byKey.sessions?.length ?? 0,
          users: byKey.users?.totalElements,
          locked: byKey.locked?.totalElements,
          roles: byKey.roles?.length,
          pendingClients: byKey.pendingClients?.totalElements,
          company: byKey.company,
          pendingVendors: byKey.pendingVendors?.totalElements,
          agency: byKey.agency,
          reqStats: byKey.reqStats,
        })
        setRecent(byKey.history?.content ?? [])
      } catch (e) {
        if (!cancelled) setError(e.message)
      }
    }
    load()
    return () => { cancelled = true }
  }, [hasPermission, hasAnyPermission, user.clientId, user.role])

  return (
      <>
        <PageHeader title={`Welcome, ${user.fullName.split(' ')[0]}`} subtitle={`Signed in as ${ROLE_LABELS[user.role] || user.role} · last sign-in ${formatDateTime(user.lastLoginAt)}`} />
        <Alert>{error}</Alert>
        {!stats && !error && <Spinner />}
        {stats && (
            <div className="stat-grid">
              <div className="stat-card"><span>Active sessions</span><strong>{stats.sessions}</strong><Link to="/sessions">Manage devices</Link></div>
              <div className="stat-card"><span>Permissions held</span><strong>{user.permissions.length}</strong><Link to="/profile">View in profile</Link></div>
              {stats.users !== undefined && <div className="stat-card"><span>Total users</span><strong>{stats.users}</strong><Link to="/users">Manage users</Link></div>}
              {stats.locked !== undefined && <div className="stat-card"><span>Locked accounts</span><strong>{stats.locked}</strong><Link to="/users">Review</Link></div>}
              {stats.pendingClients !== undefined && <div className="stat-card"><span>Clients awaiting review</span><strong>{stats.pendingClients}</strong><Link to="/clients?status=PENDING">Review now</Link></div>}
              {stats.pendingVendors !== undefined && <div className="stat-card"><span>Vendors awaiting review</span><strong>{stats.pendingVendors}</strong><Link to="/vendors?status=PENDING">Review now</Link></div>}
              {stats.agency && <div className="stat-card"><span>Agency status</span><strong><VendorStatusBadge status={stats.agency.status} /></strong><Link to="/agency">{stats.agency.agencyName}</Link></div>}
              {stats.company && <div className="stat-card"><span>Company status</span><strong><ClientStatusBadge status={stats.company.status} /></strong><Link to="/company">{stats.company.companyName}</Link></div>}
              {stats.reqStats && <div className="stat-card"><span>Open requirements</span><strong>{stats.reqStats.open}</strong><Link to="/requirements?status=OPEN">View open</Link></div>}
              {stats.reqStats && user.role !== 'VENDOR' && <div className="stat-card"><span>Requirements to approve</span><strong>{stats.reqStats.awaitingMyApproval}</strong><Link to="/requirements?status=PENDING_APPROVAL&pendingMyApproval=true">Review queue</Link></div>}
              {stats.roles !== undefined && <div className="stat-card"><span>Roles</span><strong>{stats.roles}</strong><Link to="/roles">Manage roles</Link></div>}
            </div>
        )}

        <AllocationDashboardCards />
        <section className="card">
          <div className="card-head"><h2>Recent account activity</h2><Link to="/login-history">View all</Link></div>
          <LoginHistoryTable rows={recent} loading={!stats && !error} />
        </section>
      </>
  )
}