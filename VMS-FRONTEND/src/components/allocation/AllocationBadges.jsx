import Badge from '../common/Badge'
import { ALLOCATION_STATUS, DEADLINE_STATE, SLA_STATUS } from '../../utils/allocationUtils'

export function AllocationStatusBadge({ status }) {
  const [label, tone] = ALLOCATION_STATUS[status] || [status, 'neutral']
  return <Badge tone={tone}>{label}</Badge>
}

/** SLA state of an accepted allocation; renders nothing when no SLA applies. */
export function SlaBadge({ status }) {
  const entry = SLA_STATUS[status]
  if (!entry) return <span className="muted">—</span>
  return <Badge tone={entry[1]}>{entry[0]}</Badge>
}

/** Submission-deadline state of a live allocation; renders nothing for finished ones. */
export function DeadlineBadge({ state }) {
  const entry = DEADLINE_STATE[state]
  if (!entry || state === 'ON_TRACK') return null
  return <Badge tone={entry[1]}>{entry[0]}</Badge>
}

/** 0-100 match score as a bar plus the number. */
export function ScoreMeter({ value, label = 'Match score' }) {
  const score = Math.max(0, Math.min(100, Number(value) || 0))
  const tone = score >= 75 ? 'is-high' : score < 50 ? 'is-low' : ''
  return (
    <div className="score-meter" role="img" aria-label={`${label} ${score} out of 100`}>
      <span className="score-meter-track">
        <span className={`score-meter-fill ${tone}`} style={{ width: `${score}%` }} />
      </span>
      <strong>{score}</strong>
    </div>
  )
}
