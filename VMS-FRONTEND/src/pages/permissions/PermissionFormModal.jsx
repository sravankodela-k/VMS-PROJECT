import { useState } from 'react'
import Alert from '../../components/common/Alert'
import Modal from '../../components/common/Modal'
import { TextField } from '../../components/forms/FormField'
import { useToast } from '../../hooks/useToast'
import { permissionService } from '../../services/permissionService'

const CODE_RE = /^[A-Z][A-Z0-9_]{2,99}$/

export default function PermissionFormModal({ permission, onClose, onSaved }) {
  const toast = useToast()
  const editing = Boolean(permission)
  const [form, setForm] = useState({ code: permission?.code || '', module: permission?.module || '', description: permission?.description || '' })
  const [errors, setErrors] = useState({})
  const [serverError, setServerError] = useState('')
  const [busy, setBusy] = useState(false)

  const update = (name) => (event) => {
    const value = ['code', 'module'].includes(name) ? event.target.value.toUpperCase() : event.target.value
    setForm((f) => ({ ...f, [name]: value }))
    setErrors((e) => ({ ...e, [name]: undefined }))
  }

  const submit = async (event) => {
    event.preventDefault()
    const next = {}
    if (!editing && !CODE_RE.test(form.code)) next.code = 'Use 3-100 capital letters, digits or underscores, starting with a letter'
    if (!form.module.trim()) next.module = 'Module is required'
    setErrors(next)
    if (Object.keys(next).length) return

    setBusy(true)
    setServerError('')
    try {
      if (editing) {
        await permissionService.update(permission.id, { description: form.description.trim(), module: form.module.trim() })
        toast.success('Permission updated')
      } else {
        await permissionService.create({ code: form.code, description: form.description.trim(), module: form.module.trim() })
        toast.success('Permission created')
      }
      onSaved()
    } catch (e) {
      setServerError(e.message)
      setErrors(e.errors || {})
    } finally {
      setBusy(false)
    }
  }

  return (
    <Modal
      title={editing ? `Edit ${permission.code}` : 'Create permission'}
      onClose={onClose}
      footer={
        <>
          <button type="button" className="btn btn-ghost" onClick={onClose} disabled={busy}>Cancel</button>
          <button type="submit" form="perm-form" className="btn btn-primary" disabled={busy}>{busy ? 'Saving…' : 'Save'}</button>
        </>
      }
    >
      <form id="perm-form" onSubmit={submit} noValidate>
        <Alert>{serverError}</Alert>
        <TextField label="Permission code" value={form.code} onChange={update('code')} error={errors.code} disabled={editing} hint="Used in the code as an authority, e.g. REQUIREMENT_APPROVE. Cannot be changed later." required />
        <TextField label="Module" value={form.module} onChange={update('module')} error={errors.module} hint="Groups permissions on the mapping screen, e.g. AUTH, CLIENT, VENDOR." required />
        <TextField label="Description" value={form.description} onChange={update('description')} error={errors.description} />
      </form>
    </Modal>
  )
}
