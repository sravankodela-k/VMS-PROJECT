import React, { useState, useEffect } from 'react';
import api from '../api/client';
import { useAuth } from '../context/AuthContext';
import { UserCheck, Plus, Send, Search, CheckCircle, FileText, Mail, Phone, Clock, IndianRupee, X } from 'lucide-react';

export default function CandidatesView() {
  const { user } = useAuth();
  const [candidates, setCandidates] = useState([]);
  const [allocations, setAllocations] = useState([]);
  const [submissions, setSubmissions] = useState([]);
  const [loading, setLoading] = useState(true);
  const [searchTerm, setSearchTerm] = useState('');
  const [showAddModal, setShowAddModal] = useState(false);
  const [showSubmitModal, setShowSubmitModal] = useState(false);
  const [selectedCand, setSelectedCand] = useState(null);
  const [selectedAllocId, setSelectedAllocId] = useState('');

  const [formData, setFormData] = useState({
    fullName: '',
    email: '',
    phone: '',
    totalExperienceYears: 5.0,
    currentCtc: 1500000,
    expectedCtc: 2000000,
    noticePeriodDays: 30,
    skills: '',
    location: 'Bangalore',
    consentGiven: true,
  });

  const fetchData = async () => {
    try {
      const [resCands, resAllocs, resSubs] = await Promise.all([
        api.get('/candidates'),
        api.get('/allocations'),
        api.get('/submissions')
      ]);

      if (resCands.success && resCands.data) setCandidates(resCands.data);
      if (resAllocs.success && resAllocs.data) {
        // Rule 7: Can only submit against ACCEPTED allocations
        const accepted = resAllocs.data.filter(a => a.status === 'ACCEPTED');
        setAllocations(accepted);
        if (accepted.length > 0 && !selectedAllocId) {
          setSelectedAllocId(accepted[0].id);
        }
      }
      if (resSubs.success && resSubs.data) setSubmissions(resSubs.data);
    } catch (err) {
      console.error(err);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    fetchData();
  }, []);

  const handleCreateCandidate = async (e) => {
    e.preventDefault();
    if (!formData.consentGiven) {
      alert('Candidate consent must be obtained before profile registration (Rule 8)');
      return;
    }

    try {
      const payload = {
        ...formData,
        vendorId: user?.organizationId || 1,
        recruiterId: user?.id,
        totalExperienceYears: Number(formData.totalExperienceYears),
        currentCtc: Number(formData.currentCtc),
        expectedCtc: Number(formData.expectedCtc),
        noticePeriodDays: Number(formData.noticePeriodDays),
      };

      await api.post('/candidates', payload);
      setShowAddModal(false);
      fetchData();
    } catch (err) {
      alert(err.response?.data?.message || 'Failed to register candidate');
    }
  };

  const handleSubmitToJob = async () => {
    if (!selectedCand || !selectedAllocId) return;
    const alloc = allocations.find(a => a.id === Number(selectedAllocId));
    if (!alloc) return;

    try {
      const payload = {
        candidateId: selectedCand.id,
        candidateName: selectedCand.fullName,
        candidateEmail: selectedCand.email,
        requirementId: alloc.requirementId,
        requirementTitle: alloc.requirementTitle,
        vendorId: alloc.vendorId,
        vendorName: alloc.vendorName,
        recruiterId: user?.id,
      };

      await api.post('/submissions', payload);
      setShowSubmitModal(false);
      setSelectedCand(null);
      fetchData();
      alert('Candidate submitted successfully to ' + alloc.requirementTitle);
    } catch (err) {
      alert(err.response?.data?.message || 'Submission failed');
    }
  };

  const filteredCandidates = candidates.filter(c =>
    c.fullName.toLowerCase().includes(searchTerm.toLowerCase()) ||
    c.email.toLowerCase().includes(searchTerm.toLowerCase()) ||
    c.skills?.toLowerCase().includes(searchTerm.toLowerCase())
  );

  return (
    <div className="space-y-6 animate-fade-in">
      {/* Header and Controls */}
      <div className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-4 bg-white p-5 rounded-xl border border-slate-200">
        <div>
          <h2 className="text-lg font-bold text-slate-900 flex items-center gap-2">
            <UserCheck className="w-5 h-5 text-purple-600" />
            Candidate Sourcing & Submissions (M6)
          </h2>
          <p className="text-xs text-slate-500 mt-0.5">
            Rule 7, 8, 9 & 10: Mandatory candidate consent, duplicate prevention, and submission against accepted allocations.
          </p>
        </div>

        <div className="flex items-center space-x-3">
          <div className="relative">
            <Search className="w-4 h-4 text-slate-400 absolute left-3 top-2.5" />
            <input
              type="text"
              placeholder="Search candidate profiles..."
              value={searchTerm}
              onChange={(e) => setSearchTerm(e.target.value)}
              className="pl-9 pr-3 py-1.5 text-xs border border-slate-200 rounded-lg focus:outline-none focus:ring-2 focus:ring-purple-500 w-48 sm:w-64"
            />
          </div>

          <button
            onClick={() => setShowAddModal(true)}
            className="flex items-center space-x-1.5 bg-purple-600 hover:bg-purple-700 text-white px-3.5 py-1.5 rounded-lg text-xs font-semibold shadow-xs transition-colors"
          >
            <Plus className="w-4 h-4" />
            <span>Create Candidate</span>
          </button>
        </div>
      </div>

      {/* Candidate Cards Grid */}
      <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-4">
        {loading ? (
          <div className="col-span-3 bg-white p-12 text-center text-xs text-slate-400 rounded-xl border">Loading candidate database...</div>
        ) : filteredCandidates.length === 0 ? (
          <div className="col-span-3 bg-white p-12 text-center text-xs text-slate-400 rounded-xl border">No candidate profiles registered yet.</div>
        ) : (
          filteredCandidates.map((cand) => {
            const candSubmissions = submissions.filter(s => s.candidateId === cand.id);

            return (
              <div key={cand.id} className="bg-white rounded-xl border border-slate-200 p-5 hover:border-purple-300 transition-all flex flex-col justify-between">
                <div>
                  <div className="flex justify-between items-start gap-2">
                    <div>
                      <h3 className="font-bold text-slate-900 text-sm">{cand.fullName}</h3>
                      <div className="flex items-center gap-2 text-[11px] text-slate-500 mt-0.5">
                        <span className="flex items-center gap-1"><Mail className="w-3 h-3 text-slate-400" /> {cand.email}</span>
                      </div>
                    </div>
                    {cand.consentGiven && (
                      <span className="bg-emerald-50 text-emerald-700 text-[10px] font-semibold px-2 py-0.5 rounded-full border border-emerald-200 flex items-center gap-1">
                        <CheckCircle className="w-3 h-3" /> Consent Verified
                      </span>
                    )}
                  </div>

                  {/* Skills badges */}
                  <div className="flex flex-wrap gap-1 mt-3">
                    {cand.skills?.split(',').map((skill, idx) => (
                      <span key={idx} className="bg-slate-100 text-slate-700 text-[10px] font-semibold px-2 py-0.5 rounded">
                        {skill.trim()}
                      </span>
                    ))}
                  </div>

                  {/* Career & CTC stats */}
                  <div className="grid grid-cols-2 gap-2 mt-4 text-[11px] text-slate-600 bg-slate-50 p-2.5 rounded-lg border border-slate-100">
                    <div>Exp: <strong>{cand.totalExperienceYears} yrs</strong></div>
                    <div>Notice: <strong>{cand.noticePeriodDays} days</strong></div>
                    <div>Current: <strong>₹{(cand.currentCtc / 100000).toFixed(1)} LPA</strong></div>
                    <div>Expected: <strong>₹{(cand.expectedCtc / 100000).toFixed(1)} LPA</strong></div>
                  </div>

                  {/* Current Active Submissions */}
                  {candSubmissions.length > 0 && (
                    <div className="mt-3 pt-2 border-t border-slate-100">
                      <p className="text-[10px] font-bold text-slate-400 uppercase tracking-wider mb-1">Active Submissions</p>
                      {candSubmissions.map(sub => (
                        <div key={sub.id} className="flex justify-between items-center text-[11px] py-1">
                          <span className="text-slate-700 truncate max-w-[150px] font-medium">{sub.requirementTitle}</span>
                          <span className={`badge badge-${sub.status.toLowerCase()}`}>
                            {sub.status?.replace('_', ' ')}
                          </span>
                        </div>
                      ))}
                    </div>
                  )}
                </div>

                {/* Footer Action */}
                <div className="mt-4 pt-3 border-t border-slate-100 flex items-center justify-between">
                  <span className="text-[11px] text-blue-600 font-medium flex items-center gap-1">
                    <FileText className="w-3.5 h-3.5" /> Resume on file
                  </span>

                  <button
                    onClick={() => { setSelectedCand(cand); setShowSubmitModal(true); }}
                    className="flex items-center gap-1 bg-purple-50 hover:bg-purple-100 text-purple-700 px-3 py-1 rounded border border-purple-200 text-xs font-semibold transition-colors"
                  >
                    <Send className="w-3 h-3" /> Submit to Job
                  </button>
                </div>
              </div>
            );
          })
        )}
      </div>

      {/* Add Candidate Modal */}
      {showAddModal && (
        <div className="fixed inset-0 bg-slate-900/50 backdrop-blur-xs flex items-center justify-center p-4 z-50 animate-fade-in">
          <div className="bg-white rounded-xl shadow-xl max-w-md w-full p-6 border border-slate-200 max-h-[90vh] overflow-y-auto">
            <div className="flex justify-between items-center mb-4">
              <h3 className="font-bold text-slate-900 text-base">Create Candidate Profile</h3>
              <button onClick={() => setShowAddModal(false)} className="text-slate-400 hover:text-slate-600">
                <X className="w-5 h-5" />
              </button>
            </div>

            <form onSubmit={handleCreateCandidate} className="space-y-3.5 text-xs">
              <div>
                <label className="block font-semibold text-slate-700 mb-1">Full Name *</label>
                <input
                  required
                  type="text"
                  placeholder="Candidate Legal Name"
                  value={formData.fullName}
                  onChange={e => setFormData({ ...formData, fullName: e.target.value })}
                  className="w-full px-3 py-2 border rounded-lg focus:ring-2 focus:ring-purple-500 focus:outline-none"
                />
              </div>

              <div className="grid grid-cols-2 gap-3">
                <div>
                  <label className="block font-semibold text-slate-700 mb-1">Email Address *</label>
                  <input
                    required
                    type="email"
                    placeholder="candidate@email.com"
                    value={formData.email}
                    onChange={e => setFormData({ ...formData, email: e.target.value })}
                    className="w-full px-3 py-2 border rounded-lg focus:ring-2 focus:ring-purple-500 focus:outline-none"
                  />
                </div>
                <div>
                  <label className="block font-semibold text-slate-700 mb-1">Phone Number</label>
                  <input
                    type="text"
                    placeholder="+91 98111 22334"
                    value={formData.phone}
                    onChange={e => setFormData({ ...formData, phone: e.target.value })}
                    className="w-full px-3 py-2 border rounded-lg focus:ring-2 focus:ring-purple-500 focus:outline-none"
                  />
                </div>
              </div>

              <div>
                <label className="block font-semibold text-slate-700 mb-1">Key Skills (comma separated) *</label>
                <input
                  required
                  type="text"
                  placeholder="e.g. Java, Spring Boot, React, Microservices"
                  value={formData.skills}
                  onChange={e => setFormData({ ...formData, skills: e.target.value })}
                  className="w-full px-3 py-2 border rounded-lg focus:ring-2 focus:ring-purple-500 focus:outline-none"
                />
              </div>

              <div className="grid grid-cols-2 gap-3">
                <div>
                  <label className="block font-semibold text-slate-700 mb-1">Experience (Years)</label>
                  <input
                    type="number"
                    step="0.5"
                    value={formData.totalExperienceYears}
                    onChange={e => setFormData({ ...formData, totalExperienceYears: e.target.value })}
                    className="w-full px-3 py-2 border rounded-lg focus:ring-2 focus:ring-purple-500 focus:outline-none"
                  />
                </div>
                <div>
                  <label className="block font-semibold text-slate-700 mb-1">Notice Period (Days)</label>
                  <input
                    type="number"
                    value={formData.noticePeriodDays}
                    onChange={e => setFormData({ ...formData, noticePeriodDays: e.target.value })}
                    className="w-full px-3 py-2 border rounded-lg focus:ring-2 focus:ring-purple-500 focus:outline-none"
                  />
                </div>
              </div>

              <div className="grid grid-cols-2 gap-3">
                <div>
                  <label className="block font-semibold text-slate-700 mb-1">Current CTC (₹)</label>
                  <input
                    type="number"
                    step="50000"
                    value={formData.currentCtc}
                    onChange={e => setFormData({ ...formData, currentCtc: e.target.value })}
                    className="w-full px-3 py-2 border rounded-lg focus:ring-2 focus:ring-purple-500 focus:outline-none"
                  />
                </div>
                <div>
                  <label className="block font-semibold text-slate-700 mb-1">Expected CTC (₹)</label>
                  <input
                    type="number"
                    step="50000"
                    value={formData.expectedCtc}
                    onChange={e => setFormData({ ...formData, expectedCtc: e.target.value })}
                    className="w-full px-3 py-2 border rounded-lg focus:ring-2 focus:ring-purple-500 focus:outline-none"
                  />
                </div>
              </div>

              <div>
                <label className="block font-semibold text-slate-700 mb-1">Current Location</label>
                <input
                  type="text"
                  placeholder="Bangalore, India"
                  value={formData.location}
                  onChange={e => setFormData({ ...formData, location: e.target.value })}
                  className="w-full px-3 py-2 border rounded-lg focus:ring-2 focus:ring-purple-500 focus:outline-none"
                />
              </div>

              {/* Consent Checkbox - Business Rule 8 */}
              <div className="p-3 bg-purple-50/70 border border-purple-200 rounded-lg">
                <label className="flex items-start gap-2 cursor-pointer">
                  <input
                    type="checkbox"
                    checked={formData.consentGiven}
                    onChange={e => setFormData({ ...formData, consentGiven: e.target.checked })}
                    className="mt-0.5 rounded text-purple-600 focus:ring-purple-500"
                  />
                  <span className="text-[11px] text-purple-900 leading-tight">
                    <strong>Rule 8 Candidate Consent:</strong> I confirm that the candidate has explicitly consented to have their profile and resume submitted to client hiring requirements.
                  </span>
                </label>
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
                  className="px-4 py-2 bg-purple-600 text-white rounded-lg font-semibold hover:bg-purple-700"
                >
                  Save Profile
                </button>
              </div>
            </form>
          </div>
        </div>
      )}

      {/* Submit Candidate Modal */}
      {showSubmitModal && selectedCand && (
        <div className="fixed inset-0 bg-slate-900/50 backdrop-blur-xs flex items-center justify-center p-4 z-50 animate-fade-in">
          <div className="bg-white rounded-xl shadow-xl max-w-sm w-full p-6 border border-slate-200">
            <h3 className="font-bold text-slate-900 text-base mb-1">Submit Candidate to Allocation</h3>
            <p className="text-xs text-slate-500 mb-4">
              Submitting <strong>{selectedCand.fullName}</strong>.
            </p>

            <div className="mb-4">
              <label className="block text-xs font-semibold text-slate-700 mb-1">Select Active Allocation *</label>
              {allocations.length === 0 ? (
                <p className="text-xs text-rose-600 bg-rose-50 p-2 rounded border border-rose-200">
                  No accepted allocations available. Allocations must be accepted first before submissions.
                </p>
              ) : (
                <select
                  value={selectedAllocId}
                  onChange={e => setSelectedAllocId(e.target.value)}
                  className="w-full text-xs p-2.5 border rounded-lg focus:ring-2 focus:ring-purple-500 focus:outline-none"
                >
                  {allocations.map(a => (
                    <option key={a.id} value={a.id}>
                      {a.requirementTitle} — {a.vendorName} (Deadline: {a.submissionDeadline})
                    </option>
                  ))}
                </select>
              )}
            </div>

            <div className="flex justify-end gap-2">
              <button
                onClick={() => setShowSubmitModal(false)}
                className="px-3 py-1.5 border border-slate-200 text-slate-600 text-xs rounded-lg font-medium hover:bg-slate-50"
              >
                Cancel
              </button>
              <button
                disabled={allocations.length === 0}
                onClick={handleSubmitToJob}
                className="px-3.5 py-1.5 bg-purple-600 disabled:opacity-50 text-white text-xs rounded-lg font-semibold hover:bg-purple-700"
              >
                Confirm Submission
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
