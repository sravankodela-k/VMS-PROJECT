import Badge from '../common/Badge'
import DataTable from './DataTable'
import { EVENT_LABELS } from '../../utils/constants'
import { formatDateTime } from '../../utils/format'

export default function LoginHistoryTable({ rows, loading, showUser = false }) {
  const columns = [
    { key: 'createdAt', header: 'When', render: (r) => formatDateTime(r.createdAt) },
    { key: 'eventType', header: 'Event', render: (r) => EVENT_LABELS[r.eventType] || r.eventType },
    {
      key: 'success',
      header: 'Result',
      render: (r) => <Badge tone={r.success ? 'success' : 'danger'}>{r.success ? 'Success' : 'Failed'}</Badge>,
    },
    ...(showUser ? [{ key: 'email', header: 'Account' }] : []),
    { key: 'ipAddress', header: 'IP address' },
    { key: 'device', header: 'Device' },
    { key: 'details', header: 'Details' },
  ]
  return <DataTable columns={columns} rows={rows} loading={loading} emptyTitle="No events found" />
}
