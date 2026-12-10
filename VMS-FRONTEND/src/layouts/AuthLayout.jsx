export default function AuthLayout({ title, subtitle, children, footer, wide = false }) {
  return (
    <div className="auth-page">
      <div className={`auth-card ${wide ? 'auth-card-wide' : ''}`}>
        <div className="auth-brand">
          <span className="brand-mark">V</span>
          <strong>VendorFlow</strong>
        </div>
        <h1>{title}</h1>
        {subtitle && <p className="muted">{subtitle}</p>}
        {children}
        {footer && <div className="auth-footer">{footer}</div>}
      </div>
    </div>
  )
}
