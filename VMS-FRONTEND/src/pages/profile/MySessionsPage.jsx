import { useCallback, useEffect, useState } from 'react'
import Alert from '../../components/common/Alert'
import Badge from '../../components/common/Badge'
import ConfirmDialog from '../../components/common/ConfirmDialog'
import PageHeader from '../../components/common/PageHeader'
import DataTable from '../../components/tables/DataTable'
import { useToast } from '../../hooks/useToast'
import { sessionService } from '../../services/sessionService'
import { formatDateTime, formatRelative } from '../../utils/format'

export default function MySessionsPage() {
  const toast = useToast()
  const [sessions, setSessions] = useState([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [confirm, setConfirm] = useState(null) // { type: 'one' | 'others', session? }
  const [busy, setBusy] = useState(false)

  const load = useCallback(async () => {
    setLoading(true)
    setError('')
    try {
      setSessions(await sessionService.mine())
    } catch (e) {
      setError(e.message)
    } finally {
      setLoading(false)
    }
  }, [])

  useEffect(() => { load() }, [load])

  const runConfirmed = async () => {
    setBusy(true)
    try {
      if (confirm.type === 'one') {
        await sessionService.revokeMine(confirm.session.sessionId)
        toast.success('Device signed out')
      } else {
        const result = await sessionService.revokeMyOthers()
        toast.success(`${result.revoked} other device(s) signed out`)
      }
      setConfirm(null)
      await load()
    } catch (e) {
      toast.error(e.message)
      setConfirm(null)
    } finally {
      setBusy(false)
    }
  }

  const columns = [
    { key: 'deviceLabel', header: 'Device', render: (s) => <>{s.deviceLabel} {s.current && <Badge tone="success">This device</Badge>}</> },
    { key: 'ipAddress', header: 'IP address' },
    { key: 'createdAt', header: 'Signed in', render: (s) => formatDateTime(s.createdAt) },
    { key: 'lastActivityAt', header: 'Last active', render: (s) => formatRelative(s.lastActivityAt) },
    { key: 'expiresAt', header: 'Session ends', render: (s) => formatDateTime(s.expiresAt) },
    {
      key: 'actions',
      header: '',
      render: (s) => !s.current && <button type="button" className="btn btn-ghost btn-sm" onClick={() => setConfirm({ type: 'one', session: s })}>Sign out</button>,
    },
  ]

  return (
    <>
      <PageHeader
        title="Sessions & devices"
        subtitle="Every browser or device currently signed in to your account."
        actions={sessions.length > 1 && <button type="button" className="btn btn-danger" onClick={() => setConfirm({ type: 'others' })}>Sign out all other devices</button>}
      />
      <Alert>{error}</Alert>
      <section className="card">
        <DataTable columns={columns} rows={sessions} loading={loading} rowKey="sessionId" emptyTitle="No active sessions" />
      </section>
      {confirm && (
        <ConfirmDialog
          title={confirm.type === 'one' ? 'Sign out this device?' : 'Sign out all other devices?'}
          message={confirm.type === 'one' ? `${confirm.session.deviceLabel} will be signed out immediately.` : 'Every device except this one will be signed out immediately.'}
          confirmLabel="Sign out"
          danger
          busy={busy}
          onConfirm={runConfirmed}
          onCancel={() => setConfirm(null)}
        />
      )}
    </>
  )
}
