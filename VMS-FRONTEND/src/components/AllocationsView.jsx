import React, { useState, useEffect } from 'react';
import api from '../api/client';
import { useAuth } from '../context/AuthContext';
import { FileCheck, Plus, Check, X, Calendar, AlertCircle, Clock, ShieldCheck } from 'lucide-react';

export default function AllocationsView() {
  const { user } = useAuth();
  const [allocations, setAllocations] = useState([]);
  const [requirements, setRequirements] = useState([]);
  const [vendors, setVendors] = useState([]);
  const [loading, setLoading] = useState(true);
  const [showAddModal, setShowAddModal] = useState(false);
  const [showDeclineModal, setShowDeclineModal] = useState(false);
  const [selectedAlloc, setSelectedAlloc] = useState(null);
  const [declineReason, setDeclineReason] = useState('');

  const [formData, setFormData] = useState({
    requirementId: '',
    vendorId: '',
    submissionDeadline: new Date(Date.now() + 14 * 86400000).toISOString().split('T')[0],
    submissionCap: 5,
  });

  const fetchData = async () => {
    try {
      const [resAlloc, resReq, resVend] = await Promise.all([
        api.get('/allocations'),
        api.get('/requirements'),
        api.get('/vendors')
      ]);

      if (resAlloc.success && resAlloc.data) setAllocations(resAlloc.data);
      if (resReq.success && resReq.data) {
        // Only APPROVED or ALLOCATED requirements can be allocated (Rule 5)
        const eligibleReqs = resReq.data.filter(r => r.status === 'APPROVED' || r.status === 'ALLOCATED');
        setRequirements(eligibleReqs);
        if (eligibleReqs.length > 0 && !formData.requirementId) {
          setFormData(prev => ({ ...prev, requirementId: eligibleReqs[0].id }));
        }
      }
      if (resVend.success && resVend.data) {
        // Only APPROVED vendors can receive allocations (Rule 4)
        const eligibleVendors = resVend.data.filter(v => v.status === 'APPROVED');
        setVendors(eligibleVendors);
        if (eligibleVendors.length > 0 && !formData.vendorId) {
          setFormData(prev => ({ ...prev, vendorId: eligibleVendors[0].id }));
        }
      }
    } catch (err) {
      console.error(err);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    fetchData();
  }, []);

  const handleCreateAllocation = async (e) => {
    e.preventDefault();
    try {
      const reqObj = requirements.find(r => r.id === Number(formData.requirementId));
      const vendObj = vendors.find(v => v.id === Number(formData.vendorId));

      const payload = {
        requirementId: Number(formData.requirementId),
        requirementTitle: reqObj?.title,
        vendorId: Number(formData.vendorId),
        vendorName: vendObj?.agencyName,
        submissionDeadline: formData.submissionDeadline,
        submissionCap: Number(formData.submissionCap),
      };

      await api.post('/allocations', payload);
      setShowAddModal(false);
      fetchData();
    } catch (err) {
      alert(err.response?.data?.message || 'Failed to allocate requirement');
    }
  };

  const handleStatusUpdate = async (allocId, status, reason = '') => {
    try {
      await api.patch(`/allocations/${allocId}/status`, { status, reason });
      setShowDeclineModal(false);
      setSelectedAlloc(null);
      setDeclineReason('');
      fetchData();
    } catch (err) {
      alert(err.response?.data?.message || 'Failed to update status');
    }
  };

  return (
    <div className="space-y-6 animate-fade-in">
      {/* Header */}
      <div className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-4 bg-white p-5 rounded-xl border border-slate-200">
        <div>
          <h2 className="text-lg font-bold text-slate-900 flex items-center gap-2">
            <FileCheck className="w-5 h-5 text-blue-600" />
            Vendor Allocations (M5)
          </h2>
          <p className="text-xs text-slate-500 mt-0.5">
            Rule 4 & 5: Distribute approved jobs to eligible staffing agencies with SLA deadlines and profile caps.
          </p>
        </div>

        <button
          onClick={() => setShowAddModal(true)}
          className="flex items-center space-x-1.5 bg-blue-600 hover:bg-blue-700 text-white px-3.5 py-1.5 rounded-lg text-xs font-semibold shadow-xs transition-colors"
        >
          <Plus className="w-4 h-4" />
          <span>New Allocation</span>
        </button>
      </div>

      {/* Allocations Table */}
      <div className="bg-white rounded-xl border border-slate-200 overflow-hidden shadow-xs">
        <div className="overflow-x-auto">
          <table className="w-full text-left text-xs">
            <thead className="bg-slate-50 text-slate-500 uppercase tracking-wider font-semibold border-b border-slate-200">
              <tr>
                <th className="py-3 px-4">Requirement Title</th>
                <th className="py-3 px-4">Assigned Vendor</th>
                <th className="py-3 px-4">Submission Deadline</th>
                <th className="py-3 px-4">Profile Cap</th>
                <th className="py-3 px-4">Status</th>
                <th className="py-3 px-4 text-right">Vendor Response</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100">
              {loading ? (
                <tr><td colSpan="6" className="p-8 text-center text-slate-400">Loading allocations...</td></tr>
              ) : allocations.length === 0 ? (
                <tr><td colSpan="6" className="p-8 text-center text-slate-400">No active allocations found.</td></tr>
              ) : (
                allocations.map((alloc) => (
                  <tr key={alloc.id} className="hover:bg-slate-50/70 transition-colors">
                    <td className="py-3.5 px-4 font-semibold text-slate-900">
                      {alloc.requirementTitle}
                    </td>

                    <td className="py-3.5 px-4 text-slate-700 font-medium">
                      {alloc.vendorName}
                    </td>

                    <td className="py-3.5 px-4 text-slate-600">
                      <div className="flex items-center gap-1.5">
                        <Calendar className="w-3.5 h-3.5 text-slate-400" />
                        <span>{alloc.submissionDeadline || 'No deadline'}</span>
                      </div>
                    </td>

                    <td className="py-3.5 px-4 text-slate-600">
                      <span className="font-semibold text-slate-800">{alloc.submissionCap}</span> candidates max
                    </td>

                    <td className="py-3.5 px-4">
                      <span className={`badge badge-${alloc.status.toLowerCase()}`}>
                        {alloc.status}
                      </span>
                    </td>

                    <td className="py-3.5 px-4 text-right space-x-2">
                      {alloc.status === 'OFFERED' && (
                        <>
                          <button
                            onClick={() => handleStatusUpdate(alloc.id, 'ACCEPTED')}
                            className="inline-flex items-center gap-1 px-2.5 py-1 bg-emerald-50 text-emerald-700 hover:bg-emerald-100 rounded border border-emerald-200 text-xs font-semibold"
                          >
                            <Check className="w-3.5 h-3.5" /> Accept
                          </button>
                          <button
                            onClick={() => { setSelectedAlloc(alloc); setShowDeclineModal(true); }}
                            className="inline-flex items-center gap-1 px-2.5 py-1 bg-rose-50 text-rose-700 hover:bg-rose-100 rounded border border-rose-200 text-xs font-semibold"
                          >
                            <X className="w-3.5 h-3.5" /> Decline
                          </button>
                        </>
                      )}
                      {alloc.status === 'ACCEPTED' && (
                        <span className="text-[11px] text-emerald-600 font-semibold flex items-center justify-end gap-1">
                          <ShieldCheck className="w-3.5 h-3.5" /> Accepted & Active
                        </span>
                      )}
                      {alloc.status === 'DECLINED' && (
                        <span className="text-[11px] text-rose-600 font-medium">
                          Declined: {alloc.declineReason || 'No reason'}
                        </span>
                      )}
                    </td>
                  </tr>
                ))
              )}
            </tbody>
          </table>
        </div>
      </div>

      {/* Create Allocation Modal */}
      {showAddModal && (
        <div className="fixed inset-0 bg-slate-900/50 backdrop-blur-xs flex items-center justify-center p-4 z-50 animate-fade-in">
          <div className="bg-white rounded-xl shadow-xl max-w-md w-full p-6 border border-slate-200">
            <div className="flex justify-between items-center mb-4">
              <h3 className="font-bold text-slate-900 text-base">Allocate Job to Vendor</h3>
              <button onClick={() => setShowAddModal(false)} className="text-slate-400 hover:text-slate-600">
                <X className="w-5 h-5" />
              </button>
            </div>

            <form onSubmit={handleCreateAllocation} className="space-y-3.5 text-xs">
              <div>
                <label className="block font-semibold text-slate-700 mb-1">Approved Requirement *</label>
                <select
                  required
                  value={formData.requirementId}
                  onChange={e => setFormData({ ...formData, requirementId: e.target.value })}
                  className="w-full px-3 py-2 border rounded-lg focus:ring-2 focus:ring-blue-500 focus:outline-none"
                >
                  {requirements.map(r => (
                    <option key={r.id} value={r.id}>{r.title} ({r.clientName})</option>
                  ))}
                </select>
              </div>

              <div>
                <label className="block font-semibold text-slate-700 mb-1">Select Staffing Agency *</label>
                <select
                  required
                  value={formData.vendorId}
                  onChange={e => setFormData({ ...formData, vendorId: e.target.value })}
                  className="w-full px-3 py-2 border rounded-lg focus:ring-2 focus:ring-blue-500 focus:outline-none"
                >
                  {vendors.map(v => (
                    <option key={v.id} value={v.id}>{v.agencyName} ({v.tier} Tier)</option>
                  ))}
                </select>
              </div>

              <div className="grid grid-cols-2 gap-3">
                <div>
                  <label className="block font-semibold text-slate-700 mb-1">Submission Deadline *</label>
                  <input
                    required
                    type="date"
                    value={formData.submissionDeadline}
                    onChange={e => setFormData({ ...formData, submissionDeadline: e.target.value })}
                    className="w-full px-3 py-2 border rounded-lg focus:ring-2 focus:ring-blue-500 focus:outline-none"
                  />
                </div>
                <div>
                  <label className="block font-semibold text-slate-700 mb-1">Submission Cap</label>
                  <input
                    type="number"
                    min="1"
                    max="50"
                    value={formData.submissionCap}
                    onChange={e => setFormData({ ...formData, submissionCap: e.target.value })}
                    className="w-full px-3 py-2 border rounded-lg focus:ring-2 focus:ring-blue-500 focus:outline-none"
                  />
                </div>
              </div>

              <div className="flex justify-end gap-2 pt-4 border-t border-slate-100">
                <button
                  type="button"
                  onClick={() => setShowAddModal(false)}
                  className="px-4 py-2 border border-slate-200 text-slate-600 rounded-lg font-medium hover:bg-slate-50"
                >
                  Cancel
                </button>
                <button
                  type="submit"
                  className="px-4 py-2 bg-blue-600 text-white rounded-lg font-semibold hover:bg-blue-700"
                >
                  Confirm Allocation
                </button>
              </div>
            </form>
          </div>
        </div>
      )}

      {/* Decline Modal */}
      {showDeclineModal && selectedAlloc && (
        <div className="fixed inset-0 bg-slate-900/50 backdrop-blur-xs flex items-center justify-center p-4 z-50 animate-fade-in">
          <div className="bg-white rounded-xl shadow-xl max-w-sm w-full p-6 border border-slate-200">
            <h3 className="font-bold text-slate-900 text-base mb-1">Decline Allocation</h3>
            <p className="text-xs text-slate-500 mb-4">
              State the reason for declining <strong>{selectedAlloc.requirementTitle}</strong>.
            </p>

            <div className="mb-4">
              <label className="block text-xs font-semibold text-slate-700 mb-1">Reason (e.g. Bandwidth, Niche stack)</label>
              <textarea
                rows="3"
                value={declineReason}
                onChange={e => setDeclineReason(e.target.value)}
                placeholder="Reason for declining allocation..."
                className="w-full text-xs p-2.5 border rounded-lg focus:ring-2 focus:ring-rose-500 focus:outline-none"
              ></textarea>
            </div>

            <div className="flex justify-end gap-2">
              <button
                onClick={() => setShowDeclineModal(false)}
                className="px-3 py-1.5 border border-slate-200 text-slate-600 text-xs rounded-lg font-medium hover:bg-slate-50"
              >
                Cancel
              </button>
              <button
                onClick={() => handleStatusUpdate(selectedAlloc.id, 'DECLINED', declineReason)}
                className="px-3 py-1.5 bg-rose-600 text-white text-xs rounded-lg font-semibold hover:bg-rose-700"
              >
                Confirm Decline
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
