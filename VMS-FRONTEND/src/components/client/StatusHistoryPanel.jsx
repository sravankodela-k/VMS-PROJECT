import Alert from '../common/Alert'
import EmptyState from '../common/EmptyState'
import Spinner from '../common/Spinner'
import { useLoader } from '../../hooks/useLoader'
import { HISTORY_LABELS } from '../../utils/constants'
import { formatDateTime } from '../../utils/format'

export default function StatusHistoryPanel({ scope, refreshKey }) {
  const { data, loading, error } = useLoader(() => scope.history(), [scope, refreshKey])
  if (loading) return <Spinner />
  if (error) return <Alert>{error}</Alert>
  if (!data.length) return <EmptyState title="No status changes yet" />
  return (
    <ol className="timeline">
      {data.map((h) => (
        <li key={h.id}>
          <strong>{HISTORY_LABELS[h.action] || h.action}</strong>
          {h.oldValue && h.newValue && <span className="muted"> · {h.oldValue.toLowerCase()} → {h.newValue.toLowerCase()}</span>}
          {h.reason && <p className="timeline-reason">{h.reason}</p>}
          <small className="muted">{formatDateTime(h.createdAt)} · {h.performedBy || 'system'}</small>
        </li>
      ))}
    </ol>
  )
}
