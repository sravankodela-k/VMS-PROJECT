import Badge from '../common/Badge'
import { VENDOR_STATUS, VENDOR_TIERS } from '../../utils/vendorConstants'

export function VendorStatusBadge({ status }) {
  const [label, tone] = VENDOR_STATUS[status] || [status, 'neutral']
  return <Badge tone={tone}>{label}</Badge>
}

export function VendorTierBadge({ tier }) {
  if (!tier) return <span className="muted">—</span>
  const [label, tone] = VENDOR_TIERS[tier] || [tier, 'neutral']
  return <Badge tone={tone}>{label}</Badge>
}
