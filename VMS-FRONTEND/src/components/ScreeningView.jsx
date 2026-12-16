import React, { useState, useEffect } from 'react';
import api from '../api/client';
import { useAuth } from '../context/AuthContext';
import { CheckCircle2, Search, Check, X, FileText, User, Award, MessageSquare } from 'lucide-react';

export default function ScreeningView() {
  const { user } = useAuth();
  const [submissions, setSubmissions] = useState([]);
  const [screenings, setScreenings] = useState({});
  const [loading, setLoading] = useState(true);
  const [searchTerm, setSearchTerm] = useState('');
  const [selectedSub, setSelectedSub] = useState(null);
  const [score, setScore] = useState(85);
  const [comments, setComments] = useState('');
  const [decision, setDecision] = useState('SHORTLISTED');

  const fetchSubmissions = async () => {
    try {
      const res = await api.get('/submissions');
      if (res.success && res.data) {
        setSubmissions(res.data);
      }
    } catch (err) {
      console.error(err);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    fetchSubmissions();
  }, []);

  const handleRecordScreening = async (e) => {
    e.preventDefault();
    if (!selectedSub) return;

    try {
      await api.post('/screenings', {
        submissionId: selectedSub.id,
        score: Number(score),
        comments,
        decision,
      });

      setSelectedSub(null);
      setComments('');
      setScore(85);
      fetchSubmissions();
      alert(`Candidate ${decision.toLowerCase()} successfully`);
    } catch (err) {
      alert(err.response?.data?.message || 'Failed to record screening');
    }
  };

  const filtered = submissions.filter(s =>
    s.candidateName?.toLowerCase().includes(searchTerm.toLowerCase()) ||
    s.requirementTitle?.toLowerCase().includes(searchTerm.toLowerCase()) ||
    s.vendorName?.toLowerCase().includes(searchTerm.toLowerCase())
  );

  return (
    <div className="space-y-6 animate-fade-in">
      {/* Header */}
      <div className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-4 bg-white p-5 rounded-xl border border-slate-200">
        <div>
          <h2 className="text-lg font-bold text-slate-900 flex items-center gap-2">
            <CheckCircle2 className="w-5 h-5 text-teal-600" />
            Screening & Shortlisting (M7)
          </h2>
          <p className="text-xs text-slate-500 mt-0.5">
            Rule 11: Internal Recruiters evaluate candidate submissions against job requirements and score them before client review.
          </p>
        </div>

        <div className="relative">
          <Search className="w-4 h-4 text-slate-400 absolute left-3 top-2.5" />
          <input
            type="text"
            placeholder="Search submissions..."
            value={searchTerm}
            onChange={(e) => setSearchTerm(e.target.value)}
            className="pl-9 pr-3 py-1.5 text-xs border border-slate-200 rounded-lg focus:outline-none focus:ring-2 focus:ring-teal-500 w-48 sm:w-64"
          />
        </div>
      </div>

      {/* Submissions Table */}
      <div className="bg-white rounded-xl border border-slate-200 overflow-hidden shadow-xs">
        <div className="overflow-x-auto">
          <table className="w-full text-left text-xs">
            <thead className="bg-slate-50 text-slate-500 uppercase tracking-wider font-semibold border-b border-slate-200">
              <tr>
                <th className="py-3 px-4">Candidate</th>
                <th className="py-3 px-4">Applied Job Requirement</th>
                <th className="py-3 px-4">Submitted By (Agency)</th>
                <th className="py-3 px-4">Submission Date</th>
                <th className="py-3 px-4">Pipeline Status</th>
                <th className="py-3 px-4 text-right">Screening Action</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100">
              {loading ? (
                <tr><td colSpan="6" className="p-8 text-center text-slate-400">Loading candidate submissions...</td></tr>
              ) : filtered.length === 0 ? (
                <tr><td colSpan="6" className="p-8 text-center text-slate-400">No submissions pending screening.</td></tr>
              ) : (
                filtered.map((sub) => (
                  <tr key={sub.id} className="hover:bg-slate-50/70 transition-colors">
                    <td className="py-3.5 px-4 font-semibold text-slate-900">
                      <div>{sub.candidateName}</div>
                      <div className="text-[11px] text-slate-400 font-normal">{sub.candidateEmail}</div>
                    </td>

                    <td className="py-3.5 px-4 text-slate-800 font-medium">
                      {sub.requirementTitle}
                    </td>

                    <td className="py-3.5 px-4 text-slate-600">
                      <span className="font-medium text-slate-800">{sub.vendorName}</span>
                    </td>

                    <td className="py-3.5 px-4 text-slate-400 text-[11px]">
                      {new Date(sub.createdAt).toLocaleDateString()}
                    </td>

                    <td className="py-3.5 px-4">
                      <span className={`badge badge-${sub.status.toLowerCase()}`}>
                        {sub.status?.replace('_', ' ')}
                      </span>
                    </td>

                    <td className="py-3.5 px-4 text-right">
                      {sub.status === 'SUBMITTED' ? (
                        <button
                          onClick={() => setSelectedSub(sub)}
                          className="inline-flex items-center gap-1 px-3 py-1 bg-teal-600 hover:bg-teal-700 text-white rounded text-xs font-semibold shadow-xs"
                        >
                          <Award className="w-3.5 h-3.5" /> Evaluate & Score
                        </button>
                      ) : (
                        <span className="text-[11px] text-slate-500 font-medium">
                          Evaluated ({sub.status?.replace('_', ' ')})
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

      {/* Screening Modal */}
      {selectedSub && (
        <div className="fixed inset-0 bg-slate-900/50 backdrop-blur-xs flex items-center justify-center p-4 z-50 animate-fade-in">
          <div className="bg-white rounded-xl shadow-xl max-w-md w-full p-6 border border-slate-200">
            <div className="flex justify-between items-center mb-4">
              <h3 className="font-bold text-slate-900 text-base">Candidate Screening Scorecard</h3>
              <button onClick={() => setSelectedSub(null)} className="text-slate-400 hover:text-slate-600">
                <X className="w-5 h-5" />
              </button>
            </div>

            <div className="bg-slate-50 p-3 rounded-lg border border-slate-100 mb-4 text-xs">
              <p className="font-semibold text-slate-800">{selectedSub.candidateName}</p>
              <p className="text-slate-500">Applying for: {selectedSub.requirementTitle}</p>
              <p className="text-slate-500">Submitted by: {selectedSub.vendorName}</p>
            </div>

            <form onSubmit={handleRecordScreening} className="space-y-4 text-xs">
              <div>
                <div className="flex justify-between font-semibold text-slate-700 mb-1">
                  <span>Technical & Experience Score:</span>
                  <span className="text-teal-600 font-bold text-sm">{score} / 100</span>
                </div>
                <input
                  type="range"
                  min="0"
                  max="100"
                  value={score}
                  onChange={e => setScore(e.target.value)}
                  className="w-full accent-teal-600"
                />
              </div>

              <div>
                <label className="block font-semibold text-slate-700 mb-1">Screening Notes & Evaluation Feedback *</label>
                <textarea
                  required
                  rows="3"
                  placeholder="Summarize profile match against job requirements, communication, and relevant experience..."
                  value={comments}
                  onChange={e => setComments(e.target.value)}
                  className="w-full p-2.5 border rounded-lg focus:ring-2 focus:ring-teal-500 focus:outline-none"
                ></textarea>
              </div>

              <div>
                <label className="block font-semibold text-slate-700 mb-1">Recommendation Decision *</label>
                <div className="grid grid-cols-2 gap-2">
                  <button
                    type="button"
                    onClick={() => setDecision('SHORTLISTED')}
                    className={`py-2 px-3 rounded-lg border text-xs font-semibold flex items-center justify-center gap-1.5 ${
                      decision === 'SHORTLISTED'
                        ? 'bg-teal-50 border-teal-500 text-teal-800 ring-2 ring-teal-500/20'
                        : 'border-slate-200 text-slate-600 hover:bg-slate-50'
                    }`}
                  >
                    <Check className="w-3.5 h-3.5 text-teal-600" /> Shortlist for Client
                  </button>

                  <button
                    type="button"
                    onClick={() => setDecision('REJECTED')}
                    className={`py-2 px-3 rounded-lg border text-xs font-semibold flex items-center justify-center gap-1.5 ${
                      decision === 'REJECTED'
                        ? 'bg-rose-50 border-rose-500 text-rose-800 ring-2 ring-rose-500/20'
                        : 'border-slate-200 text-slate-600 hover:bg-slate-50'
                    }`}
                  >
                    <X className="w-3.5 h-3.5 text-rose-600" /> Reject Profile
                  </button>
                </div>
              </div>

              <div className="flex justify-end gap-2 pt-4 border-t border-slate-100">
                <button
                  type="button"
                  onClick={() => setSelectedSub(null)}
                  className="px-4 py-2 border border-slate-200 text-slate-600 rounded-lg font-medium hover:bg-slate-50"
                >
                  Cancel
                </button>
                <button
                  type="submit"
                  className="px-4 py-2 bg-teal-600 text-white rounded-lg font-semibold hover:bg-teal-700"
                >
                  Record Evaluation
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
}
