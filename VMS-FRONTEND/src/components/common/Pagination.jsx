export default function Pagination({ page, size, totalPages, totalElements, onPageChange, onSizeChange }) {
  if (!totalElements) return null
  const from = page * size + 1
  const to = Math.min((page + 1) * size, totalElements)
  return (
    <div className="pagination">
      <span className="muted">
        {from}–{to} of {totalElements}
      </span>
      <div className="pagination-controls">
        {onSizeChange && (
          <select value={size} onChange={(e) => onSizeChange(Number(e.target.value))} aria-label="Rows per page">
            {[10, 20, 50].map((n) => (
              <option key={n} value={n}>
                {n} / page
              </option>
            ))}
          </select>
        )}
        <button type="button" className="btn btn-ghost btn-sm" disabled={page <= 0} onClick={() => onPageChange(page - 1)}>
          Previous
        </button>
        <span className="muted">
          Page {page + 1} of {Math.max(totalPages, 1)}
        </span>
        <button type="button" className="btn btn-ghost btn-sm" disabled={page + 1 >= totalPages} onClick={() => onPageChange(page + 1)}>
          Next
        </button>
      </div>
    </div>
  )
}
