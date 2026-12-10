import { useState } from 'react'
import Alert from '../../components/common/Alert'
import Modal from '../../components/common/Modal'
import { TextField } from '../../components/forms/FormField'
import { useToast } from '../../hooks/useToast'
import { roleService } from '../../services/roleService'

const NAME_RE = /^[A-Z][A-Z0-9_]{2,49}$/

export default function RoleFormModal({ role, onClose, onSaved }) {
  const toast = useToast()
  const editing = Boolean(role)
  const [form, setForm] = useState({ name: role?.name || '', displayName: role?.displayName || '', description: role?.description || '' })
  const [errors, setErrors] = useState({})
  const [serverError, setServerError] = useState('')
  const [busy, setBusy] = useState(false)

  const update = (name) => (event) => {
    setForm((f) => ({ ...f, [name]: name === 'name' ? event.target.value.toUpperCase() : event.target.value }))
    setErrors((e) => ({ ...e, [name]: undefined }))
  }

  const submit = async (event) => {
    event.preventDefault()
    const next = {}
    if (!editing && !NAME_RE.test(form.name)) next.name = 'Use 3-50 capital letters, digits or underscores, starting with a letter'
    if (!form.displayName.trim()) next.displayName = 'Display name is required'
    setErrors(next)
    if (Object.keys(next).length) return

    setBusy(true)
    setServerError('')
    try {
      if (editing) {
        await roleService.update(role.id, { displayName: form.displayName.trim(), description: form.description.trim() })
        toast.success('Role updated')
      } else {
        await roleService.create({ name: form.name, displayName: form.displayName.trim(), description: form.description.trim() })
        toast.success('Role created. Assign permissions to it next.')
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
      title={editing ? `Edit role ${role.name}` : 'Create role'}
      onClose={onClose}
      footer={
        <>
          <button type="button" className="btn btn-ghost" onClick={onClose} disabled={busy}>Cancel</button>
          <button type="submit" form="role-form" className="btn btn-primary" disabled={busy}>{busy ? 'Saving…' : 'Save'}</button>
        </>
      }
    >
      <form id="role-form" onSubmit={submit} noValidate>
        <Alert>{serverError}</Alert>
        <TextField label="Role name" value={form.name} onChange={update('name')} error={errors.name} disabled={editing} hint="Stored in capitals, e.g. HR_REVIEWER. Cannot be changed later." required />
        <TextField label="Display name" value={form.displayName} onChange={update('displayName')} error={errors.displayName} required />
        <TextField label="Description" value={form.description} onChange={update('description')} error={errors.description} />
      </form>
    </Modal>
  )
}
