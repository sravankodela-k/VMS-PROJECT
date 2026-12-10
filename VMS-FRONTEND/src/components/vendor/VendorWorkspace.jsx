import { useMemo, useState } from 'react'
import Alert from '../common/Alert'
import ConfirmDialog from '../common/ConfirmDialog'
import Modal from '../common/Modal'
import Spinner from '../common/Spinner'
import ReasonDialog from '../client/ReasonDialog'
import { SelectField, TextAreaField } from '../forms/FormField'
import VendorAgreementsPanel from './VendorAgreementsPanel'
import { VendorStatusBadge, VendorTierBadge } from './VendorBadges'
import VendorBankPanel from './VendorBankPanel'
import VendorDocumentsPanel from './VendorDocumentsPanel'
import VendorHistoryPanel from './VendorHistoryPanel'
import VendorProfilePanel from './VendorProfilePanel'
import VendorUsersPanel from './VendorUsersPanel'
import { useAuth } from '../../hooks/useAuth'
import { useLoader } from '../../hooks/useLoader'
import { useToast } from '../../hooks/useToast'
import { vendorScope, vendorService } from '../../services/vendorService'
import { formatDateTime } from '../../utils/format'
import { VENDOR_TIERS } from '../../utils/vendorConstants'

/** Tier picker used when approving a vendor (reasonRequired=false) and when changing the tier (reasonRequired=true). */
function TierDialog({ title, intro, confirmLabel, currentTier, reasonRequired, onSubmit, onClose }) {
  const [tier, setTier] = useState(currentTier || 'BRONZE')
  const [reason, setReason] = useState('')
  const [error, setError] = useState('')
  const [serverError, setServerError] = useState('')
  const [busy, setBusy] = useState(false)

  const submit = async (event) => {
    event.preventDefault()
    if (reasonRequired && reason.trim().length < 5) { setError('Enter at least 5 characters'); return }
    setBusy(true)
    setServerError('')
    try {
      await onSubmit(tier, reason.trim())
    } catch (e) {
      setServerError(e.message)
      setBusy(false)
    }
  }

  return (
    <Modal
      title={title}
      onClose={busy ? () => {} : onClose}
      footer={
        <>
          <button type="button" className="btn btn-ghost" onClick={onClose} disabled={busy}>Cancel</button>
          <button type="submit" form="tier-form" className="btn btn-primary" disabled={busy}>{busy ? 'Please wait…' : confirmLabel}</button>
        </>
      }
    >
      <form id="tier-form" onSubmit={submit} noValidate>
        <Alert>{serverError}</Alert>
        <p className="muted">{intro}</p>
        <SelectField label="Empanelment tier" value={tier} onChange={(e) => setTier(e.target.value)}>
          {Object.entries(VENDOR_TIERS).map(([value, [label]]) => <option key={value} value={value}>{label}</option>)}
        </SelectField>
        {reasonRequired && <TextAreaField label="Reason" value={reason} maxLength={500} onChange={(e) => { setReason(e.target.value); setError('') }} error={error} required />}
      </form>
    </Modal>
  )
}

/**
 * The whole agency workspace (profile, documents, bank details, agreements, users, history).
 * staff=false: a vendor user working on its own agency ("me"); staff=true: VMS staff working on vendor <vendorRef>.
 */
