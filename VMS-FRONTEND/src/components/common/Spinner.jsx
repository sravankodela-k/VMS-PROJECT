export default function Spinner({ label = 'Loading…', fullPage = false, inline = false }) {
  if (inline) return <span className="spinner spinner-inline" role="status" aria-label={label} />
  return (
    <div className={fullPage ? 'spinner-page' : 'spinner-block'} role="status">
      <span className="spinner" />
      <span className="spinner-label">{label}</span>
    </div>
  )
}
