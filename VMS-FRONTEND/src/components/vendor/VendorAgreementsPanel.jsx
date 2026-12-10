import { useState } from 'react'
import Alert from '../common/Alert'
import Badge from '../common/Badge'
import DataTable from '../tables/DataTable'
import ReasonDialog from '../client/ReasonDialog'
import AgreementFormModal from './AgreementFormModal'
import { useLoader } from '../../hooks/useLoader'
import { useToast } from '../../hooks/useToast'
import { AGREEMENT_STATUS } from '../../utils/vendorConstants'
import { formatDateTime } from '../../utils/format'

/** Agreements are managed by VMS staff; the vendor sees its own agreements read-only. */
export default function VendorAgreementsPanel({ scope, canManage }) {
  const toast = useToast()
  const { data, loading, error, reload } = useLoader(() => scope.agreements.list(), [scope])
  const [form, setForm] = useState(undefined)
  const [terminating, setTerminating] = useState(null)

  const terminate = async (reason) => {
    await scope.agreements.terminate(terminating.id, reason)
    toast.success('Agreement terminated')
    setTerminating(null)
    reload()
  }

  const columns = [
    { key: 'agreementNumber', header: 'Agreement', render: (a) => <><strong>{a.agreementNumber}</strong><br /><span className="muted">{a.title}</span></> },
    { key: 'period', header: 'Period', render: (a) => `${a.effectiveDate} → ${a.expiryDate || 'open-ended'}` },
    { key: 'replacementGuaranteeDays', header: 'Replacement guarantee', render: (a) => `${a.replacementGuaranteeDays} days` },
    {
      key: 'status',
      header: 'Status',
      render: (a) => {
        const [label, tone] = AGREEMENT_STATUS[a.status] || [a.status, 'neutral']
        return <><Badge tone={tone}>{label}</Badge>{a.terminationReason && <><br /><span className="muted">{a.terminationReason} · {formatDateTime(a.terminatedAt)}</span></>}</>
      },
    },
    ...(canManage ? [{
      key: 'actions',
      header: 'Actions',
      render: (a) => a.status !== 'TERMINATED' && (
        <div className="row-actions">
          <button type="button" className="btn btn-ghost btn-sm" onClick={() => setForm(a)}>Edit</button>
          <button type="button" className="btn btn-ghost btn-sm text-danger" onClick={() => setTerminating(a)}>Terminate</button>
        </div>
      ),
    }] : []),
  ]

  return (
    <>
      <div className="card-head">
        <p className="muted">Empanelment agreements between the VMS owner and this agency.</p>
        {canManage && <button type="button" className="btn btn-primary btn-sm" onClick={() => setForm(null)}>+ Add agreement</button>}
      </div>
      <Alert>{error}</Alert>
      <DataTable columns={columns} rows={data || []} loading={loading} emptyTitle="No agreements yet" />
      {form !== undefined && <AgreementFormModal agreement={form} scope={scope} onClose={() => setForm(undefined)} onSaved={() => { setForm(undefined); reload() }} />}
      {terminating && (
        <ReasonDialog title={`Terminate ${terminating.agreementNumber}`} intro="A terminated agreement can no longer be edited." confirmLabel="Terminate agreement" onSubmit={terminate} onClose={() => setTerminating(null)} />
      )}
    </>
  )
}
