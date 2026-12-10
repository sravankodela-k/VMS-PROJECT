import EmptyState from '../common/EmptyState'
import Spinner from '../common/Spinner'

/**
 * columns: [{ key, header, render?(row), sortField? }]  (sortField makes the header clickable)
 * sort: { field, dir }   onSort(field)
 */
export default function DataTable({ columns, rows, loading, sort, onSort, rowKey = 'id', emptyTitle = 'Nothing to show', emptyMessage }) {
  return (
    <div className="table-wrap">
      <table className="table">
        <thead>
          <tr>
            {columns.map((col) => {
              const sortable = col.sortField && onSort
              const active = sortable && sort?.field === col.sortField
              return (
                <th key={col.key} className={sortable ? 'sortable' : ''} onClick={sortable ? () => onSort(col.sortField) : undefined}>
                  {col.header}
                  {active && <span className="sort-arrow">{sort.dir === 'asc' ? ' ▲' : ' ▼'}</span>}
                </th>
              )
            })}
          </tr>
        </thead>
        <tbody>
          {!loading &&
            rows.map((row) => (
              <tr key={row[rowKey]}>
                {columns.map((col) => (
                  <td key={col.key} data-label={col.header}>
                    {col.render ? col.render(row) : row[col.key] ?? '—'}
                  </td>
                ))}
              </tr>
            ))}
        </tbody>
      </table>
      {loading && <Spinner />}
      {!loading && rows.length === 0 && <EmptyState title={emptyTitle} message={emptyMessage} />}
    </div>
  )
}
