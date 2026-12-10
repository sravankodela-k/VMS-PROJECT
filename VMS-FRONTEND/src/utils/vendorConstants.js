// Labels and badge tones for module 3 (vendor management).
export const VENDOR_STATUS = {
  PENDING: ['Pending review', 'warning'],
  APPROVED: ['Approved', 'success'],
  REJECTED: ['Rejected', 'danger'],
  SUSPENDED: ['Suspended', 'neutral'],
  BLACKLISTED: ['Blacklisted', 'danger'],
}

export const VENDOR_TIERS = {
  GOLD: ['Gold', 'warning'],
  SILVER: ['Silver', 'neutral'],
  BRONZE: ['Bronze', 'info'],
}

export const VENDOR_DOCUMENT_TYPES = {
  PAN_CARD: 'PAN card',
  GST_CERTIFICATE: 'GST certificate',
  BANK_PROOF: 'Bank proof (cancelled cheque / statement)',
  AGREEMENT: 'Signed agreement',
  INCORPORATION_CERTIFICATE: 'Certificate of incorporation',
  OTHER: 'Other document',
}

export const BANK_ACCOUNT_TYPES = { CURRENT: 'Current', SAVINGS: 'Savings' }

export const VENDOR_HISTORY_LABELS = {
  REGISTERED: 'Registered',
  APPROVED: 'Approved',
  REJECTED: 'Rejected',
  SUSPENDED: 'Suspended',
  REACTIVATED: 'Reactivated',
  BLACKLISTED: 'Blacklisted',
  BLACKLIST_LIFTED: 'Blacklist lifted',
  TIER_ASSIGNED: 'Tier assigned',
  TIER_CHANGED: 'Tier changed',
  RESUBMITTED: 'Resubmitted for review',
}

export const AGREEMENT_STATUS = { ACTIVE: ['Active', 'success'], EXPIRED: ['Expired', 'warning'], TERMINATED: ['Terminated', 'neutral'] }

export const IFSC_RE = /^[A-Z]{4}0[A-Z0-9]{6}$/i
export const ACCOUNT_RE = /^$|^[0-9]{9,18}$/
