import React, { useState, useEffect } from 'react';
import api from '../api/client';
import { useAuth } from '../context/AuthContext';
import { Briefcase, Plus, Check, X, Search, MapPin, IndianRupee, Clock, AlertCircle } from 'lucide-react';

export default function RequirementsView() {
  const { user } = useAuth();
  const [requirements, setRequirements] = useState([]);
  const [clients, setClients] = useState([]);
  const [loading, setLoading] = useState(true);
  const [searchTerm, setSearchTerm] = useState('');
  const [showAddModal, setShowAddModal] = useState(false);
  const [showApprovalModal, setShowApprovalModal] = useState(false);
  const [selectedReq, setSelectedReq] = useState(null);
  const [rejectReason, setRejectReason] = useState('');

  const [formData, setFormData] = useState({
    title: '',
    description: '',
    clientId: '',
    clientName: '',
    mandatorySkills: '',
    optionalSkills: '',
    minExperience: 3,
    maxExperience: 7,
    minBudget: 1500000,
    maxBudget: 2500000,
    location: 'Bangalore (Hybrid)',
    workMode: 'HYBRID',
    openings: 2,
    noticePeriodDays: 30,
  });

  const fetchRequirements = async () => {
    try {
      const [resReqs, resClients] = await Promise.all([
        api.get('/requirements'),
        api.get('/clients')
      ]);
      if (resReqs.success && resReqs.data) setRequirements(resReqs.data);
      if (resClients.success && resClients.data) {
        setClients(resClients.data.filter(c => c.status === 'APPROVED'));
        if (resClients.data.length > 0 && !formData.clientId) {
          setFormData(prev => ({
            ...prev,
            clientId: resClients.data[0].id,
            clientName: resClients.data[0].companyName
          }));
        }
      }
    } catch (err) {
      console.error(err);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    fetchRequirements();
  }, []);

  const handleCreateRequirement = async (e) => {
    e.preventDefault();
    try {
      const selectedClientObj = clients.find(c => c.id === Number(formData.clientId));
      const payload = {
        ...formData,
        clientId: Number(formData.clientId),
        clientName: selectedClientObj ? selectedClientObj.companyName : formData.clientName,
        minExperience: Number(formData.minExperience),
        maxExperience: Number(formData.maxExperience),
        minBudget: Number(formData.minBudget),
        maxBudget: Number(formData.maxBudget),
        openings: Number(formData.openings),
      };

      await api.post('/requirements', payload);
      setShowAddModal(false);
      fetchRequirements();
    } catch (err) {
      alert(err.response?.data?.message || 'Failed to create requirement');
    }
  };

  const handleUpdateStatus = async (status) => {
    if (!selectedReq) return;
    try {
      await api.patch(`/requirements/${selectedReq.id}/status`, {
        status,
        reason: rejectReason
      });
      setShowApprovalModal(false);
      setSelectedReq(null);
      setRejectReason('');
      fetchRequirements();
    } catch (err) {
      alert(err.response?.data?.message || 'Failed to update requirement status');
    }
  };

  const filtered = requirements.filter(r =>
    r.title.toLowerCase().includes(searchTerm.toLowerCase()) ||
    r.clientName?.toLowerCase().includes(searchTerm.toLowerCase()) ||
    r.mandatorySkills?.toLowerCase().includes(searchTerm.toLowerCase())
  );

  return (
    <div className="space-y-6 animate-fade-in">
      {/* Header and Actions */}
      <div className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-4 bg-white p-5 rounded-xl border border-slate-200">
        <div>
          <h2 className="text-lg font-bold text-slate-900 flex items-center gap-2">
            <Briefcase className="w-5 h-5 text-indigo-600" />
            Hiring Requirements (M4)
          </h2>
          <p className="text-xs text-slate-500 mt-0.5">
            Client job descriptions, mandatory skills, budget benchmarks, and single/multi-level approvals.
          </p>
        </div>

        <div className="flex items-center space-x-3">
          <div className="relative">
            <Search className="w-4 h-4 text-slate-400 absolute left-3 top-2.5" />
            <input
              type="text"
              placeholder="Search jobs & skills..."
              value={searchTerm}
              onChange={(e) => setSearchTerm(e.target.value)}
              className="pl-9 pr-3 py-1.5 text-xs border border-slate-200 rounded-lg focus:outline-none focus:ring-2 focus:ring-indigo-500 w-48 sm:w-64"
            />
          </div>

          <button
            onClick={() => setShowAddModal(true)}
            className="flex items-center space-x-1.5 bg-indigo-600 hover:bg-indigo-700 text-white px-3.5 py-1.5 rounded-lg text-xs font-semibold shadow-xs transition-colors"
          >
            <Plus className="w-4 h-4" />
            <span>Create Requirement</span>
          </button>
        </div>
      </div>

      {/* Requirements List Grid */}
      <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
        {loading ? (
          <div className="col-span-2 bg-white p-12 text-center text-xs text-slate-400 rounded-xl border">Loading requirements...</div>
        ) : filtered.length === 0 ? (
          <div className="col-span-2 bg-white p-12 text-center text-xs text-slate-400 rounded-xl border">No hiring requirements found.</div>
        ) : (
          filtered.map((req) => (
            <div key={req.id} className="bg-white rounded-xl border border-slate-200 p-5 hover:border-indigo-300 transition-all flex flex-col justify-between">
              <div>
                <div className="flex justify-between items-start gap-2">
                  <div>
                    <span className="text-[11px] font-bold text-indigo-600 uppercase tracking-wider">{req.clientName}</span>
                    <h3 className="font-bold text-slate-900 text-sm mt-0.5">{req.title}</h3>
                  </div>
                  <span className={`badge badge-${req.status.toLowerCase()}`}>
                    {req.status?.replace('_', ' ')}
                  </span>
                </div>

                <p className="text-xs text-slate-600 mt-2 line-clamp-2 leading-relaxed">
                  {req.description}
                </p>

                {/* Skills tags */}
                <div className="flex flex-wrap gap-1 mt-3">
                  {req.mandatorySkills?.split(',').map((skill, idx) => (
                    <span key={idx} className="bg-slate-100 text-slate-700 text-[10px] font-semibold px-2 py-0.5 rounded">
                      {skill.trim()}
                    </span>
                  ))}
                </div>

                {/* Details & Metadata */}
                <div className="grid grid-cols-2 gap-2 mt-4 text-[11px] text-slate-500 pt-3 border-t border-slate-100">
                  <div className="flex items-center gap-1.5">
                    <Clock className="w-3.5 h-3.5 text-slate-400" />
                    <span>Exp: <strong>{req.minExperience} - {req.maxExperience} yrs</strong></span>
                  </div>
                  <div className="flex items-center gap-1.5">
                    <IndianRupee className="w-3.5 h-3.5 text-slate-400" />
                    <span>Budget: <strong>₹{(req.minBudget / 100000).toFixed(1)}L - ₹{(req.maxBudget / 100000).toFixed(1)}L</strong></span>
                  </div>
                  <div className="flex items-center gap-1.5">
                    <MapPin className="w-3.5 h-3.5 text-slate-400" />
                    <span>{req.location} ({req.workMode})</span>
                  </div>
                  <div className="flex items-center gap-1.5">
                    <Briefcase className="w-3.5 h-3.5 text-slate-400" />
                    <span>Openings: <strong>{req.openings} positions</strong></span>
                  </div>
                </div>
              </div>

              {/* Status & Approval Footer */}
              <div className="mt-4 pt-3 border-t border-slate-100 flex items-center justify-between text-xs">
                <span className="text-[11px] text-slate-400">
                  Posted: {new Date(req.createdAt).toLocaleDateString()}
                </span>

                {req.status === 'PENDING_APPROVAL' && (
                  <button
                    onClick={() => { setSelectedReq(req); setShowApprovalModal(true); }}
                    className="flex items-center gap-1 bg-indigo-50 hover:bg-indigo-100 text-indigo-700 px-3 py-1 rounded border border-indigo-200 text-xs font-semibold"
                  >
                    <Check className="w-3.5 h-3.5" /> Approve / Reject
                  </button>
                )}
                {req.status === 'APPROVED' && (
                  <span className="text-emerald-600 font-semibold text-xs flex items-center gap-1">
                    <Check className="w-3.5 h-3.5" /> Ready for Allocation
                  </span>
                )}
                {req.status === 'ALLOCATED' && (
                  <span className="text-blue-600 font-semibold text-xs">
                    Allocated to Vendors
                  </span>
                )}
              </div>
            </div>
          ))
        )}
      </div>

      {/* Create Requirement Modal */}
      {showAddModal && (
        <div className="fixed inset-0 bg-slate-900/50 backdrop-blur-xs flex items-center justify-center p-4 z-50 animate-fade-in">
          <div className="bg-white rounded-xl shadow-xl max-w-lg w-full p-6 border border-slate-200 max-h-[90vh] overflow-y-auto">
            <div className="flex justify-between items-center mb-4">
              <h3 className="font-bold text-slate-900 text-base">Create Hiring Requirement</h3>
              <button onClick={() => setShowAddModal(false)} className="text-slate-400 hover:text-slate-600">
                <X className="w-5 h-5" />
              </button>
            </div>

            <form onSubmit={handleCreateRequirement} className="space-y-3.5 text-xs">
              <div>
                <label className="block font-semibold text-slate-700 mb-1">Client Company *</label>
                <select
                  required
                  value={formData.clientId}
                  onChange={e => setFormData({ ...formData, clientId: e.target.value })}
                  className="w-full px-3 py-2 border rounded-lg focus:ring-2 focus:ring-indigo-500 focus:outline-none"
                >
                  {clients.map(c => (
                    <option key={c.id} value={c.id}>{c.companyName}</option>
                  ))}
                </select>
              </div>

              <div>
                <label className="block font-semibold text-slate-700 mb-1">Job Title *</label>
                <input
                  required
                  type="text"
                  placeholder="e.g. Senior Java Fullstack Engineer"
                  value={formData.title}
                  onChange={e => setFormData({ ...formData, title: e.target.value })}
                  className="w-full px-3 py-2 border rounded-lg focus:ring-2 focus:ring-indigo-500 focus:outline-none"
                />
              </div>

              <div>
                <label className="block font-semibold text-slate-700 mb-1">Job Description & Responsibilities *</label>
                <textarea
                  required
                  rows="3"
                  placeholder="Detailed job description, key deliverables, and team expectations..."
                  value={formData.description}
                  onChange={e => setFormData({ ...formData, description: e.target.value })}
                  className="w-full px-3 py-2 border rounded-lg focus:ring-2 focus:ring-indigo-500 focus:outline-none"
                ></textarea>
              </div>

              <div>
                <label className="block font-semibold text-slate-700 mb-1">Mandatory Skills (comma separated) *</label>
                <input
                  required
                  type="text"
                  placeholder="Java 21, Spring Boot, React, PostgreSQL"
                  value={formData.mandatorySkills}
                  onChange={e => setFormData({ ...formData, mandatorySkills: e.target.value })}
                  className="w-full px-3 py-2 border rounded-lg focus:ring-2 focus:ring-indigo-500 focus:outline-none"
                />
              </div>

              <div className="grid grid-cols-2 gap-3">
                <div>
                  <label className="block font-semibold text-slate-700 mb-1">Min Experience (Yrs) *</label>
                  <input
                    type="number"
                    value={formData.minExperience}
                    onChange={e => setFormData({ ...formData, minExperience: e.target.value })}
                    className="w-full px-3 py-2 border rounded-lg focus:ring-2 focus:ring-indigo-500 focus:outline-none"
                  />
                </div>
                <div>
                  <label className="block font-semibold text-slate-700 mb-1">Max Experience (Yrs) *</label>
                  <input
                    type="number"
                    value={formData.maxExperience}
                    onChange={e => setFormData({ ...formData, maxExperience: e.target.value })}
                    className="w-full px-3 py-2 border rounded-lg focus:ring-2 focus:ring-indigo-500 focus:outline-none"
                  />
                </div>
              </div>

              <div className="grid grid-cols-2 gap-3">
                <div>
                  <label className="block font-semibold text-slate-700 mb-1">Min Budget (CTC ₹) *</label>
                  <input
                    type="number"
                    step="50000"
                    value={formData.minBudget}
                    onChange={e => setFormData({ ...formData, minBudget: e.target.value })}
                    className="w-full px-3 py-2 border rounded-lg focus:ring-2 focus:ring-indigo-500 focus:outline-none"
                  />
                </div>
                <div>
                  <label className="block font-semibold text-slate-700 mb-1">Max Budget (CTC ₹) *</label>
                  <input
                    type="number"
                    step="50000"
                    value={formData.maxBudget}
                    onChange={e => setFormData({ ...formData, maxBudget: e.target.value })}
                    className="w-full px-3 py-2 border rounded-lg focus:ring-2 focus:ring-indigo-500 focus:outline-none"
                  />
                </div>
              </div>

              <div className="grid grid-cols-3 gap-3">
                <div>
                  <label className="block font-semibold text-slate-700 mb-1">Location</label>
                  <input
                    type="text"
                    value={formData.location}
                    onChange={e => setFormData({ ...formData, location: e.target.value })}
                    className="w-full px-3 py-2 border rounded-lg focus:ring-2 focus:ring-indigo-500 focus:outline-none"
                  />
                </div>
                <div>
                  <label className="block font-semibold text-slate-700 mb-1">Work Mode</label>
                  <select
                    value={formData.workMode}
                    onChange={e => setFormData({ ...formData, workMode: e.target.value })}
                    className="w-full px-3 py-2 border rounded-lg focus:ring-2 focus:ring-indigo-500 focus:outline-none"
                  >
                    <option value="REMOTE">Remote</option>
                    <option value="HYBRID">Hybrid</option>
                    <option value="ONSITE">Onsite</option>
                  </select>
                </div>
                <div>
                  <label className="block font-semibold text-slate-700 mb-1">Openings</label>
                  <input
                    type="number"
                    min="1"
                    value={formData.openings}
                    onChange={e => setFormData({ ...formData, openings: e.target.value })}
                    className="w-full px-3 py-2 border rounded-lg focus:ring-2 focus:ring-indigo-500 focus:outline-none"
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
                  className="px-4 py-2 bg-indigo-600 text-white rounded-lg font-semibold hover:bg-indigo-700"
                >
                  Submit for Approval
                </button>
              </div>
            </form>
          </div>
        </div>
      )}

      {/* Approval Modal */}
      {showApprovalModal && selectedReq && (
        <div className="fixed inset-0 bg-slate-900/50 backdrop-blur-xs flex items-center justify-center p-4 z-50 animate-fade-in">
          <div className="bg-white rounded-xl shadow-xl max-w-sm w-full p-6 border border-slate-200">
            <h3 className="font-bold text-slate-900 text-base mb-1">Authorize Requirement</h3>
            <p className="text-xs text-slate-500 mb-4">
              Approving <strong>{selectedReq.title}</strong> for {selectedReq.clientName}.
            </p>

            <div className="mb-4">
              <label className="block text-xs font-semibold text-slate-700 mb-1">Review Comments</label>
              <textarea
                rows="3"
                placeholder="Comments or rejection reason if turning down..."
                value={rejectReason}
                onChange={e => setRejectReason(e.target.value)}
                className="w-full text-xs p-2.5 border rounded-lg focus:ring-2 focus:ring-indigo-500 focus:outline-none"
              ></textarea>
            </div>

            <div className="flex justify-end gap-2">
              <button
                onClick={() => setShowApprovalModal(false)}
                className="px-3 py-1.5 border border-slate-200 text-slate-600 text-xs rounded-lg font-medium hover:bg-slate-50"
              >
                Cancel
              </button>
              <button
                onClick={() => handleUpdateStatus('REJECTED')}
                className="px-3 py-1.5 bg-red-600 text-white text-xs rounded-lg font-semibold hover:bg-red-700"
              >
                Reject
              </button>
              <button
                onClick={() => handleUpdateStatus('APPROVED')}
                className="px-3.5 py-1.5 bg-indigo-600 text-white text-xs rounded-lg font-semibold hover:bg-indigo-700"
              >
                Approve Requirement
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
