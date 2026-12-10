import { useState } from 'react'
import Alert from '../common/Alert'
import Badge from '../common/Badge'
import ConfirmDialog from '../common/ConfirmDialog'
import DataTable from '../tables/DataTable'
import ContactFormModal from './ContactFormModal'
import { useLoader } from '../../hooks/useLoader'
import { useToast } from '../../hooks/useToast'
import { CONTACT_TYPES } from '../../utils/constants'

export default function ClientContactsPanel({ scope, canEdit }) {
  const toast = useToast()
  const { data, loading, error, reload } = useLoader(() => scope.contacts.list(), [scope])
  const [form, setForm] = useState(undefined) // undefined closed, null create
  const [deleting, setDeleting] = useState(null)
  const [busy, setBusy] = useState(false)

  const remove = async () => {
    setBusy(true)
    try {
      await scope.contacts.remove(deleting.id)
      toast.success('Contact deleted')
      setDeleting(null)
      reload()
    } catch (e) {
      toast.error(e.message)
      setDeleting(null)
    } finally {
      setBusy(false)
    }
  }

  const columns = [
    { key: 'name', header: 'Contact', render: (c) => <><strong>{c.name}</strong> {c.primaryContact && <Badge tone="success">Primary</Badge>}<br /><span className="muted">{c.designation}</span></> },
    { key: 'contactType', header: 'Type', render: (c) => CONTACT_TYPES[c.contactType] || c.contactType },
    { key: 'email', header: 'Email' },
    { key: 'phone', header: 'Phone' },
    ...(canEdit ? [{
      key: 'actions',
      header: 'Actions',
      render: (c) => (
        <div className="row-actions">
          <button type="button" className="btn btn-ghost btn-sm" onClick={() => setForm(c)}>Edit</button>
          {!c.primaryContact && <button type="button" className="btn btn-ghost btn-sm text-danger" onClick={() => setDeleting(c)}>Delete</button>}
        </div>
      ),
    }] : []),
  ]

  return (
    <>
      <div className="card-head">
        <p className="muted">People at the company the VMS team can contact.</p>
        {canEdit && <button type="button" className="btn btn-primary btn-sm" onClick={() => setForm(null)}>+ Add contact</button>}
      </div>
      <Alert>{error}</Alert>
      <DataTable columns={columns} rows={data || []} loading={loading} emptyTitle="No contacts yet" />
      {form !== undefined && <ContactFormModal contact={form} scope={scope} onClose={() => setForm(undefined)} onSaved={() => { setForm(undefined); reload() }} />}
      {deleting && <ConfirmDialog title="Delete contact?" message={`${deleting.name} will be removed from the contacts.`} confirmLabel="Delete" danger busy={busy} onConfirm={remove} onCancel={() => setDeleting(null)} />}
    </>
  )
}
