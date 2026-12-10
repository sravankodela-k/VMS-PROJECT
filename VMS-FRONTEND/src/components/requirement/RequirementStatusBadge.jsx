import Badge from '../common/Badge'
import { REQUIREMENT_STATUS } from '../../utils/constants'

export default function RequirementStatusBadge({ status }) {
    const [label, tone] = REQUIREMENT_STATUS[status] || [status, 'neutral']
    return <Badge tone={tone}>{label}</Badge>
}