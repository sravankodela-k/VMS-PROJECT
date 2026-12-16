import React, { useState, useEffect } from 'react';
import api from '../api/client';
import { useAuth } from '../context/AuthContext';
import { Award, Plus, Check, X, Calendar, IndianRupee, UserCheck, ShieldCheck, FileText, AlertCircle } from 'lucide-react';

export default function OffersAndJoiningView() {
  const { user } = useAuth();
  const [offers, setOffers] = useState([]);
  const [joinings, setJoinings] = useState([]);
  const [submissions, setSubmissions] = useState([]);
  const [loading, setLoading] = useState(true);
  const [showOfferModal, setShowOfferModal] = useState(false);
  const [showJoiningModal, setShowJoiningModal] = useState(false);
  const [selectedOffer, setSelectedOffer] = useState(null);
  const [selectedJoining, setSelectedJoining] = useState(null);

  const [offerForm, setOfferForm] = useState({
    submissionId: '',
    designation: 'Senior Software Engineer',
    ctc: 2200000,
    joiningDate: new Date(Date.now() + 15 * 86400000).toISOString().split('T')[0],
  });

  const [confirmJoiningForm, setConfirmJoiningForm] = useState({
    actualJoiningDate: new Date().toISOString().split('T')[0],
    bgvStatus: 'VERIFIED',
    notes: 'Completed onboarding documentation and ID badge generation.',
  });

  const fetchData = async () => {
    try {
      const [resOffers, resJoinings, resSubs] = await Promise.all([
        api.get('/offers'),
        api.get('/joinings'),
        api.get('/submissions')
      ]);

      if (resOffers.success && resOffers.data) setOffers(resOffers.data);
      if (resJoinings.success && resJoinings.data) setJoinings(resJoinings.data);
      if (resSubs.success && resSubs.data) {
        // Submissions that passed interview
        const eligible = resSubs.data.filter(s => s.status === 'INTERVIEW_PASSED' || s.status === 'SELECTED' || s.status === 'SHORTLISTED');
        setSubmissions(eligible);
        if (eligible.length > 0 && !offerForm.submissionId) {
          setOfferForm(prev => ({ ...prev, submissionId: eligible[0].id }));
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

  const handleCreateOffer = async (e) => {
    e.preventDefault();
    try {
      const sub = submissions.find(s => s.id === Number(offerForm.submissionId));
      const payload = {
        submissionId: Number(offerForm.submissionId),
        candidateName: sub?.candidateName,
        clientName: user?.organizationName || 'Acme Technologies',
        designation: offerForm.designation,
        ctc: Number(offerForm.ctc),
        joiningDate: offerForm.joiningDate,
      };

      await api.post('/offers', payload);
      setShowOfferModal(false);
      fetchData();
      alert('Offer letter generated and submitted for approval');
    } catch (err) {
      alert(err.response?.data?.message || 'Offer creation failed');
    }
  };

  const handleOfferStatus = async (offerId, status) => {
    try {
      await api.patch(`/offers/${offerId}/status`, { status });
      fetchData();
    } catch (err) {
      alert(err.response?.data?.message || 'Failed to update offer');
    }
  };

  const handleInitiateJoining = async (offerId) => {
    try {
      await api.post(`/joinings/from-offer/${offerId}`);
      fetchData();
      alert('Onboarding record initiated');
    } catch (err) {
      alert(err.response?.data?.message || 'Failed to initiate onboarding');
    }
  };

  const handleConfirmJoining = async (e) => {
    e.preventDefault();
    if (!selectedJoining) return;

    try {
      await api.patch(`/joinings/${selectedJoining.id}/confirm`, confirmJoiningForm);
      setShowJoiningModal(false);
      setSelectedJoining(null);
      fetchData();
      alert('Candidate confirmed as JOINED! Invoice is now eligible to be generated.');
    } catch (err) {
      alert(err.response?.data?.message || 'Confirmation failed');
    }
  };

  return (
    <div className="space-y-8 animate-fade-in">
      {/* SECTION 1: SELECTIONS & OFFERS (M9) */}
      <div className="space-y-4">
        <div className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-4 bg-white p-5 rounded-xl border border-slate-200">
          <div>
            <h2 className="text-lg font-bold text-slate-900 flex items-center gap-2">
              <Award className="w-5 h-5 text-indigo-600" />
              Candidate Selection & Offers (M9)
            </h2>
            <p className="text-xs text-slate-500 mt-0.5">
              Rule 13 & 14: Client candidate selection, salary package approvals, and digital offer release.
            </p>
          </div>

          <button
            onClick={() => setShowOfferModal(true)}
            className="flex items-center space-x-1.5 bg-indigo-600 hover:bg-indigo-700 text-white px-3.5 py-1.5 rounded-lg text-xs font-semibold shadow-xs transition-colors"
          >
            <Plus className="w-4 h-4" />
            <span>Create Offer</span>
          </button>
        </div>

        {/* Offers Table */}
        <div className="bg-white rounded-xl border border-slate-200 overflow-hidden shadow-xs">
          <table className="w-full text-left text-xs">
            <thead className="bg-slate-50 text-slate-500 uppercase tracking-wider font-semibold border-b border-slate-200">
              <tr>
                <th className="py-3 px-4">Candidate</th>
                <th className="py-3 px-4">Designation</th>
                <th className="py-3 px-4">Offered CTC</th>
                <th className="py-3 px-4">Expected Joining</th>
                <th className="py-3 px-4">Offer Status</th>
                <th className="py-3 px-4 text-right">Lifecycle Actions</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100">
              {loading ? (
                <tr><td colSpan="6" className="p-8 text-center text-slate-400">Loading offers...</td></tr>
              ) : offers.length === 0 ? (
                <tr><td colSpan="6" className="p-8 text-center text-slate-400">No offers released yet.</td></tr>
              ) : (
                offers.map((offer) => (
                  <tr key={offer.id} className="hover:bg-slate-50/70 transition-colors">
                    <td className="py-3.5 px-4 font-semibold text-slate-900">
                      {offer.candidateName}
                    </td>

                    <td className="py-3.5 px-4 text-slate-800 font-medium">
                      {offer.designation}
                    </td>

                    <td className="py-3.5 px-4 font-semibold text-slate-900">
                      ₹{(offer.ctc / 100000).toFixed(1)} LPA
                    </td>

                    <td className="py-3.5 px-4 text-slate-600">
                      {offer.joiningDate}
                    </td>

                    <td className="py-3.5 px-4">
                      <span className={`badge badge-${offer.status.toLowerCase()}`}>
                        {offer.status?.replace('_', ' ')}
                      </span>
                    </td>

                    <td className="py-3.5 px-4 text-right space-x-2">
                      {offer.status === 'PENDING_APPROVAL' && (
                        <button
                          onClick={() => handleOfferStatus(offer.id, 'APPROVED')}
                          className="inline-flex items-center gap-1 px-2.5 py-1 bg-indigo-50 text-indigo-700 hover:bg-indigo-100 rounded border border-indigo-200 text-xs font-semibold"
                        >
                          <Check className="w-3.5 h-3.5" /> Approve Offer
                        </button>
                      )}

                      {offer.status === 'APPROVED' && (
                        <button
                          onClick={() => handleOfferStatus(offer.id, 'ACCEPTED')}
                          className="inline-flex items-center gap-1 px-2.5 py-1 bg-emerald-50 text-emerald-700 hover:bg-emerald-100 rounded border border-emerald-200 text-xs font-semibold"
                        >
                          <UserCheck className="w-3.5 h-3.5" /> Candidate Accept
                        </button>
                      )}

                      {offer.status === 'ACCEPTED' && (
                        <button
                          onClick={() => handleInitiateJoining(offer.id)}
                          className="inline-flex items-center gap-1 px-2.5 py-1 bg-blue-50 text-blue-700 hover:bg-blue-100 rounded border border-blue-200 text-xs font-semibold"
                        >
                          <Calendar className="w-3.5 h-3.5" /> Start Onboarding
                        </button>
                      )}
                    </td>
                  </tr>
                ))
              )}
            </tbody>
          </table>
        </div>
      </div>

      {/* SECTION 2: JOINING & ONBOARDING (M10) */}
      <div className="space-y-4">
        <div className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-4 bg-white p-5 rounded-xl border border-slate-200">
          <div>
            <h2 className="text-lg font-bold text-slate-900 flex items-center gap-2">
              <ShieldCheck className="w-5 h-5 text-emerald-600" />
              Joining & Onboarding Verification (M10)
            </h2>
            <p className="text-xs text-slate-500 mt-0.5">
              Rule 15 & 16: Background Verification (BGV), actual joining confirmation, and invoice triggering.
            </p>
          </div>
        </div>

        {/* Joinings Table */}
        <div className="bg-white rounded-xl border border-slate-200 overflow-hidden shadow-xs">
          <table className="w-full text-left text-xs">
            <thead className="bg-slate-50 text-slate-500 uppercase tracking-wider font-semibold border-b border-slate-200">
              <tr>
                <th className="py-3 px-4">Candidate</th>
                <th className="py-3 px-4">Client Company</th>
                <th className="py-3 px-4">Staffing Agency</th>
                <th className="py-3 px-4">BGV Status</th>
                <th className="py-3 px-4">Actual Joining Date</th>
                <th className="py-3 px-4">Status</th>
                <th className="py-3 px-4 text-right">Confirm Joining</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100">
              {loading ? (
                <tr><td colSpan="7" className="p-8 text-center text-slate-400">Loading joining records...</td></tr>
              ) : joinings.length === 0 ? (
                <tr><td colSpan="7" className="p-8 text-center text-slate-400">No candidates currently in onboarding.</td></tr>
              ) : (
                joinings.map((join) => (
                  <tr key={join.id} className="hover:bg-slate-50/70 transition-colors">
                    <td className="py-3.5 px-4 font-semibold text-slate-900">
                      {join.candidateName}
                    </td>

                    <td className="py-3.5 px-4 text-slate-700 font-medium">
                      {join.clientName}
                    </td>

                    <td className="py-3.5 px-4 text-slate-600">
                      {join.vendorName}
                    </td>

                    <td className="py-3.5 px-4">
                      <span className={`px-2 py-0.5 rounded text-[10px] font-bold ${
                        join.bgvStatus === 'VERIFIED' ? 'bg-emerald-100 text-emerald-800' : 'bg-amber-100 text-amber-800'
                      }`}>
                        {join.bgvStatus}
                      </span>
                    </td>

                    <td className="py-3.5 px-4 text-slate-700">
                      {join.actualJoiningDate ? (
                        <span className="font-semibold text-slate-900">{join.actualJoiningDate}</span>
                      ) : (
                        <span className="text-slate-400">Expected: {join.expectedJoiningDate}</span>
                      )}
                    </td>

                    <td className="py-3.5 px-4">
                      <span className={`badge badge-${join.status.toLowerCase()}`}>
                        {join.status}
                      </span>
                    </td>

                    <td className="py-3.5 px-4 text-right">
                      {join.status === 'EXPECTED' ? (
                        <button
                          onClick={() => { setSelectedJoining(join); setShowJoiningModal(true); }}
                          className="inline-flex items-center gap-1 px-3 py-1 bg-emerald-600 hover:bg-emerald-700 text-white rounded text-xs font-semibold shadow-xs"
                        >
                          <Check className="w-3.5 h-3.5" /> Confirm Joined
                        </button>
                      ) : (
                        <span className="text-emerald-600 font-bold text-xs flex items-center justify-end gap-1">
                          <Check className="w-3.5 h-3.5" /> Onboarded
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

      {/* Create Offer Modal */}
      {showOfferModal && (
        <div className="fixed inset-0 bg-slate-900/50 backdrop-blur-xs flex items-center justify-center p-4 z-50 animate-fade-in">
          <div className="bg-white rounded-xl shadow-xl max-w-md w-full p-6 border border-slate-200">
            <div className="flex justify-between items-center mb-4">
              <h3 className="font-bold text-slate-900 text-base">Generate Candidate Offer</h3>
              <button onClick={() => setShowOfferModal(false)} className="text-slate-400 hover:text-slate-600">
                <X className="w-5 h-5" />
              </button>
            </div>

            <form onSubmit={handleCreateOffer} className="space-y-3.5 text-xs">
              <div>
                <label className="block font-semibold text-slate-700 mb-1">Select Selected Candidate *</label>
                <select
                  required
                  value={offerForm.submissionId}
                  onChange={e => setOfferForm({ ...offerForm, submissionId: e.target.value })}
                  className="w-full px-3 py-2 border rounded-lg focus:ring-2 focus:ring-indigo-500 focus:outline-none"
                >
                  {submissions.map(s => (
                    <option key={s.id} value={s.id}>{s.candidateName} ({s.requirementTitle})</option>
                  ))}
                </select>
              </div>

              <div>
                <label className="block font-semibold text-slate-700 mb-1">Designation / Role Title *</label>
                <input
                  required
                  type="text"
                  value={offerForm.designation}
                  onChange={e => setOfferForm({ ...offerForm, designation: e.target.value })}
                  className="w-full px-3 py-2 border rounded-lg focus:ring-2 focus:ring-indigo-500 focus:outline-none"
                />
              </div>

              <div className="grid grid-cols-2 gap-3">
                <div>
                  <label className="block font-semibold text-slate-700 mb-1">Offered Annual CTC (₹) *</label>
                  <input
                    required
                    type="number"
                    step="50000"
                    value={offerForm.ctc}
                    onChange={e => setOfferForm({ ...offerForm, ctc: e.target.value })}
                    className="w-full px-3 py-2 border rounded-lg focus:ring-2 focus:ring-indigo-500 focus:outline-none"
                  />
                </div>
                <div>
                  <label className="block font-semibold text-slate-700 mb-1">Target Joining Date *</label>
                  <input
                    required
                    type="date"
                    value={offerForm.joiningDate}
                    onChange={e => setOfferForm({ ...offerForm, joiningDate: e.target.value })}
                    className="w-full px-3 py-2 border rounded-lg focus:ring-2 focus:ring-indigo-500 focus:outline-none"
                  />
                </div>
              </div>

              <div className="flex justify-end gap-2 pt-4 border-t border-slate-100">
                <button
                  type="button"
                  onClick={() => setShowOfferModal(false)}
                  className="px-4 py-2 border border-slate-200 text-slate-600 rounded-lg font-medium hover:bg-slate-50"
                >
                  Cancel
                </button>
                <button
                  type="submit"
                  className="px-4 py-2 bg-indigo-600 text-white rounded-lg font-semibold hover:bg-indigo-700"
                >
                  Generate Offer
                </button>
              </div>
            </form>
          </div>
        </div>
      )}

      {/* Confirm Joining Modal */}
      {showJoiningModal && selectedJoining && (
        <div className="fixed inset-0 bg-slate-900/50 backdrop-blur-xs flex items-center justify-center p-4 z-50 animate-fade-in">
          <div className="bg-white rounded-xl shadow-xl max-w-md w-full p-6 border border-slate-200">
            <h3 className="font-bold text-slate-900 text-base mb-1">Confirm Candidate Joining</h3>
            <p className="text-xs text-slate-500 mb-4">
              Recording verified onboarding for <strong>{selectedJoining.candidateName}</strong>.
            </p>

            <form onSubmit={handleConfirmJoining} className="space-y-3.5 text-xs">
              <div>
                <label className="block font-semibold text-slate-700 mb-1">Actual Joining Date *</label>
                <input
                  required
                  type="date"
                  value={confirmJoiningForm.actualJoiningDate}
                  onChange={e => setConfirmJoiningForm({ ...confirmJoiningForm, actualJoiningDate: e.target.value })}
                  className="w-full px-3 py-2 border rounded-lg focus:ring-2 focus:ring-emerald-500 focus:outline-none"
                />
              </div>

              <div>
                <label className="block font-semibold text-slate-700 mb-1">Background Verification (BGV) Status</label>
                <select
                  value={confirmJoiningForm.bgvStatus}
                  onChange={e => setConfirmJoiningForm({ ...confirmJoiningForm, bgvStatus: e.target.value })}
                  className="w-full px-3 py-2 border rounded-lg focus:ring-2 focus:ring-emerald-500 focus:outline-none"
                >
                  <option value="VERIFIED">Verified / Clear</option>
                  <option value="PENDING">Pending Documents</option>
                  <option value="FAILED">Failed / Discrepancy</option>
                </select>
              </div>

              <div>
                <label className="block font-semibold text-slate-700 mb-1">Onboarding Notes</label>
                <textarea
                  rows="2"
                  value={confirmJoiningForm.notes}
                  onChange={e => setConfirmJoiningForm({ ...confirmJoiningForm, notes: e.target.value })}
                  className="w-full p-2.5 border rounded-lg focus:ring-2 focus:ring-emerald-500 focus:outline-none"
                ></textarea>
              </div>

              <div className="p-3 bg-emerald-50/70 border border-emerald-200 rounded-lg text-emerald-900 text-[11px]">
                <strong>Rule 16 Automation:</strong> Confirming this candidate as joined will automatically mark them as eligible for agency commission invoice generation.
              </div>

              <div className="flex justify-end gap-2 pt-4 border-t border-slate-100">
                <button
                  type="button"
                  onClick={() => setShowJoiningModal(false)}
                  className="px-4 py-2 border border-slate-200 text-slate-600 rounded-lg font-medium hover:bg-slate-50"
                >
                  Cancel
                </button>
                <button
                  type="submit"
                  className="px-4 py-2 bg-emerald-600 text-white rounded-lg font-semibold hover:bg-emerald-700"
                >
                  Confirm & Finalize
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
}
