export const EMAIL_RE = /^[^\s@]+@[^\s@]+\.[^\s@]+$/
export const PASSWORD_RE = /^(?=.*[a-z])(?=.*[A-Z])(?=.*\d)(?=.*[^A-Za-z0-9]).{8,64}$/
export const PHONE_RE = /^$|^\+?[0-9\-\s]{7,20}$/

export const PASSWORD_MESSAGE =
  'Password must be 8-64 characters and include an uppercase letter, a lowercase letter, a number and a special character'

export function passwordChecks(password = '') {
  return [
    { label: '8-64 characters', ok: password.length >= 8 && password.length <= 64 },
    { label: 'Uppercase letter', ok: /[A-Z]/.test(password) },
    { label: 'Lowercase letter', ok: /[a-z]/.test(password) },
    { label: 'Number', ok: /\d/.test(password) },
    { label: 'Special character', ok: /[^A-Za-z0-9]/.test(password) },
  ]
}

/** Random password that always satisfies the policy (used for temporary passwords). */
export function generatePassword(length = 14) {
  const sets = ['ABCDEFGHJKLMNPQRSTUVWXYZ', 'abcdefghijkmnpqrstuvwxyz', '23456789', '!@#$%^&*?']
  const all = sets.join('')
  const rand = (max) => {
    const buf = new Uint32Array(1)
    crypto.getRandomValues(buf)
    return buf[0] % max
  }
  const chars = sets.map((s) => s[rand(s.length)])
  while (chars.length < length) chars.push(all[rand(all.length)])
  for (let i = chars.length - 1; i > 0; i--) {
    const j = rand(i + 1)
    ;[chars[i], chars[j]] = [chars[j], chars[i]]
  }
  return chars.join('')
}

export const PAN_RE = /^$|^[A-Z]{5}[0-9]{4}[A-Z]$/i
export const GST_RE = /^$|^[0-9]{2}[A-Z]{5}[0-9]{4}[A-Z][1-9A-Z]Z[0-9A-Z]$/i
export const REGISTRATION_RE = /^$|^[A-Za-z0-9/-]{5,30}$/
export const WEBSITE_RE = /^$|^https?:\/\/\S{3,240}$/
export const POSTAL_RE = /^$|^[A-Za-z0-9 -]{3,12}$/