export default function VendorWorkspace({ vendorRef, staff }) {
  const { user, hasPermission } = useAuth()
  const toast = useToast()
  const scope = useMemo(() => vendorScope(vendorRef), [vendorRef])
  const { data: vendor, loading, error, reload } = useLoader(() => scope.get(), [scope])
  const [tab, setTab] = useState('profile')
  const [dialog, setDialog] = useState(null)
  const [busy, setBusy] = useState(false)
  const [historyKey, setHistoryKey] = useState(0)

  if (loading && !vendor) return <Spinner />
  if (error) return <Alert>{error}</Alert>
  if (!vendor) return null

  const refreshAll = () => { reload(); setHistoryKey((k) => k + 1) }
  const inactive = ['SUSPENDED', 'BLACKLISTED'].includes(vendor.status)
  const canEdit = staff ? hasPermission('VENDOR_UPDATE') : vendor.vendorAdmin && !inactive
  const lockKyc = !staff && vendor.status === 'APPROVED'
  const canReview = staff && hasPermission('VENDOR_REVIEW')
  const canStatus = staff && hasPermission('VENDOR_STATUS')
  const showUsers = staff ? hasPermission('VENDOR_VIEW') : vendor.vendorAdmin
  const canManageUsers = staff ? hasPermission('VENDOR_USER_MANAGE') : vendor.vendorAdmin && !inactive

  const done = (message) => { toast.success(message); setDialog(null); refreshAll() }
  const run = async (action, message) => {
    setBusy(true)
    try {
      await action()
      done(message)
    } catch (e) {
      toast.error(e.message)
      setDialog(null)
    } finally {
      setBusy(false)
    }
  }

  const tabs = [
    ['profile', 'Profile'],
    ['documents', 'Documents'],
    ['bank', 'Bank details'],
    ['agreements', 'Agreements'],
    ...(showUsers ? [['users', 'Users']] : []),
    ['history', 'Status & tier history'],
  ]

  return (
    <>
      <section className="card">
        <div className="card-head">
          <div>
            <h2>{vendor.agencyName}</h2>
            <p className="muted">
              Submitted {formatDateTime(vendor.submittedAt)}
              {vendor.reviewedAt && ` · reviewed ${formatDateTime(vendor.reviewedAt)}`}
              {vendor.resubmissionCount > 0 && ` · resubmitted ${vendor.resubmissionCount}×`}
            </p>
          </div>
          <div className="row-actions">
            <VendorStatusBadge status={vendor.status} />
            {vendor.tier && <VendorTierBadge tier={vendor.tier} />}
            {canReview && vendor.status === 'PENDING' && (
              <>
                <button type="button" className="btn btn-primary btn-sm" onClick={() => setDialog('approve')}>Approve</button>
                <button type="button" className="btn btn-danger btn-sm" onClick={() => setDialog('reject')}>Reject</button>
              </>
            )}
            {canStatus && vendor.status === 'APPROVED' && <button type="button" className="btn btn-ghost btn-sm" onClick={() => setDialog('suspend')}>Suspend</button>}
            {canStatus && vendor.status === 'SUSPENDED' && <button type="button" className="btn btn-primary btn-sm" onClick={() => setDialog('activate')}>Reactivate</button>}
            {canStatus && ['APPROVED', 'SUSPENDED'].includes(vendor.status) && <button type="button" className="btn btn-ghost btn-sm" onClick={() => setDialog('tier')}>Change tier</button>}
            {canStatus && vendor.status !== 'BLACKLISTED' && <button type="button" className="btn btn-danger btn-sm" onClick={() => setDialog('blacklist')}>Blacklist</button>}
            {canStatus && vendor.status === 'BLACKLISTED' && <button type="button" className="btn btn-primary btn-sm" onClick={() => setDialog('lift')}>Lift blacklist</button>}
            {!staff && vendor.vendorAdmin && vendor.status === 'REJECTED' && (
              <button type="button" className="btn btn-primary btn-sm" disabled={!vendor.canResubmit} onClick={() => setDialog('resubmit')}>Resubmit for review</button>
            )}
          </div>
        </div>
        {vendor.statusReason && ['REJECTED', 'SUSPENDED', 'BLACKLISTED'].includes(vendor.status) && (
          <Alert type={vendor.status === 'SUSPENDED' ? 'warning' : 'error'}>
            <strong>{vendor.status === 'REJECTED' ? 'Rejected: ' : vendor.status === 'SUSPENDED' ? 'Suspended: ' : 'Blacklisted: '}</strong>{vendor.statusReason}
          </Alert>
        )}
        {!staff && vendor.status === 'REJECTED' && !vendor.canResubmit && vendor.missingDocuments.length > 0 && (
          <Alert type="warning">Upload the missing required documents before you can resubmit.</Alert>
        )}
        {staff && vendor.status === 'PENDING' && vendor.missingDocuments.length > 0 && (
          <Alert type="warning">Required documents are still missing or rejected, so this vendor cannot be approved yet.</Alert>
        )}
      </section>

      <section className="card">
        <div className="tabs" role="tablist">
          {tabs.map(([key, label]) => (
            <button key={key} type="button" role="tab" aria-selected={tab === key} className={`tab ${tab === key ? 'active' : ''}`} onClick={() => setTab(key)}>{label}</button>
          ))}
        </div>
        {tab === 'profile' && <VendorProfilePanel key={`${vendor.agencyName}|${vendor.panNumber}|${vendor.gstNumber}|${vendor.status}`} vendor={vendor} scope={scope} canEdit={canEdit} lockKyc={lockKyc} onSaved={refreshAll} />}
        {tab === 'documents' && <VendorDocumentsPanel scope={scope} vendor={vendor} canEdit={canEdit} canReview={canReview} staff={staff} onChanged={refreshAll} />}
        {tab === 'bank' && <VendorBankPanel scope={scope} canEdit={canEdit} canReveal={staff && hasPermission('VENDOR_BANK_REVEAL')} />}
        {tab === 'agreements' && <VendorAgreementsPanel scope={scope} canManage={staff && hasPermission('VENDOR_AGREEMENT_MANAGE')} />}
        {tab === 'users' && <VendorUsersPanel scope={scope} canManage={canManageUsers} currentUserId={user.id} />}
        {tab === 'history' && <VendorHistoryPanel scope={scope} refreshKey={historyKey} />}
      </section>

      {dialog === 'approve' && (
        <TierDialog title="Approve vendor" intro={`Choose the empanelment tier for ${vendor.agencyName}. The agency is activated and notified.`} confirmLabel="Approve vendor" reasonRequired={false}
          onSubmit={async (tier) => { await vendorService.approve(vendor.id, tier); done('Vendor approved') }} onClose={() => setDialog(null)} />
      )}
      {dialog === 'tier' && (
        <TierDialog title="Change empanelment tier" intro={`Current tier: ${vendor.tier || 'none'}. The change and your reason are recorded in the history.`} confirmLabel="Change tier" currentTier={vendor.tier} reasonRequired
          onSubmit={async (tier, reason) => { await vendorService.changeTier(vendor.id, tier, reason); done('Tier changed') }} onClose={() => setDialog(null)} />
      )}
      {dialog === 'activate' && <ConfirmDialog title="Reactivate this vendor?" message={`${vendor.agencyName} and its users will be able to sign in and receive allocations again.`} confirmLabel="Reactivate" busy={busy} onConfirm={() => run(() => vendorService.activate(vendor.id), 'Vendor reactivated')} onCancel={() => setDialog(null)} />}
      {dialog === 'resubmit' && <ConfirmDialog title="Resubmit for review?" message="Your details and documents will be sent to the VMS team for another review." confirmLabel="Resubmit" busy={busy} onConfirm={() => run(() => scope.resubmit(), 'Resubmitted for review')} onCancel={() => setDialog(null)} />}
      {dialog === 'reject' && <ReasonDialog title="Reject registration" intro="The vendor sees this reason and can correct the details and resubmit." confirmLabel="Reject registration" onSubmit={async (r) => { await vendorService.reject(vendor.id, r); done('Vendor rejected') }} onClose={() => setDialog(null)} />}
      {dialog === 'suspend' && <ReasonDialog title="Suspend vendor" intro="All agency users are signed out and cannot sign in until the vendor is reactivated. No new allocations are made." confirmLabel="Suspend vendor" onSubmit={async (r) => { await vendorService.suspend(vendor.id, r); done('Vendor suspended') }} onClose={() => setDialog(null)} />}
      {dialog === 'blacklist' && <ReasonDialog title="Blacklist vendor" intro="Blacklisted vendors cannot sign in or receive allocations. The reason is recorded permanently." confirmLabel="Blacklist vendor" onSubmit={async (r) => { await vendorService.blacklist(vendor.id, r); done('Vendor blacklisted') }} onClose={() => setDialog(null)} />}
      {dialog === 'lift' && <ReasonDialog title="Lift blacklist" intro="The vendor becomes suspended and must be reactivated explicitly." confirmLabel="Lift blacklist" danger={false} onSubmit={async (r) => { await vendorService.liftBlacklist(vendor.id, r); done('Blacklist lifted') }} onClose={() => setDialog(null)} />}
    </>
  )
}
