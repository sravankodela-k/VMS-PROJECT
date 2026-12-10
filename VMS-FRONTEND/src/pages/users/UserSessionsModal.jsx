import { useCallback, useEffect, useState } from 'react'
import Alert from '../../components/common/Alert'
import Modal from '../../components/common/Modal'
import DataTable from '../../components/tables/DataTable'
import { useAuth } from '../../hooks/useAuth'
import { useToast } from '../../hooks/useToast'
import { sessionService } from '../../services/sessionService'
import { formatDateTime, formatRelative } from '../../utils/format'

export default function UserSessionsModal({ user, onClose }) {
  const { hasPermission } = useAuth()
  const toast = useToast()
  const canRevoke = hasPermission('SESSION_REVOKE_ANY')
  const [sessions, setSessions] = useState([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')

  const load = useCallback(async () => {
    setLoading(true)
    try {
      setSessions(await sessionService.forUser(user.id))
      setError('')
    } catch (e) {
      setError(e.message)
    } finally {
      setLoading(false)
    }
  }, [user.id])

  useEffect(() => { load() }, [load])

  const revoke = async (session) => {
    try {
      await sessionService.revokeForUser(user.id, session.sessionId)
      toast.success('Device signed out')
      load()
    } catch (e) {
      toast.error(e.message)
    }
  }

  const revokeAll = async () => {
    try {
      const result = await sessionService.revokeAllForUser(user.id)
      toast.success(`${result.revoked} session(s) signed out`)
      load()
    } catch (e) {
      toast.error(e.message)
    }
  }

  const columns = [
    { key: 'deviceLabel', header: 'Device' },
    { key: 'ipAddress', header: 'IP address' },
    { key: 'createdAt', header: 'Signed in', render: (s) => formatDateTime(s.createdAt) },
    { key: 'lastActivityAt', header: 'Last active', render: (s) => formatRelative(s.lastActivityAt) },
    ...(canRevoke ? [{ key: 'actions', header: '', render: (s) => <button type="button" className="btn btn-ghost btn-sm" onClick={() => revoke(s)}>Sign out</button> }] : []),
  ]

  return (
    <Modal
      title={`Sessions of ${user.fullName}`}
      onClose={onClose}
      wide
      footer={
        <>
          {canRevoke && sessions.length > 0 && <button type="button" className="btn btn-danger" onClick={revokeAll}>Sign out all devices</button>}
          <button type="button" className="btn btn-ghost" onClick={onClose}>Close</button>
        </>
      }
    >
      <Alert>{error}</Alert>
      <DataTable columns={columns} rows={sessions} loading={loading} rowKey="sessionId" emptyTitle="No active sessions" />
    </Modal>
  )
}
