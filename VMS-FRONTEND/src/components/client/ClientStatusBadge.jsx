import Badge from '../common/Badge'
import { CLIENT_STATUS } from '../../utils/constants'

export default function ClientStatusBadge({ status }) {
  const [label, tone] = CLIENT_STATUS[status] || [status, 'neutral']
  return <Badge tone={tone}>{label}</Badge>
}
