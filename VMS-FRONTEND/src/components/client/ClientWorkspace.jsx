import { useMemo, useState } from 'react'
import Alert from '../common/Alert'
import ConfirmDialog from '../common/ConfirmDialog'
import Spinner from '../common/Spinner'
import ClientBillingPanel from './ClientBillingPanel'
import ClientContactsPanel from './ClientContactsPanel'
import ClientDocumentsPanel from './ClientDocumentsPanel'
import ClientProfilePanel from './ClientProfilePanel'
import ClientStatusBadge from './ClientStatusBadge'
import ClientUsersPanel from './ClientUsersPanel'
import ReasonDialog from './ReasonDialog'
import StatusHistoryPanel from './StatusHistoryPanel'
import { useAuth } from '../../hooks/useAuth'
import { useLoader } from '../../hooks/useLoader'
import { useToast } from '../../hooks/useToast'
import { clientScope, clientService } from '../../services/clientService'
import { formatDateTime } from '../../utils/format'

/**
 * The whole company workspace (profile, KYC documents, contacts, billing, users, status history).
 * staff=false: a client user working on their own company ("me"); staff=true: VMS staff working on client <clientRef>.
 */
export default function ClientWorkspace({ clientRef, staff }) {
  const { user, hasPermission } = useAuth()
  const toast = useToast()
  const scope = useMemo(() => clientScope(clientRef), [clientRef])
  const { data: client, loading, error, reload } = useLoader(() => scope.get(), [scope])
  const [tab, setTab] = useState('profile')
  const [dialog, setDialog] = useState(null) // approve | reject | suspend | activate | resubmit
  const [busy, setBusy] = useState(false)
  const [historyKey, setHistoryKey] = useState(0)

  if (loading && !client) return <Spinner />
  if (error) return <Alert>{error}</Alert>
  if (!client) return null

  const refreshAll = () => { reload(); setHistoryKey((k) => k + 1) }

  const suspended = client.status === 'SUSPENDED'
  const canEdit = staff ? hasPermission('CLIENT_UPDATE') : user.clientAdmin && !suspended
  const lockKyc = !staff && client.status === 'APPROVED'
  const canReview = staff && hasPermission('CLIENT_REVIEW')
  const showUsers = staff ? hasPermission('CLIENT_VIEW') : user.clientAdmin
  const canManageUsers = staff ? hasPermission('CLIENT_USER_MANAGE') : user.clientAdmin && !suspended

  const run = async (action, successMessage) => {
    setBusy(true)
    try {
      await action()
      toast.success(successMessage)
      setDialog(null)
      refreshAll()
    } catch (e) {
      toast.error(e.message)
      setDialog(null)
    } finally {
      setBusy(false)
    }
  }

  const tabs = [
    ['profile', 'Profile'],
    ['documents', 'KYC documents'],
    ['contacts', 'Contacts'],
    ['billing', 'Billing'],
    ...(showUsers ? [['users', 'Users']] : []),
    ['history', 'Status history'],
  ]

  return (
    <>
      <section className="card">
        <div className="card-head">
          <div>
            <h2>{client.companyName}</h2>
            <p className="muted">
              Submitted {formatDateTime(client.submittedAt)}
              {client.reviewedAt && ` · reviewed ${formatDateTime(client.reviewedAt)}`}
              {client.resubmissionCount > 0 && ` · resubmitted ${client.resubmissionCount}×`}
            </p>
          </div>
          <div className="row-actions">
            <ClientStatusBadge status={client.status} />
            {canReview && client.status === 'PENDING' && (
              <>
                <button type="button" className="btn btn-primary btn-sm" onClick={() => setDialog('approve')}>Approve</button>
                <button type="button" className="btn btn-danger btn-sm" onClick={() => setDialog('reject')}>Reject</button>
              </>
            )}
            {staff && hasPermission('CLIENT_STATUS') && client.status === 'APPROVED' && (
              <button type="button" className="btn btn-danger btn-sm" onClick={() => setDialog('suspend')}>Suspend</button>
            )}
            {staff && hasPermission('CLIENT_STATUS') && suspended && (
              <button type="button" className="btn btn-primary btn-sm" onClick={() => setDialog('activate')}>Reactivate</button>
            )}
            {!staff && user.clientAdmin && client.status === 'REJECTED' && (
              <button type="button" className="btn btn-primary btn-sm" disabled={!client.canResubmit} onClick={() => setDialog('resubmit')}>Resubmit for review</button>
            )}
          </div>
        </div>

        {client.statusReason && ['REJECTED', 'SUSPENDED'].includes(client.status) && (
          <Alert type={client.status === 'REJECTED' ? 'error' : 'warning'}>
            <strong>{client.status === 'REJECTED' ? 'Rejected: ' : 'Suspended: '}</strong>{client.statusReason}
          </Alert>
        )}
        {!staff && client.status === 'REJECTED' && !client.canResubmit && client.missingDocuments.length > 0 && (
          <Alert type="warning">Upload the missing required documents before you can resubmit.</Alert>
        )}
        {staff && client.status === 'PENDING' && client.missingDocuments.length > 0 && (
          <Alert type="warning">Required documents still missing or rejected, so this client cannot be approved yet.</Alert>
        )}
      </section>

      <section className="card">
        <div className="tabs" role="tablist">
          {tabs.map(([key, label]) => (
            <button key={key} type="button" role="tab" aria-selected={tab === key} className={`tab ${tab === key ? 'active' : ''}`} onClick={() => setTab(key)}>
              {label}
            </button>
          ))}
        </div>
        {tab === 'profile' && (
          <ClientProfilePanel key={`${client.companyName}|${client.panNumber}|${client.gstNumber}|${client.status}`} client={client} scope={scope} canEdit={canEdit} lockKyc={lockKyc} onSaved={refreshAll} />
        )}
        {tab === 'documents' && (
          <ClientDocumentsPanel scope={scope} client={client} canEdit={canEdit} canReview={canReview} staff={staff} onChanged={refreshAll} />
        )}
        {tab === 'contacts' && <ClientContactsPanel scope={scope} canEdit={canEdit} />}
        {tab === 'billing' && <ClientBillingPanel scope={scope} client={client} canEdit={canEdit} />}
        {tab === 'users' && <ClientUsersPanel scope={scope} canManage={canManageUsers} currentUserId={user.id} />}
        {tab === 'history' && <StatusHistoryPanel scope={scope} refreshKey={historyKey} />}
      </section>

      {dialog === 'approve' && (
        <ConfirmDialog title="Approve this client?" message={`${client.companyName} will get full access and will be notified by email.`} confirmLabel="Approve" busy={busy}
          onConfirm={() => run(() => clientService.approve(client.id), 'Client approved')} onCancel={() => setDialog(null)} />
      )}
      {dialog === 'activate' && (
        <ConfirmDialog title="Reactivate this client?" message={`${client.companyName} and its users will be able to sign in again.`} confirmLabel="Reactivate" busy={busy}
          onConfirm={() => run(() => clientService.activate(client.id), 'Client reactivated')} onCancel={() => setDialog(null)} />
      )}
      {dialog === 'resubmit' && (
        <ConfirmDialog title="Resubmit for review?" message="Your details and documents will be sent to the VMS team for another review." confirmLabel="Resubmit" busy={busy}
          onConfirm={() => run(() => scope.resubmit(), 'Resubmitted for review')} onCancel={() => setDialog(null)} />
      )}
      {dialog === 'reject' && (
        <ReasonDialog title="Reject registration" intro="The client sees this reason and can correct the details and resubmit." confirmLabel="Reject registration"
          onSubmit={async (reason) => { await clientService.reject(client.id, reason); toast.success('Client rejected'); setDialog(null); refreshAll() }} onClose={() => setDialog(null)} />
      )}
      {dialog === 'suspend' && (
        <ReasonDialog title="Suspend client" intro="All users of this company are signed out immediately and cannot sign in until the client is reactivated." confirmLabel="Suspend client"
          onSubmit={async (reason) => { await clientService.suspend(client.id, reason); toast.success('Client suspended'); setDialog(null); refreshAll() }} onClose={() => setDialog(null)} />
      )}
    </>
  )
}
