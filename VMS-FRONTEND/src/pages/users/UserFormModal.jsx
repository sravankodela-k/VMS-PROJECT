import { useState } from 'react'
import Alert from '../../components/common/Alert'
import Modal from '../../components/common/Modal'
import { PasswordField, SelectField, TextField } from '../../components/forms/FormField'
import PasswordStrength from '../../components/forms/PasswordStrength'
import { useToast } from '../../hooks/useToast'
import { userService } from '../../services/userService'
import { INTERNAL_ROLES } from '../../utils/constants'
import { EMAIL_RE, PASSWORD_MESSAGE, PASSWORD_RE, PHONE_RE } from '../../utils/validators'

/** Create (user = null) or edit an existing user. */
export default function UserFormModal({ user, roles, canAssignSuperAdmin, onClose, onSaved }) {
  const toast = useToast()
  const editing = Boolean(user)
  const internalOnly = !editing || INTERNAL_ROLES.includes(user.roleName)
  const selectableRoles = roles.filter((r) => INTERNAL_ROLES.includes(r.name) && (canAssignSuperAdmin || r.name !== 'SUPER_ADMIN'))

  const [form, setForm] = useState({
    email: user?.email || '',
    fullName: user?.fullName || '',
    phone: user?.phone || '',
    roleId: user?.roleId || selectableRoles.find((r) => r.name === 'ADMIN')?.id || '',
    password: '',
  })
  const [errors, setErrors] = useState({})
  const [serverError, setServerError] = useState('')
  const [busy, setBusy] = useState(false)

  const update = (name) => (event) => {
    setForm((f) => ({ ...f, [name]: event.target.value }))
    setErrors((e) => ({ ...e, [name]: undefined }))
  }

  const submit = async (event) => {
    event.preventDefault()
    const next = {}
    if (!form.fullName.trim()) next.fullName = 'Full name is required'
    if (!PHONE_RE.test(form.phone.trim())) next.phone = 'Enter a valid phone number'
    if (!editing) {
      if (!EMAIL_RE.test(form.email.trim())) next.email = 'Enter a valid email address'
      if (!form.roleId) next.roleId = 'Role is required'
      if (!PASSWORD_RE.test(form.password)) next.password = PASSWORD_MESSAGE
    }
    setErrors(next)
    if (Object.keys(next).length) return

    setBusy(true)
    setServerError('')
    try {
      if (editing) {
        await userService.update(user.id, {
          fullName: form.fullName.trim(),
          phone: form.phone.trim(),
          roleId: internalOnly ? Number(form.roleId) : undefined,
        })
        toast.success('User updated')
      } else {
        await userService.create({
          email: form.email.trim(),
          fullName: form.fullName.trim(),
          phone: form.phone.trim(),
          roleId: Number(form.roleId),
          password: form.password,
        })
        toast.success('User created. They must change the password at first sign-in.')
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
      title={editing ? `Edit ${user.fullName}` : 'Add VMS team user'}
      onClose={onClose}
      footer={
        <>
          <button type="button" className="btn btn-ghost" onClick={onClose} disabled={busy}>Cancel</button>
          <button type="submit" form="user-form" className="btn btn-primary" disabled={busy}>{busy ? 'Saving…' : editing ? 'Save changes' : 'Create user'}</button>
        </>
      }
    >
      <form id="user-form" onSubmit={submit} noValidate>
        <Alert>{serverError}</Alert>
        {!editing && <p className="muted">Creates a Super Admin or Admin. Client and Vendor users are created through client/vendor registration.</p>}
        <TextField label="Full name" value={form.fullName} onChange={update('fullName')} error={errors.fullName} required />
        <TextField label="Email" type="email" value={form.email} onChange={update('email')} error={errors.email} disabled={editing} required />
        <TextField label="Phone" value={form.phone} onChange={update('phone')} error={errors.phone} />
        {internalOnly ? (
          <SelectField label="Role" value={form.roleId} onChange={update('roleId')} error={errors.roleId} required>
            <option value="">Select a role…</option>
            {selectableRoles.map((r) => <option key={r.id} value={r.id}>{r.displayName}</option>)}
          </SelectField>
        ) : (
          <TextField label="Role" value={user.roleDisplayName} disabled hint="Client and Vendor roles are fixed." />
        )}
        {!editing && (
          <>
            <PasswordField label="Initial password" autoComplete="new-password" value={form.password} onChange={update('password')} error={errors.password} hint="The user will be forced to change it at first sign-in." required />
            <PasswordStrength password={form.password} />
          </>
        )}
      </form>
    </Modal>
  )
}
