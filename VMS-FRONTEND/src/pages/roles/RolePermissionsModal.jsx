import { useEffect, useMemo, useState } from 'react'
import Alert from '../../components/common/Alert'
import Modal from '../../components/common/Modal'
import Spinner from '../../components/common/Spinner'
import { useToast } from '../../hooks/useToast'
import { permissionService } from '../../services/permissionService'
import { roleService } from '../../services/roleService'

/** Role-to-permission mapping. Read-only for SUPER_ADMIN (always holds everything) or without ROLE_PERMISSION_ASSIGN. */
export default function RolePermissionsModal({ role, canEdit, onClose, onSaved }) {
  const toast = useToast()
  const locked = role.name === 'SUPER_ADMIN'
  const editable = canEdit && !locked
  const [permissions, setPermissions] = useState([])
  const [selected, setSelected] = useState(() => new Set(role.permissions.map((p) => p.id)))
  const [search, setSearch] = useState('')
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [busy, setBusy] = useState(false)

  useEffect(() => {
    permissionService.listAll().then(setPermissions).catch((e) => setError(e.message)).finally(() => setLoading(false))
  }, [])

  const groups = useMemo(() => {
    const term = search.trim().toLowerCase()
    const filtered = permissions.filter((p) => !term || p.code.toLowerCase().includes(term) || (p.description || '').toLowerCase().includes(term))
    return filtered.reduce((acc, p) => {
      ;(acc[p.module] = acc[p.module] || []).push(p)
      return acc
    }, {})
  }, [permissions, search])

  const isChecked = (id) => locked || selected.has(id)
  const toggle = (id) => setSelected((s) => {
    const n = new Set(s)
    if (n.has(id)) n.delete(id)
    else n.add(id)
    return n
  })
  const toggleGroup = (items, on) => setSelected((s) => { const n = new Set(s); items.forEach((p) => (on ? n.add(p.id) : n.delete(p.id))); return n })

  const save = async () => {
    setBusy(true)
    setError('')
    try {
      await roleService.assignPermissions(role.id, [...selected])
      toast.success(`Permissions updated for ${role.displayName}`)
      onSaved()
    } catch (e) {
      setError(e.message)
    } finally {
      setBusy(false)
    }
  }

  return (
    <Modal
      title={`Permissions · ${role.displayName}`}
      onClose={onClose}
      wide
      footer={
        <>
          <button type="button" className="btn btn-ghost" onClick={onClose} disabled={busy}>{editable ? 'Cancel' : 'Close'}</button>
          {editable && <button type="button" className="btn btn-primary" onClick={save} disabled={busy}>{busy ? 'Saving…' : `Save (${selected.size} selected)`}</button>}
        </>
      }
    >
      {locked && <Alert type="info">Super Admin always holds every permission. This cannot be changed.</Alert>}
      <Alert>{error}</Alert>
      <input type="search" className="full-input" placeholder="Filter permissions…" value={search} onChange={(e) => setSearch(e.target.value)} aria-label="Filter permissions" />
      {loading ? <Spinner /> : Object.keys(groups).length === 0 ? <p className="muted">No permissions match.</p> : (
        Object.entries(groups).map(([module, items]) => (
          <fieldset key={module} className="perm-group">
            <legend>
              {module}
              {editable && (
                <span className="legend-actions">
                  <button type="button" className="link-btn" onClick={() => toggleGroup(items, true)}>All</button> ·{' '}
                  <button type="button" className="link-btn" onClick={() => toggleGroup(items, false)}>None</button>
                </span>
              )}
            </legend>
            {items.map((p) => (
              <label key={p.id} className="perm-item">
                <input type="checkbox" checked={isChecked(p.id)} disabled={!editable} onChange={() => toggle(p.id)} />
                <span><strong>{p.code}</strong><br /><small className="muted">{p.description}</small></span>
              </label>
            ))}
          </fieldset>
        ))
      )}
    </Modal>
  )
}
