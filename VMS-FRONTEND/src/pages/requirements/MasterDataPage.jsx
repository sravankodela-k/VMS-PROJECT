import { useState } from 'react'
import Alert from '../../components/common/Alert'
import Badge from '../../components/common/Badge'
import ConfirmDialog from '../../components/common/ConfirmDialog'
import Modal from '../../components/common/Modal'
import PageHeader from '../../components/common/PageHeader'
import { CheckboxField, SelectField, TextField } from '../../components/forms/FormField'
import DataTable from '../../components/tables/DataTable'
import { useLoader } from '../../hooks/useLoader'
import { useToast } from '../../hooks/useToast'
import { masterDataService } from '../../services/masterDataService'
import { MASTER_CATEGORIES } from '../../utils/constants'

const EMPTY = { category: 'SKILL', code: '', label: '', description: '', sortOrder: '0', active: true }

export default function MasterDataPage() {
    const toast = useToast()
    const [category, setCategory] = useState('')
    const { data, loading, error, reload } = useLoader(() => masterDataService.list(category, true), [category])
    const [editing, setEditing] = useState(null) // null | { id?, ... }
    const [deleting, setDeleting] = useState(null)
    const [form, setForm] = useState(EMPTY)
    const [busy, setBusy] = useState(false)
    const [formError, setFormError] = useState('')

    const openCreate = () => {
        setForm({ ...EMPTY, category: category || 'SKILL' })
        setFormError('')
        setEditing({})
    }

    const openEdit = (item) => {
        setForm({
            category: item.category,
            code: item.code,
            label: item.label,
            description: item.description || '',
            sortOrder: String(item.sortOrder ?? 0),
            active: item.active,
        })
        setFormError('')
        setEditing(item)
    }

    const save = async (e) => {
        e.preventDefault()
        if (!form.code.trim() || !form.label.trim()) {
            setFormError('Code and label are required.')
            return
        }
        setBusy(true)
        setFormError('')
        try {
            const payload = {
                category: form.category,
                code: form.code.trim(),
                label: form.label.trim(),
                description: form.description.trim() || null,
                sortOrder: Number(form.sortOrder) || 0,
                active: form.active,
            }
            if (editing.id) {
                await masterDataService.update(editing.id, payload)
                toast.success('Master value updated')
            } else {
                await masterDataService.create(payload)
                toast.success('Master value added')
            }
            setEditing(null)
            reload()
        } catch (err) {
            setFormError(err.message)
        } finally {
            setBusy(false)
        }
    }

    const remove = async () => {
        setBusy(true)
        try {
            await masterDataService.remove(deleting.id)
            toast.success('Master value deleted')
            setDeleting(null)
            reload()
        } catch (err) {
            toast.error(err.message)
            setDeleting(null)
        } finally {
            setBusy(false)
        }
    }

    const columns = [
        { key: 'category', header: 'Category', render: (m) => <Badge tone="info">{m.category}</Badge> },
        { key: 'code', header: 'Code', render: (m) => <code>{m.code}</code> },
        { key: 'label', header: 'Label', render: (m) => <strong>{m.label}</strong> },
        { key: 'description', header: 'Description', render: (m) => m.description || '—' },
        { key: 'status', header: 'Status', render: (m) => <Badge tone={m.active ? 'success' : 'neutral'}>{m.active ? 'Active' : 'Inactive'}</Badge> },
        {
            key: 'actions',
            header: '',
            render: (m) => (
                <div className="row-actions">
                    <button type="button" className="btn btn-ghost btn-sm" onClick={() => openEdit(m)}>
                        Edit
                    </button>
                    <button type="button" className="btn btn-ghost btn-sm text-danger" onClick={() => setDeleting(m)}>
                        Delete
                    </button>
                </div>
            ),
        },
    ]

    return (
        <>
            <PageHeader
                title="Master data"
                subtitle="Manage configurable skills, locations, work modes, employment types, education and notice periods."
                actions={
                    <button type="button" className="btn btn-primary" onClick={openCreate}>
                        Add master value
                    </button>
                }
            />

            <Alert>{error}</Alert>

            <section className="card">
                <div className="toolbar">
                    <select value={category} onChange={(e) => setCategory(e.target.value)} aria-label="Filter by category">
                        <option value="">All categories</option>
                        {MASTER_CATEGORIES.map(([v, lbl]) => (
                            <option key={v} value={v}>
                                {lbl}
                            </option>
                        ))}
                    </select>
                </div>

                <DataTable columns={columns} rows={data || []} loading={loading} emptyTitle="No master values found" />
            </section>

            {editing && (
                <Modal title={editing.id ? 'Edit master value' : 'Add master value'} onClose={() => !busy && setEditing(null)}>
                    <Alert>{formError}</Alert>
                    <form onSubmit={save}>
                        <SelectField label="Category" value={form.category} onChange={(e) => setForm((f) => ({ ...f, category: e.target.value }))}>
                            {MASTER_CATEGORIES.map(([v, lbl]) => (
                                <option key={v} value={v}>
                                    {lbl}
                                </option>
                            ))}
                        </SelectField>
                        <TextField label="Code" required value={form.code} onChange={(e) => setForm((f) => ({ ...f, code: e.target.value }))} placeholder="e.g. GOLANG" />
                        <TextField label="Label" required value={form.label} onChange={(e) => setForm((f) => ({ ...f, label: e.target.value }))} placeholder="e.g. Go (Golang)" />
                        <TextField label="Description" value={form.description} onChange={(e) => setForm((f) => ({ ...f, description: e.target.value }))} />
                        <TextField label="Sort order" type="number" value={form.sortOrder} onChange={(e) => setForm((f) => ({ ...f, sortOrder: e.target.value }))} />
                        <CheckboxField label="Active" checked={form.active} onChange={(e) => setForm((f) => ({ ...f, active: e.target.checked }))} />
                        <div className="row-actions" style={{ justifyContent: 'flex-end', marginTop: 12 }}>
                            <button type="button" className="btn btn-ghost" disabled={busy} onClick={() => setEditing(null)}>
                                Cancel
                            </button>
                            <button type="submit" className="btn btn-primary" disabled={busy}>
                                {busy ? 'Saving…' : 'Save'}
                            </button>
                        </div>
                    </form>
                </Modal>
            )}

            {deleting && (
                <ConfirmDialog
                    title="Delete master value?"
                    message={`Remove "${deleting.label}" (${deleting.category})?`}
                    confirmLabel="Delete"
                    danger
                    busy={busy}
                    onConfirm={remove}
                    onCancel={() => setDeleting(null)}
                />
            )}
        </>
    )
}