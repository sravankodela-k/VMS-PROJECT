import { useId, useState } from 'react'

/** Label + control + error message. `children` is a render function receiving the input id. */
export function FormField({ label, error, hint, required = false, children }) {
  const id = useId()
  return (
    <div className={`field ${error ? 'field-error' : ''}`}>
      <label htmlFor={id}>
        {label}
        {required && <span className="req"> *</span>}
      </label>
      {children(id)}
      {hint && !error && <small className="muted">{hint}</small>}
      {error && (
        <small className="error-text" role="alert">
          {error}
        </small>
      )}
    </div>
  )
}

export function TextField({ label, error, hint, required, ...inputProps }) {
  return (
    <FormField label={label} error={error} hint={hint} required={required}>
      {(id) => <input id={id} {...inputProps} aria-invalid={Boolean(error)} />}
    </FormField>
  )
}

export function PasswordField({ label, error, hint, required, ...inputProps }) {
  const [visible, setVisible] = useState(false)
  return (
    <FormField label={label} error={error} hint={hint} required={required}>
      {(id) => (
        <div className="password-wrap">
          <input id={id} type={visible ? 'text' : 'password'} {...inputProps} aria-invalid={Boolean(error)} />
          <button type="button" className="link-btn" onClick={() => setVisible((v) => !v)}>
            {visible ? 'Hide' : 'Show'}
          </button>
        </div>
      )}
    </FormField>
  )
}

export function SelectField({ label, error, hint, required, children, ...selectProps }) {
  return (
    <FormField label={label} error={error} hint={hint} required={required}>
      {(id) => (
        <select id={id} {...selectProps} aria-invalid={Boolean(error)}>
          {children}
        </select>
      )}
    </FormField>
  )
}

export function TextAreaField({ label, error, hint, required, ...textareaProps }) {
  return (
    <FormField label={label} error={error} hint={hint} required={required}>
      {(id) => <textarea id={id} rows={3} {...textareaProps} aria-invalid={Boolean(error)} />}
    </FormField>
  )
}

export function CheckboxField({ label, hint, ...inputProps }) {
  return (
    <div className="field">
      <label className="check-label">
        <input type="checkbox" {...inputProps} />
        <span>{label}</span>
      </label>
      {hint && <small className="muted">{hint}</small>}
    </div>
  )
}
