// Labels, badge tones and helpers for Module 5 (vendor allocation).

export const ALLOCATION_STATUS = {
  PENDING: ['Awaiting response', 'warning'],
  ACCEPTED: ['Accepted', 'success'],
  DECLINED: ['Declined', 'danger'],
  EXPIRED: ['Expired', 'neutral'],
  REVOKED: ['Revoked', 'neutral'],
}

export const SLA_STATUS = {
  NOT_STARTED: ['Starts on acceptance', 'neutral'],
  ON_TRACK: ['On track', 'success'],
  AT_RISK: ['At risk', 'warning'],
  MET: ['Met', 'success'],
  BREACHED: ['Missed', 'danger'],
}

export const DEADLINE_STATE = {
  ON_TRACK: ['Open', 'neutral'],
  DUE_SOON: ['Due soon', 'warning'],
  OVERDUE: ['Overdue', 'danger'],
}

export const ALLOCATION_HISTORY_LABELS = {
  ALLOCATED: 'Allocated to vendor',
  ACCEPTED: 'Accepted by vendor',
  DECLINED: 'Declined by vendor',
  EXPIRED: 'Response window expired',
  REVOKED: 'Revoked',
  TERMS_CHANGED: 'Terms changed',
  REALLOCATED: 'Created by reallocation',
  AUTO_REALLOCATED: 'Created by automatic reallocation',
  REALLOCATED_TO: 'Reassigned to another vendor',
  SLA_BREACHED: 'SLA missed',
}

export const REALLOCATION_POLICIES = {
  MANUAL: 'Manual: staff choose the next vendor',
  AUTO: 'Automatic: offer to the next best vendor',
}

export const LOCATION_MATCH_LABELS = {
  CONFIGURED: 'Serves this location',
  REMOTE: 'Remote work',
  HEADQUARTERS: 'Headquartered here',
  NONE: 'No location match',
}

/** Why a vendor cannot submit right now (codes from the submission eligibility check). */
export const SUBMIT_BLOCK_REASONS = {
  VENDOR_NOT_ACTIVE: 'Your agency is not active',
  ALLOCATION_NOT_ACCEPTED: 'Accept the allocation first',
  ALLOCATION_NOT_ACTIVE: 'Allocation is no longer active',
  REQUIREMENT_NOT_OPEN: 'Requirement is not open',
  REQUIREMENT_FILLED: 'All openings are filled',
  ALLOCATION_DEADLINE_PASSED: 'Submission deadline passed',
  SUBMISSION_CAP_REACHED: 'Submission cap reached',
}

const DATE_ONLY = /^\d{4}-\d{2}-\d{2}$/

/** Formats a date-only value ("2026-12-10") without shifting it by the browser's time zone. */
export function formatDate(value) {
  if (!value) return '—'
  const d = DATE_ONLY.test(value) ? new Date(`${value}T00:00:00`) : new Date(value)
  if (Number.isNaN(d.getTime())) return '—'
  return d.toLocaleDateString(undefined, { day: '2-digit', month: 'short', year: 'numeric' })
}

/** Value for <input type="date"> that many days from today (local time). */
export function dateInputValue(daysFromToday = 0) {
  const d = new Date()
  d.setDate(d.getDate() + daysFromToday)
  const pad = (n) => String(n).padStart(2, '0')
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}`
}

/** Whole number or null for blank input; NaN is returned as-is so callers can flag it. */
export function toIntOrNull(value) {
  if (value === '' || value === null || value === undefined) return null
  return Number(value)
}

export function inRange(value, min, max) {
  return Number.isInteger(value) && value >= min && value <= max
}
