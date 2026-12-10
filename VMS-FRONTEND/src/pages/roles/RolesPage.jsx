import { useCallback, useEffect, useState } from 'react'
import Alert from '../../components/common/Alert'
import Badge from '../../components/common/Badge'
import ConfirmDialog from '../../components/common/ConfirmDialog'
import PageHeader from '../../components/common/PageHeader'
import DataTable from '../../components/tables/DataTable'
import { useAuth } from '../../hooks/useAuth'
import { useToast } from '../../hooks/useToast'
import { roleService } from '../../services/roleService'
import RoleFormModal from './RoleFormModal'
import RolePermissionsModal from './RolePermissionsModal'

export default function RolesPage() {
  const { hasPermission } = useAuth()
  const toast = useToast()
  const [roles, setRoles] = useState([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [formRole, setFormRole] = useState(undefined) // undefined closed, null create
  const [permRole, setPermRole] = useState(null)
  const [deleteRole, setDeleteRole] = useState(null)
  const [busy, setBusy] = useState(false)

  const load = useCallback(async () => {
    setLoading(true)
    try {
      setRoles(await roleService.list())
      setError('')
    } catch (e) {
      setError(e.message)
    } finally {
      setLoading(false)
    }
  }, [])

  useEffect(() => { load() }, [load])

  const remove = async () => {
    setBusy(true)
    try {
      toast.success(await roleService.remove(deleteRole.id))
      setDeleteRole(null)
      load()
    } catch (e) {
      toast.error(e.message)
      setDeleteRole(null)
    } finally {
      setBusy(false)
    }
  }

  const columns = [
    { key: 'name', header: 'Role', render: (r) => <><strong>{r.displayName}</strong><br /><span className="muted">{r.name}</span></> },
    { key: 'description', header: 'Description' },
    { key: 'type', header: 'Type', render: (r) => <Badge tone={r.systemRole ? 'info' : 'neutral'}>{r.systemRole ? 'System' : 'Custom'}</Badge> },
    { key: 'permissions', header: 'Permissions', render: (r) => (r.name === 'SUPER_ADMIN' ? 'All' : r.permissions.length) },
    {
      key: 'actions',
      header: 'Actions',
      render: (r) => (
        <div className="row-actions">
          <button type="button" className="btn btn-ghost btn-sm" onClick={() => setPermRole(r)}>
            {hasPermission('ROLE_PERMISSION_ASSIGN') && r.name !== 'SUPER_ADMIN' ? 'Edit permissions' : 'View permissions'}
          </button>
          {hasPermission('ROLE_MANAGE') && <button type="button" className="btn btn-ghost btn-sm" onClick={() => setFormRole(r)}>Edit</button>}
          {hasPermission('ROLE_MANAGE') && !r.systemRole && <button type="button" className="btn btn-ghost btn-sm text-danger" onClick={() => setDeleteRole(r)}>Delete</button>}
        </div>
      ),
    },
  ]

  return (
    <>
      <PageHeader
        title="Roles"
        subtitle="Define roles and map permissions to them (role-based access control)."
        actions={hasPermission('ROLE_MANAGE') && <button type="button" className="btn btn-primary" onClick={() => setFormRole(null)}>+ Create role</button>}
      />
      <Alert>{error}</Alert>
      <section className="card">
        <DataTable columns={columns} rows={roles} loading={loading} emptyTitle="No roles found" />
      </section>

      {formRole !== undefined && <RoleFormModal role={formRole} onClose={() => setFormRole(undefined)} onSaved={() => { setFormRole(undefined); load() }} />}
      {permRole && (
        <RolePermissionsModal
          role={permRole}
          canEdit={hasPermission('ROLE_PERMISSION_ASSIGN')}
          onClose={() => setPermRole(null)}
          onSaved={() => { setPermRole(null); load() }}
        />
      )}
      {deleteRole && (
        <ConfirmDialog
          title="Delete role?"
          message={`Role ${deleteRole.name} will be permanently deleted. Roles assigned to users cannot be deleted.`}
          confirmLabel="Delete"
          danger
          busy={busy}
          onConfirm={remove}
          onCancel={() => setDeleteRole(null)}
        />
      )}
    </>
  )
}
