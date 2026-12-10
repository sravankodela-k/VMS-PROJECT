

    
export const ROLE_LABELS = {
  SUPER_ADMIN: 'Super Admin',
  ADMIN: 'Admin',
  VENDOR: 'Vendor',
  CLIENT: 'Client',
}

export const INTERNAL_ROLES = ['SUPER_ADMIN', 'ADMIN']

export const EVENT_TYPES = [
  ['LOGIN_SUCCESS', 'Login successful'],
  ['LOGIN_FAILED', 'Login failed'],
  ['LOGIN_BLOCKED', 'Login blocked (locked)'],
  ['OTP_SENT', 'Verification code sent'],
  ['OTP_FAILED', 'Verification code failed'],
  ['LOGOUT', 'Logout'],
  ['ACCOUNT_LOCKED', 'Account locked'],
  ['ACCOUNT_UNLOCKED', 'Account unlocked'],
  ['ACCOUNT_ACTIVATED', 'Account activated'],
  ['ACCOUNT_DEACTIVATED', 'Account deactivated'],
  ['PASSWORD_RESET_REQUESTED', 'Password reset requested'],
  ['PASSWORD_RESET_COMPLETED', 'Password reset completed'],
  ['PASSWORD_CHANGED', 'Password changed'],
  ['PASSWORD_RESET_BY_ADMIN', 'Password reset by admin'],
  ['SESSION_REVOKED', 'Session signed out'],
  ['SESSION_EXPIRED', 'Session expired'],
]

export const EVENT_LABELS = Object.fromEntries(EVENT_TYPES)

export const CLIENT_STATUS = {
  PENDING: ['Pending review', 'warning'],
  APPROVED: ['Approved', 'success'],
  REJECTED: ['Rejected', 'danger'],
  SUSPENDED: ['Suspended', 'neutral'],
}

export const DOCUMENT_TYPES = {
  INCORPORATION_CERTIFICATE: 'Certificate of incorporation',
  PAN_CARD: 'PAN card',
  GST_CERTIFICATE: 'GST certificate',
  ADDRESS_PROOF: 'Address proof',
  AUTHORIZATION_LETTER: 'Authorization letter',
  OTHER: 'Other document',
}

export const REVIEW_STATUS = {
  PENDING: ['Awaiting review', 'warning'],
  VERIFIED: ['Verified', 'success'],
  REJECTED: ['Rejected', 'danger'],
}

export const CONTACT_TYPES = { GENERAL: 'General', HR: 'HR', BILLING: 'Billing', TECHNICAL: 'Technical' }

export const CURRENCIES = ['INR', 'USD', 'EUR', 'GBP', 'AED', 'SGD', 'AUD']

export const HISTORY_LABELS = {
  REGISTERED: 'Registered',
  APPROVED: 'Approved',
  REJECTED: 'Rejected',
  SUSPENDED: 'Suspended',
  REACTIVATED: 'Reactivated',
  RESUBMITTED: 'Resubmitted for review',
}

export const REQUIREMENT_STATUS = {
  DRAFT: ['Draft', 'neutral'],
  PENDING_APPROVAL: ['Pending approval', 'warning'],
  OPEN: ['Open', 'success'],
  REJECTED: ['Rejected', 'danger'],
  ON_HOLD: ['On hold', 'info'],
  CLOSED: ['Closed', 'neutral'],
}

export const WORK_MODES = {
  ONSITE: 'On-site',
  REMOTE: 'Remote',
  HYBRID: 'Hybrid',
}

export const EMPLOYMENT_TYPES = {
  FULL_TIME: 'Full-time',
  CONTRACT: 'Contract',
  CONTRACT_TO_HIRE: 'Contract-to-Hire',
  PART_TIME: 'Part-time',
  INTERNSHIP: 'Internship',
}

export const REQUIREMENT_PRIORITIES = {
  LOW: ['Low', 'neutral'],
  MEDIUM: ['Medium', 'info'],
  HIGH: ['High', 'warning'],
  URGENT: ['Urgent', 'danger'],
}

export const PROFICIENCY_LEVELS = {
  BEGINNER: 'Beginner',
  INTERMEDIATE: 'Intermediate',
  ADVANCED: 'Advanced',
  EXPERT: 'Expert',
}

export const APPROVER_TYPES = {
  SUPER_ADMIN: 'Super Admin',
  CLIENT_ADMIN: 'Client Admin',
  CLIENT_USER: 'Specific Client User',
}

export const APPROVAL_STATUS = {
  WAITING: ['Waiting', 'neutral'],
  PENDING: ['Pending decision', 'warning'],
  APPROVED: ['Approved', 'success'],
  REJECTED: ['Rejected', 'danger'],
  CANCELLED: ['Cancelled', 'neutral'],
}

export const REQUIREMENT_HISTORY_LABELS = {
  CREATED: 'Created',
  UPDATED: 'Updated details',
  SUBMITTED: 'Submitted for approval',
  RESUBMITTED: 'Resubmitted for approval',
  APPROVED_LEVEL: 'Approval level completed',
  APPROVED: 'Final approval completed (Opened)',
  REJECTED: 'Rejected',
  PUT_ON_HOLD: 'Put on hold',
  REOPENED: 'Reopened',
  CLOSED: 'Closed',
  ATTACHMENT_ADDED: 'Attachment added',
  ATTACHMENT_REMOVED: 'Attachment removed',
}

export const MASTER_CATEGORIES = [
  ['SKILL', 'Skills'],
  ['LOCATION', 'Locations'],
  ['WORK_MODE', 'Work modes'],
  ['EMPLOYMENT_TYPE', 'Employment types'],
  ['EDUCATION', 'Education'],
  ['NOTICE_PERIOD', 'Notice periods (days)'],
  ['CURRENCY', 'Currencies'],
]
