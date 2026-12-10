import { passwordChecks } from '../../utils/validators'

export default function PasswordStrength({ password }) {
  if (!password) return null
  return (
    <ul className="strength">
      {passwordChecks(password).map((c) => (
        <li key={c.label} className={c.ok ? 'ok' : ''}>
          {c.ok ? '✓' : '•'} {c.label}
        </li>
      ))}
    </ul>
  )
}
