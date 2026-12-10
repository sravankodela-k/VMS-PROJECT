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
import { permissionService } from '../../services/permissionService'
import PermissionFormModal from './PermissionFormModal'

export default function PermissionsPage() {
  const { hasPermission } = useAuth()
  const toast = useToast()
  const [q, setQ] = useState('')
  const debounced = useDebounce(q)
  const [sort, setSort] = useState({ field: 'module', dir: 'asc' })
  const [page, setPage] = useState(0)
  const [size, setSize] = useState(10)
  const [data, setData] = useState({ content: [], totalPages: 0, totalElements: 0 })
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [reloadKey, setReloadKey] = useState(0)
  const [formPerm, setFormPerm] = useState(undefined)
  const [deletePerm, setDeletePerm] = useState(null)
  const [busy, setBusy] = useState(false)

  const reload = useCallback(() => setReloadKey((k) => k + 1), [])

  useEffect(() => {
    let cancelled = false
    setLoading(true)
    permissionService
      .search({ q: debounced, page, size, sort: `${sort.field},${sort.dir}` })
      .then((result) => { if (!cancelled) { setData(result); setError('') } })
      .catch((e) => { if (!cancelled) setError(e.message) })
      .finally(() => { if (!cancelled) setLoading(false) })
    return () => { cancelled = true }
  }, [debounced, page, size, sort, reloadKey])

  const onSort = (field) => {
    setSort((s) => (s.field === field ? { field, dir: s.dir === 'asc' ? 'desc' : 'asc' } : { field, dir: 'asc' }))
    setPage(0)
  }

  const remove = async () => {
    setBusy(true)
    try {
      toast.success(await permissionService.remove(deletePerm.id))
      setDeletePerm(null)
      reload()
    } catch (e) {
      toast.error(e.message)
      setDeletePerm(null)
    } finally {
      setBusy(false)
    }
  }

  const columns = [
    { key: 'code', header: 'Code', sortField: 'code', render: (p) => <strong>{p.code}</strong> },
    { key: 'module', header: 'Module', sortField: 'module', render: (p) => <Badge tone="info">{p.module}</Badge> },
    { key: 'description', header: 'Description' },
    {
      key: 'actions',
      header: 'Actions',
      render: (p) => hasPermission('PERMISSION_MANAGE') && (
        <div className="row-actions">
          <button type="button" className="btn btn-ghost btn-sm" onClick={() => setFormPerm(p)}>Edit</button>
          <button type="button" className="btn btn-ghost btn-sm text-danger" onClick={() => setDeletePerm(p)}>Delete</button>
        </div>
      ),
    },
  ]

  return (
    <>
      <PageHeader
        title="Permissions"
        subtitle="The individual actions that roles can be granted."
        actions={hasPermission('PERMISSION_MANAGE') && <button type="button" className="btn btn-primary" onClick={() => setFormPerm(null)}>+ Create permission</button>}
      />
      <Alert>{error}</Alert>
      <section className="card">
        <div className="toolbar">
          <input type="search" placeholder="Search code, module or description…" value={q} onChange={(e) => { setQ(e.target.value); setPage(0) }} aria-label="Search permissions" />
        </div>
        <DataTable columns={columns} rows={data.content} loading={loading} sort={sort} onSort={onSort} emptyTitle="No permissions found" />
        <Pagination page={page} size={size} totalPages={data.totalPages} totalElements={data.totalElements} onPageChange={setPage} onSizeChange={(s) => { setSize(s); setPage(0) }} />
      </section>

      {formPerm !== undefined && <PermissionFormModal permission={formPerm} onClose={() => setFormPerm(undefined)} onSaved={() => { setFormPerm(undefined); reload() }} />}
      {deletePerm && (
        <ConfirmDialog
          title="Delete permission?"
          message={`${deletePerm.code} will be removed from every role it is assigned to. Permissions used by the application cannot be deleted.`}
          confirmLabel="Delete"
          danger
          busy={busy}
          onConfirm={remove}
          onCancel={() => setDeletePerm(null)}
        />
      )}
    </>
  )
}
