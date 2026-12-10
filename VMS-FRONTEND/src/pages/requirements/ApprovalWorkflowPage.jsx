import { useEffect, useState } from 'react'
import Alert from '../../components/common/Alert'
import PageHeader from '../../components/common/PageHeader'
import Spinner from '../../components/common/Spinner'
import { SelectField, TextField } from '../../components/forms/FormField'
import { useToast } from '../../hooks/useToast'
import { approvalLevelService } from '../../services/approvalLevelService'
import { clientScope, clientService } from '../../services/clientService'

export default function ApprovalWorkflowPage() {
    const toast = useToast()
    const [scopeClientId, setScopeClientId] = useState('')
    const [clients, setClients] = useState([])
    const [clientUsers, setClientUsers] = useState([])
    const [levels, setLevels] = useState([])
    const [loading, setLoading] = useState(true)
    const [saving, setSaving] = useState(false)
    const [error, setError] = useState('')

    useEffect(() => {
        clientService
            .search({ status: 'APPROVED', page: 0, size: 100 })
            .then((res) => setClients(res.content || []))
            .catch(() => setClients([]))
    }, [])

    useEffect(() => {
        let alive = true
        async function load() {
            setLoading(true)
            setError('')
            try {
                if (!scopeClientId) {
                    setClientUsers([])
                    const data = await approvalLevelService.listDefault()
                    if (alive) {
                        setLevels(
                            data.length
                                ? data.map((l) => ({
                                    levelOrder: l.levelOrder,
                                    levelName: l.levelName,
                                    approverType: l.approverType,
                                    approverUserId: '',
                                }))
                                : [{ levelOrder: 1, levelName: 'Super Admin Approval', approverType: 'SUPER_ADMIN', approverUserId: '' }],
                        )
                    }
                } else {
                    const [custom, users] = await Promise.all([
                        approvalLevelService.listForClient(scopeClientId),
                        clientScope(scopeClientId).users.list().catch(() => []),
                    ])
                    if (!alive) return
                    setClientUsers(users.filter((u) => u.status === 'ACTIVE'))
                    if (custom.length > 0) {
                        setLevels(
                            custom.map((l) => ({
                                levelOrder: l.levelOrder,
                                levelName: l.levelName,
                                approverType: l.approverType,
                                approverUserId: l.approverUserId ? String(l.approverUserId) : '',
                            })),
                        )
                    } else {
                        const eff = await approvalLevelService.effective(scopeClientId)
                        if (alive) {
                            setLevels(
                                eff.map((l) => ({
                                    levelOrder: l.levelOrder,
                                    levelName: l.levelName,
                                    approverType: l.approverType,
                                    approverUserId: l.approverUserId ? String(l.approverUserId) : '',
                                })),
                            )
                        }
                    }
                }
            } catch (e) {
                if (alive) setError(e.message)
            } finally {
                if (alive) setLoading(false)
            }
        }
        load()
        return () => {
            alive = false
        }
    }, [scopeClientId])

    const updateLevel = (idx, key, val) => {
        setLevels((list) => list.map((l, i) => (i === idx ? { ...l, [key]: val } : l)))
    }

    const addLevel = () => {
        setLevels((list) => [
            ...list,
            { levelOrder: list.length + 1, levelName: `Level ${list.length + 1} Approval`, approverType: 'SUPER_ADMIN', approverUserId: '' },
        ])
    }

    const removeLevel = (idx) => {
        setLevels((list) =>
            list
                .filter((_, i) => i !== idx)
                .map((item, i) => ({ ...item, levelOrder: i + 1 })),
        )
    }

    const save = async (e) => {
        e.preventDefault()
        setError('')
        setSaving(true)
        try {
            await approvalLevelService.saveWorkflow({
                clientId: scopeClientId ? Number(scopeClientId) : null,
                levels: levels.map((l, idx) => ({
                    levelOrder: idx + 1,
                    levelName: l.levelName,
                    approverType: l.approverType,
                    approverUserId: l.approverType === 'CLIENT_USER' && l.approverUserId ? Number(l.approverUserId) : null,
                })),
            })
            toast.success('Approval workflow saved')
        } catch (err) {
            setError(err.message)
        } finally {
            setSaving(false)
        }
    }

    const resetToDefault = async () => {
        if (!scopeClientId) return
        setSaving(true)
        try {
            await approvalLevelService.resetClient(scopeClientId)
            toast.success('Client workflow reset to platform default')
            setScopeClientId('')
        } catch (err) {
            setError(err.message)
        } finally {
            setSaving(false)
        }
    }

    return (
        <>
            <PageHeader
                title="Approval workflows"
                subtitle="Configure single-level or multi-level requirement approval sequences globally or per client."
            />

            <Alert>{error}</Alert>

            <section className="card">
                <div className="form-grid" style={{ alignItems: 'end' }}>
                    <SelectField label="Workflow scope" value={scopeClientId} onChange={(e) => setScopeClientId(e.target.value)}>
                        <option value="">Platform default (all clients without override)</option>
                        {clients.map((c) => (
                            <option key={c.id} value={c.id}>
                                Client override: {c.companyName}
                            </option>
                        ))}
                    </SelectField>
                    {scopeClientId && (
                        <div className="field">
                            <button type="button" className="btn btn-ghost" disabled={saving} onClick={resetToDefault}>
                                Reset client to platform default
                            </button>
                        </div>
                    )}
                </div>

                {loading ? (
                    <Spinner />
                ) : (
                    <form onSubmit={save}>
                        {levels.map((lvl, idx) => (
                            <div key={idx} className="form-grid" style={{ alignItems: 'end', borderTop: '1px solid var(--border)', paddingTop: 12 }}>
                                <TextField
                                    label={`Level ${idx + 1} name`}
                                    required
                                    value={lvl.levelName}
                                    onChange={(e) => updateLevel(idx, 'levelName', e.target.value)}
                                />
                                <SelectField
                                    label="Approver"
                                    value={lvl.approverType}
                                    onChange={(e) => updateLevel(idx, 'approverType', e.target.value)}
                                >
                                    <option value="SUPER_ADMIN">Super Admin</option>
                                    <option value="CLIENT_ADMIN">Client Admin</option>
                                    {scopeClientId && <option value="CLIENT_USER">Specific Client User</option>}
                                </SelectField>
                                {scopeClientId && lvl.approverType === 'CLIENT_USER' && (
                                    <SelectField
                                        label="Client user"
                                        required
                                        value={lvl.approverUserId}
                                        onChange={(e) => updateLevel(idx, 'approverUserId', e.target.value)}
                                    >
                                        <option value="">Select user…</option>
                                        {clientUsers.map((u) => (
                                            <option key={u.id} value={u.id}>
                                                {u.fullName} ({u.email})
                                            </option>
                                        ))}
                                    </SelectField>
                                )}
                                <div className="field">
                                    <button
                                        type="button"
                                        className="btn btn-ghost btn-sm text-danger"
                                        disabled={levels.length <= 1}
                                        onClick={() => removeLevel(idx)}
                                    >
                                        Remove level
                                    </button>
                                </div>
                            </div>
                        ))}

                        <div className="row-actions" style={{ marginTop: 16 }}>
                            <button type="button" className="btn btn-ghost" onClick={addLevel}>
                                + Add approval level
                            </button>
                            <button type="submit" className="btn btn-primary" disabled={saving}>
                                {saving ? 'Saving…' : 'Save approval workflow'}
                            </button>
                        </div>
                    </form>
                )}
            </section>
        </>
    )
}