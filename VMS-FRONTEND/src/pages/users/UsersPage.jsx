import { useCallback, useEffect, useState } from 'react'
import Alert from '../../components/common/Alert'
import Badge from '../../components/common/Badge'
import ConfirmDialog from '../../components/common/ConfirmDialog'
import PageHeader from '../../components/common/PageHeader'
import Pagination from '../../components/common/Pagination'
import DataTable from '../../components/tables/DataTable'
import { useAuth } from '../../hooks/useAuth'
import { useDebounce } from '../../hooks/useDebounce'
import { useToast } from '../../hooks/useToast'
import { roleService } from '../../services/roleService'
import { userService } from '../../services/userService'
import { formatDateTime } from '../../utils/format'
import ResetPasswordModal from './ResetPasswordModal'
import UserFormModal from './UserFormModal'
import UserSessionsModal from './UserSessionsModal'

function statusBadge(u) {
  if (u.locked) return <Badge tone="warning">Locked</Badge>
  return u.status === 'ACTIVE' ? <Badge tone="success">Active</Badge> : <Badge tone="neutral">Inactive</Badge>
}

export default function UsersPage() {
  const { user: me, hasPermission } = useAuth()
  const toast = useToast()

  const [filters, setFilters] = useState({ q: '', role: '', status: '' })
  const [sort, setSort] = useState({ field: 'createdAt', dir: 'desc' })
  const [page, setPage] = useState(0)
  const [size, setSize] = useState(10)
  const debouncedQuery = useDebounce(filters.q)

  const [data, setData] = useState({ content: [], totalPages: 0, totalElements: 0 })
  const [roles, setRoles] = useState([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [reloadKey, setReloadKey] = useState(0)

  const [formUser, setFormUser] = useState(undefined) // undefined = closed, null = create
  const [resetUser, setResetUser] = useState(null)
  const [sessionsUser, setSessionsUser] = useState(null)
  const [confirm, setConfirm] = useState(null) // { user, action: 'deactivate' | 'activate' }
  const [busy, setBusy] = useState(false)

  const reload = useCallback(() => setReloadKey((k) => k + 1), [])

  useEffect(() => {
    if (hasPermission('ROLE_VIEW')) roleService.list().then(setRoles).catch(() => setRoles([]))
  }, [hasPermission])

  useEffect(() => {
    let cancelled = false
    setLoading(true)
    userService
      .search({ q: debouncedQuery, role: filters.role, status: filters.status, page, size, sort: `${sort.field},${sort.dir}` })
      .then((result) => { if (!cancelled) { setData(result); setError('') } })
      .catch((e) => { if (!cancelled) setError(e.message) })
      .finally(() => { if (!cancelled) setLoading(false) })
    return () => { cancelled = true }
  }, [debouncedQuery, filters.role, filters.status, page, size, sort, reloadKey])

  const setFilter = (name) => (event) => {
    setFilters((f) => ({ ...f, [name]: event.target.value }))
    setPage(0)
  }

  const onSort = (field) => {
    setSort((s) => (s.field === field ? { field, dir: s.dir === 'asc' ? 'desc' : 'asc' } : { field, dir: 'asc' }))
    setPage(0)
  }

  const unlock = async (u) => {
    try {
      await userService.unlock(u.id)
      toast.success(`${u.fullName} unlocked`)
      reload()
    } catch (e) {
      toast.error(e.message)
    }
  }

  const changeStatus = async () => {
    setBusy(true)
    try {
      await userService.changeStatus(confirm.user.id, confirm.action === 'deactivate' ? 'INACTIVE' : 'ACTIVE')
      toast.success(`${confirm.user.fullName} ${confirm.action === 'deactivate' ? 'deactivated' : 'activated'}`)
      setConfirm(null)
      reload()
    } catch (e) {
      toast.error(e.message)
      setConfirm(null)
    } finally {
      setBusy(false)
    }
  }

  const canManage = (u) => u.roleName !== 'SUPER_ADMIN' || me.role === 'SUPER_ADMIN'

  const columns = [
    { key: 'fullName', header: 'Name', sortField: 'fullName', render: (u) => <><strong>{u.fullName}</strong><br /><span className="muted">{u.email}</span></> },
    { key: 'role', header: 'Role', render: (u) => <Badge tone="info">{u.roleDisplayName}</Badge> },
    { key: 'status', header: 'Status', sortField: 'status', render: statusBadge },
    { key: 'lastLoginAt', header: 'Last sign-in', sortField: 'lastLoginAt', render: (u) => formatDateTime(u.lastLoginAt) },
    { key: 'createdAt', header: 'Created', sortField: 'createdAt', render: (u) => formatDateTime(u.createdAt) },
    {
      key: 'actions',
      header: 'Actions',
      render: (u) => (
        <div className="row-actions">
          {hasPermission('USER_UPDATE') && canManage(u) && <button type="button" className="btn btn-ghost btn-sm" onClick={() => setFormUser(u)}>Edit</button>}
          {hasPermission('USER_UNLOCK') && u.locked && canManage(u) && <button type="button" className="btn btn-ghost btn-sm" onClick={() => unlock(u)}>Unlock</button>}
          {hasPermission('USER_RESET_PASSWORD') && canManage(u) && <button type="button" className="btn btn-ghost btn-sm" onClick={() => setResetUser(u)}>Reset password</button>}
          {hasPermission('SESSION_VIEW_ALL') && <button type="button" className="btn btn-ghost btn-sm" onClick={() => setSessionsUser(u)}>Sessions</button>}
          {hasPermission('USER_STATUS') && canManage(u) && u.id !== me.id && (
            u.status === 'ACTIVE'
              ? <button type="button" className="btn btn-ghost btn-sm text-danger" onClick={() => setConfirm({ user: u, action: 'deactivate' })}>Deactivate</button>
              : <button type="button" className="btn btn-ghost btn-sm" onClick={() => setConfirm({ user: u, action: 'activate' })}>Activate</button>
          )}
        </div>
      ),
    },
  ]

  return (
    <>
      <PageHeader
        title="Users"
        subtitle="All accounts on the platform: VMS team, clients and vendors."
        actions={hasPermission('USER_CREATE') && <button type="button" className="btn btn-primary" onClick={() => setFormUser(null)}>+ Add team user</button>}
      />
      <Alert>{error}</Alert>
      <section className="card">
        <div className="toolbar">
          <input type="search" placeholder="Search name, email or phone…" value={filters.q} onChange={setFilter('q')} aria-label="Search users" />
          {roles.length > 0 && (
            <select value={filters.role} onChange={setFilter('role')} aria-label="Filter by role">
              <option value="">All roles</option>
              {roles.map((r) => <option key={r.id} value={r.name}>{r.displayName}</option>)}
            </select>
          )}
          <select value={filters.status} onChange={setFilter('status')} aria-label="Filter by status">
            <option value="">All statuses</option>
            <option value="ACTIVE">Active</option>
            <option value="INACTIVE">Inactive</option>
            <option value="LOCKED">Locked</option>
          </select>
        </div>
        <DataTable columns={columns} rows={data.content} loading={loading} sort={sort} onSort={onSort} emptyTitle="No users match your filters" />
        <Pagination page={page} size={size} totalPages={data.totalPages} totalElements={data.totalElements} onPageChange={setPage} onSizeChange={(s) => { setSize(s); setPage(0) }} />
      </section>

      {formUser !== undefined && (
        <UserFormModal
          user={formUser}
          roles={roles}
          canAssignSuperAdmin={me.role === 'SUPER_ADMIN'}
          onClose={() => setFormUser(undefined)}
          onSaved={() => { setFormUser(undefined); reload() }}
        />
      )}
      {resetUser && <ResetPasswordModal user={resetUser} onClose={() => setResetUser(null)} onDone={() => { setResetUser(null); reload() }} />}
      {sessionsUser && <UserSessionsModal user={sessionsUser} onClose={() => setSessionsUser(null)} />}
      {confirm && (
        <ConfirmDialog
          title={confirm.action === 'deactivate' ? 'Deactivate account?' : 'Activate account?'}
          message={confirm.action === 'deactivate'
            ? `${confirm.user.fullName} will be signed out of every device and will not be able to sign in.`
            : `${confirm.user.fullName} will be able to sign in again.`}
          confirmLabel={confirm.action === 'deactivate' ? 'Deactivate' : 'Activate'}
          danger={confirm.action === 'deactivate'}
          busy={busy}
          onConfirm={changeStatus}
          onCancel={() => setConfirm(null)}
        />
      )}
    </>
  )
}
