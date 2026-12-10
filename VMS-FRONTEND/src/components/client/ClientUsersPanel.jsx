import { useState } from 'react'
import Alert from '../common/Alert'
import Badge from '../common/Badge'
import ConfirmDialog from '../common/ConfirmDialog'
import Modal from '../common/Modal'
import DataTable from '../tables/DataTable'
import { CheckboxField, PasswordField, TextField } from '../forms/FormField'
import PasswordStrength from '../forms/PasswordStrength'
import { useLoader } from '../../hooks/useLoader'
import { useToast } from '../../hooks/useToast'
import { formatDateTime } from '../../utils/format'
import { EMAIL_RE, generatePassword, PASSWORD_MESSAGE, PASSWORD_RE, PHONE_RE } from '../../utils/validators'

function UserFormModal({ user, scope, onClose, onSaved }) {
  const toast = useToast()
  const editing = Boolean(user)
  const [form, setForm] = useState({ fullName: user?.fullName || '', email: user?.email || '', phone: user?.phone || '', password: '', clientAdmin: user?.clientAdmin || false })
  const [errors, setErrors] = useState({})
  const [serverError, setServerError] = useState('')
  const [busy, setBusy] = useState(false)

  const update = (name) => (event) => {
    const value = event.target.type === 'checkbox' ? event.target.checked : event.target.value
    setForm((f) => ({ ...f, [name]: value }))
    setErrors((e) => ({ ...e, [name]: undefined }))
  }

  const submit = async (event) => {
    event.preventDefault()
    const next = {}
    if (!form.fullName.trim()) next.fullName = 'Full name is required'
    if (!PHONE_RE.test(form.phone.trim())) next.phone = 'Enter a valid phone number'
    if (!editing) {
      if (!EMAIL_RE.test(form.email.trim())) next.email = 'Enter a valid email address'
      if (!PASSWORD_RE.test(form.password)) next.password = PASSWORD_MESSAGE
    }
    setErrors(next)
    if (Object.keys(next).length) return

    setBusy(true)
    setServerError('')
    try {
      if (editing) {
        await scope.users.update(user.id, { fullName: form.fullName.trim(), phone: form.phone.trim(), clientAdmin: form.clientAdmin })
        toast.success('User updated')
      } else {
        await scope.users.create({ fullName: form.fullName.trim(), email: form.email.trim(), phone: form.phone.trim(), password: form.password, clientAdmin: form.clientAdmin })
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
      title={editing ? `Edit ${user.fullName}` : 'Add company user'}
      onClose={onClose}
      footer={
        <>
          <button type="button" className="btn btn-ghost" onClick={onClose} disabled={busy}>Cancel</button>
          <button type="submit" form="company-user-form" className="btn btn-primary" disabled={busy}>{busy ? 'Saving…' : 'Save user'}</button>
        </>
      }
    >
      <form id="company-user-form" onSubmit={submit} noValidate>
        <Alert>{serverError}</Alert>
        <TextField label="Full name" value={form.fullName} onChange={update('fullName')} error={errors.fullName} required />
        <TextField label="Email" type="email" value={form.email} onChange={update('email')} error={errors.email} disabled={editing} required />
        <TextField label="Phone" value={form.phone} onChange={update('phone')} error={errors.phone} />
        {!editing && (
          <>
            <PasswordField label="Initial password" autoComplete="new-password" value={form.password} onChange={update('password')} error={errors.password} hint="The user must change it at first sign-in." required />
            <PasswordStrength password={form.password} />
          </>
        )}
        <CheckboxField label="Company administrator" checked={form.clientAdmin} onChange={update('clientAdmin')} hint="Administrators manage the company profile, documents, billing and users. Other users can view and take part in hiring." />
      </form>
    </Modal>
  )
}

function ResetModal({ user, scope, onClose, onDone }) {
  const toast = useToast()
  const [password, setPassword] = useState(() => generatePassword())
  const [error, setError] = useState('')
  const [serverError, setServerError] = useState('')
  const [busy, setBusy] = useState(false)

  const submit = async (event) => {
    event.preventDefault()
    if (!PASSWORD_RE.test(password)) { setError(PASSWORD_MESSAGE); return }
    setBusy(true)
    setServerError('')
    try {
      toast.success(await scope.users.resetPassword(user.id, password))
      onDone()
    } catch (e) {
      setServerError(e.message)
    } finally {
      setBusy(false)
    }
  }

  return (
    <Modal
      title={`Reset password for ${user.fullName}`}
      onClose={onClose}
      footer={
        <>
          <button type="button" className="btn btn-ghost" onClick={onClose} disabled={busy}>Cancel</button>
          <button type="submit" form="company-reset-form" className="btn btn-primary" disabled={busy}>{busy ? 'Saving…' : 'Set temporary password'}</button>
        </>
      }
    >
      <form id="company-reset-form" onSubmit={submit} noValidate>
        <Alert>{serverError}</Alert>
        <p className="muted">The user is signed out everywhere and must choose a new password at next sign-in.</p>
        <TextField label="Temporary password" value={password} onChange={(e) => { setPassword(e.target.value); setError('') }} error={error} required />
        <button type="button" className="btn btn-ghost btn-sm" onClick={() => setPassword(generatePassword())}>Generate another</button>
      </form>
    </Modal>
  )
}

/** Client user management: add, edit, activate / deactivate and reset passwords of the company's users. */
export default function ClientUsersPanel({ scope, canManage, currentUserId }) {
  const toast = useToast()
  const { data, loading, error, reload } = useLoader(() => scope.users.list(), [scope])
  const [form, setForm] = useState(undefined)
  const [reset, setReset] = useState(null)
  const [confirm, setConfirm] = useState(null)
  const [busy, setBusy] = useState(false)

  const changeStatus = async () => {
    setBusy(true)
    try {
      await scope.users.changeStatus(confirm.user.id, confirm.action === 'deactivate' ? 'INACTIVE' : 'ACTIVE')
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

  const columns = [
    { key: 'fullName', header: 'User', render: (u) => <><strong>{u.fullName}</strong><br /><span className="muted">{u.email}</span></> },
    { key: 'role', header: 'Access', render: (u) => <Badge tone={u.clientAdmin ? 'info' : 'neutral'}>{u.clientAdmin ? 'Administrator' : 'User'}</Badge> },
    { key: 'status', header: 'Status', render: (u) => u.locked ? <Badge tone="warning">Locked</Badge> : <Badge tone={u.status === 'ACTIVE' ? 'success' : 'neutral'}>{u.status === 'ACTIVE' ? 'Active' : 'Inactive'}</Badge> },
    { key: 'lastLoginAt', header: 'Last sign-in', render: (u) => formatDateTime(u.lastLoginAt) },
    ...(canManage ? [{
      key: 'actions',
      header: 'Actions',
      render: (u) => (
        <div className="row-actions">
          <button type="button" className="btn btn-ghost btn-sm" onClick={() => setForm(u)}>Edit</button>
          {u.id !== currentUserId && <button type="button" className="btn btn-ghost btn-sm" onClick={() => setReset(u)}>Reset password</button>}
          {u.id !== currentUserId && (u.status === 'ACTIVE'
            ? <button type="button" className="btn btn-ghost btn-sm text-danger" onClick={() => setConfirm({ user: u, action: 'deactivate' })}>Deactivate</button>
            : <button type="button" className="btn btn-ghost btn-sm" onClick={() => setConfirm({ user: u, action: 'activate' })}>Activate</button>)}
        </div>
      ),
    }] : []),
  ]

  return (
    <>
      <div className="card-head">
        <p className="muted">Everyone at the company who signs in: administrators, hiring managers and interviewers.</p>
        {canManage && <button type="button" className="btn btn-primary btn-sm" onClick={() => setForm(null)}>+ Add user</button>}
      </div>
      <Alert>{error}</Alert>
      <DataTable columns={columns} rows={data || []} loading={loading} emptyTitle="No users" />
      {form !== undefined && <UserFormModal user={form} scope={scope} onClose={() => setForm(undefined)} onSaved={() => { setForm(undefined); reload() }} />}
      {reset && <ResetModal user={reset} scope={scope} onClose={() => setReset(null)} onDone={() => { setReset(null); reload() }} />}
      {confirm && (
        <ConfirmDialog
          title={confirm.action === 'deactivate' ? 'Deactivate user?' : 'Activate user?'}
          message={confirm.action === 'deactivate' ? `${confirm.user.fullName} will be signed out and cannot sign in.` : `${confirm.user.fullName} will be able to sign in again.`}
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
