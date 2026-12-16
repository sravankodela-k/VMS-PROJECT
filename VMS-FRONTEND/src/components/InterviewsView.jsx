import React, { useState, useEffect } from 'react';
import api from '../api/client';
import { useAuth } from '../context/AuthContext';
import { Calendar, Plus, Check, X, Star, Video, Clock, User, Link as LinkIcon } from 'lucide-react';

export default function InterviewsView() {
  const { user } = useAuth();
  const [interviews, setInterviews] = useState([]);
  const [submissions, setSubmissions] = useState([]);
  const [loading, setLoading] = useState(true);
  const [showScheduleModal, setShowScheduleModal] = useState(false);
  const [showFeedbackModal, setShowFeedbackModal] = useState(false);
  const [selectedInterview, setSelectedInterview] = useState(null);

  const [scheduleData, setScheduleData] = useState({
    submissionId: '',
    roundName: 'Round 1 - Technical Architecture',
    interviewType: 'TECHNICAL',
    interviewDate: new Date(Date.now() + 2 * 86400000).toISOString().slice(0, 16),
    mode: 'ONLINE',
    meetingLink: 'https://meet.google.com/interview-room',
    interviewerName: 'Siddharth Sen (Tech Lead)',
    interviewerEmail: 'interviewer@acme.com',
  });

  const [feedbackData, setFeedbackData] = useState({
    rating: 5,
    feedback: '',
    status: 'PASSED',
  });

  const fetchData = async () => {
    try {
      const [resInts, resSubs] = await Promise.all([
        api.get('/interviews'),
        api.get('/submissions')
      ]);

      if (resInts.success && resInts.data) setInterviews(resInts.data);
      if (resSubs.success && resSubs.data) {
        // Can schedule for Shortlisted or Interview in-progress
        const eligible = resSubs.data.filter(s => s.status === 'SHORTLISTED' || s.status === 'INTERVIEW_SCHEDULED' || s.status === 'INTERVIEW_PASSED');
        setSubmissions(eligible);
        if (eligible.length > 0 && !scheduleData.submissionId) {
          setScheduleData(prev => ({ ...prev, submissionId: eligible[0].id }));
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

  const handleSchedule = async (e) => {
    e.preventDefault();
    try {
      const payload = {
        ...scheduleData,
        submissionId: Number(scheduleData.submissionId),
      };

      await api.post('/interviews', payload);
      setShowScheduleModal(false);
      fetchData();
      alert('Interview scheduled successfully');
    } catch (err) {
      alert(err.response?.data?.message || 'Scheduling failed');
    }
  };

  const handleFeedback = async (e) => {
    e.preventDefault();
    if (!selectedInterview) return;

    try {
      await api.patch(`/interviews/${selectedInterview.id}/feedback`, {
        feedback: feedbackData.feedback,
        rating: Number(feedbackData.rating),
        status: feedbackData.status,
      });

      setShowFeedbackModal(false);
      setSelectedInterview(null);
      setFeedbackData({ rating: 5, feedback: '', status: 'PASSED' });
      fetchData();
      alert('Interview outcome and evaluation recorded');
    } catch (err) {
      alert(err.response?.data?.message || 'Feedback recording failed');
    }
  };

  return (
    <div className="space-y-6 animate-fade-in">
      {/* Header */}
      <div className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-4 bg-white p-5 rounded-xl border border-slate-200">
        <div>
          <h2 className="text-lg font-bold text-slate-900 flex items-center gap-2">
            <Calendar className="w-5 h-5 text-amber-600" />
            Interview Process & Evaluation (M8)
          </h2>
          <p className="text-xs text-slate-500 mt-0.5">
            Rule 12: Multi-round technical & HR schedules, calendar invites, and interviewer scorecards.
          </p>
        </div>

        <button
          onClick={() => setShowScheduleModal(true)}
          className="flex items-center space-x-1.5 bg-amber-600 hover:bg-amber-700 text-white px-3.5 py-1.5 rounded-lg text-xs font-semibold shadow-xs transition-colors"
        >
          <Plus className="w-4 h-4" />
          <span>Schedule Round</span>
        </button>
      </div>

      {/* Interviews Table */}
      <div className="bg-white rounded-xl border border-slate-200 overflow-hidden shadow-xs">
        <div className="overflow-x-auto">
          <table className="w-full text-left text-xs">
            <thead className="bg-slate-50 text-slate-500 uppercase tracking-wider font-semibold border-b border-slate-200">
              <tr>
                <th className="py-3 px-4">Candidate Name</th>
                <th className="py-3 px-4">Interview Round</th>
                <th className="py-3 px-4">Date & Time</th>
                <th className="py-3 px-4">Interviewer / Panel</th>
                <th className="py-3 px-4">Status & Score</th>
                <th className="py-3 px-4 text-right">Action</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100">
              {loading ? (
                <tr><td colSpan="6" className="p-8 text-center text-slate-400">Loading interview schedules...</td></tr>
              ) : interviews.length === 0 ? (
                <tr><td colSpan="6" className="p-8 text-center text-slate-400">No scheduled interviews.</td></tr>
              ) : (
                interviews.map((intv) => (
                  <tr key={intv.id} className="hover:bg-slate-50/70 transition-colors">
                    <td className="py-3.5 px-4 font-semibold text-slate-900">
                      {intv.candidateName}
                    </td>

                    <td className="py-3.5 px-4">
                      <div className="font-medium text-slate-800">{intv.roundName}</div>
                      <span className="text-[10px] text-slate-400 uppercase font-semibold">{intv.interviewType}</span>
                    </td>

                    <td className="py-3.5 px-4 text-slate-600">
                      <div className="flex items-center gap-1.5 font-medium">
                        <Clock className="w-3.5 h-3.5 text-slate-400" />
                        <span>{new Date(intv.interviewDate).toLocaleString([], { dateStyle: 'medium', timeStyle: 'short' })}</span>
                      </div>
                      {intv.meetingLink && (
                        <a href={intv.meetingLink} target="_blank" rel="noreferrer" className="text-blue-600 hover:underline flex items-center gap-1 text-[11px] mt-0.5">
                          <Video className="w-3 h-3" /> Join Video Call
                        </a>
                      )}
                    </td>

                    <td className="py-3.5 px-4 text-slate-600">
                      <div className="font-medium text-slate-800 flex items-center gap-1">
                        <User className="w-3 h-3 text-slate-400" />
                        {intv.interviewerName}
                      </div>
                      <div className="text-[11px] text-slate-400">{intv.interviewerEmail}</div>
                    </td>

                    <td className="py-3.5 px-4">
                      <div className="flex items-center gap-2">
                        <span className={`badge badge-${intv.status.toLowerCase()}`}>
                          {intv.status}
                        </span>
                        {intv.rating && (
                          <div className="flex items-center text-amber-500 font-bold text-xs">
                            <Star className="w-3 h-3 fill-amber-400" /> {intv.rating}/5
                          </div>
                        )}
                      </div>
                      {intv.feedback && (
                        <p className="text-[11px] text-slate-500 mt-1 truncate max-w-[200px]">
                          "{intv.feedback}"
                        </p>
                      )}
                    </td>

                    <td className="py-3.5 px-4 text-right">
                      {intv.status === 'SCHEDULED' ? (
                        <button
                          onClick={() => { setSelectedInterview(intv); setShowFeedbackModal(true); }}
                          className="inline-flex items-center gap-1 px-3 py-1 bg-amber-50 text-amber-800 hover:bg-amber-100 rounded border border-amber-200 text-xs font-semibold"
                        >
                          <Star className="w-3.5 h-3.5" /> Submit Feedback
                        </button>
                      ) : (
                        <span className="text-[11px] text-emerald-600 font-medium">Completed</span>
                      )}
                    </td>
                  </tr>
                ))
              )}
            </tbody>
          </table>
        </div>
      </div>

      {/* Schedule Modal */}
      {showScheduleModal && (
        <div className="fixed inset-0 bg-slate-900/50 backdrop-blur-xs flex items-center justify-center p-4 z-50 animate-fade-in">
          <div className="bg-white rounded-xl shadow-xl max-w-md w-full p-6 border border-slate-200">
            <div className="flex justify-between items-center mb-4">
              <h3 className="font-bold text-slate-900 text-base">Schedule Interview Round</h3>
              <button onClick={() => setShowScheduleModal(false)} className="text-slate-400 hover:text-slate-600">
                <X className="w-5 h-5" />
              </button>
            </div>

            <form onSubmit={handleSchedule} className="space-y-3.5 text-xs">
              <div>
                <label className="block font-semibold text-slate-700 mb-1">Select Candidate *</label>
                <select
                  required
                  value={scheduleData.submissionId}
                  onChange={e => setScheduleData({ ...scheduleData, submissionId: e.target.value })}
                  className="w-full px-3 py-2 border rounded-lg focus:ring-2 focus:ring-amber-500 focus:outline-none"
                >
                  {submissions.map(s => (
                    <option key={s.id} value={s.id}>
                      {s.candidateName} — {s.requirementTitle}
                    </option>
                  ))}
                </select>
              </div>

              <div>
                <label className="block font-semibold text-slate-700 mb-1">Round Title *</label>
                <input
                  required
                  type="text"
                  placeholder="e.g. Technical Round 1 - Architecture"
                  value={scheduleData.roundName}
                  onChange={e => setScheduleData({ ...scheduleData, roundName: e.target.value })}
                  className="w-full px-3 py-2 border rounded-lg focus:ring-2 focus:ring-amber-500 focus:outline-none"
                />
              </div>

              <div className="grid grid-cols-2 gap-3">
                <div>
                  <label className="block font-semibold text-slate-700 mb-1">Interview Type</label>
                  <select
                    value={scheduleData.interviewType}
                    onChange={e => setScheduleData({ ...scheduleData, interviewType: e.target.value })}
                    className="w-full px-3 py-2 border rounded-lg focus:ring-2 focus:ring-amber-500 focus:outline-none"
                  >
                    <option value="TECHNICAL">Technical Round</option>
                    <option value="HR">HR & Cultural</option>
                    <option value="MANAGERIAL">Managerial / Director</option>
                  </select>
                </div>
                <div>
                  <label className="block font-semibold text-slate-700 mb-1">Date & Time *</label>
                  <input
                    required
                    type="datetime-local"
                    value={scheduleData.interviewDate}
                    onChange={e => setScheduleData({ ...scheduleData, interviewDate: e.target.value })}
                    className="w-full px-3 py-2 border rounded-lg focus:ring-2 focus:ring-amber-500 focus:outline-none"
                  />
                </div>
              </div>

              <div className="grid grid-cols-2 gap-3">
                <div>
                  <label className="block font-semibold text-slate-700 mb-1">Interviewer Name *</label>
                  <input
                    required
                    type="text"
                    value={scheduleData.interviewerName}
                    onChange={e => setScheduleData({ ...scheduleData, interviewerName: e.target.value })}
                    className="w-full px-3 py-2 border rounded-lg focus:ring-2 focus:ring-amber-500 focus:outline-none"
                  />
                </div>
                <div>
                  <label className="block font-semibold text-slate-700 mb-1">Interviewer Email *</label>
                  <input
                    required
                    type="email"
                    value={scheduleData.interviewerEmail}
                    onChange={e => setScheduleData({ ...scheduleData, interviewerEmail: e.target.value })}
                    className="w-full px-3 py-2 border rounded-lg focus:ring-2 focus:ring-amber-500 focus:outline-none"
                  />
                </div>
              </div>

              <div>
                <label className="block font-semibold text-slate-700 mb-1">Meeting Link (Google Meet / Zoom)</label>
                <input
                  type="url"
                  value={scheduleData.meetingLink}
                  onChange={e => setScheduleData({ ...scheduleData, meetingLink: e.target.value })}
                  className="w-full px-3 py-2 border rounded-lg focus:ring-2 focus:ring-amber-500 focus:outline-none"
                />
              </div>

              <div className="flex justify-end gap-2 pt-4 border-t border-slate-100">
                <button
                  type="button"
                  onClick={() => setShowScheduleModal(false)}
                  className="px-4 py-2 border border-slate-200 text-slate-600 rounded-lg font-medium hover:bg-slate-50"
                >
                  Cancel
                </button>
                <button
                  type="submit"
                  className="px-4 py-2 bg-amber-600 text-white rounded-lg font-semibold hover:bg-amber-700"
                >
                  Confirm Schedule
                </button>
              </div>
            </form>
          </div>
        </div>
      )}

      {/* Feedback Modal */}
      {showFeedbackModal && selectedInterview && (
        <div className="fixed inset-0 bg-slate-900/50 backdrop-blur-xs flex items-center justify-center p-4 z-50 animate-fade-in">
          <div className="bg-white rounded-xl shadow-xl max-w-md w-full p-6 border border-slate-200">
            <h3 className="font-bold text-slate-900 text-base mb-1">Interviewer Feedback Form</h3>
            <p className="text-xs text-slate-500 mb-4">
              Recording feedback for <strong>{selectedInterview.candidateName}</strong> on {selectedInterview.roundName}.
            </p>

            <form onSubmit={handleFeedback} className="space-y-4 text-xs">
              <div>
                <label className="block font-semibold text-slate-700 mb-1">Candidate Rating (1 to 5 Stars)</label>
                <div className="flex gap-2">
                  {[1, 2, 3, 4, 5].map(star => (
                    <button
                      type="button"
                      key={star}
                      onClick={() => setFeedbackData({ ...feedbackData, rating: star })}
                      className={`p-2 rounded-lg border flex items-center gap-1 font-bold ${
                        feedbackData.rating >= star
                          ? 'bg-amber-50 text-amber-800 border-amber-300'
                          : 'border-slate-200 text-slate-400'
                      }`}
                    >
                      <Star className={`w-4 h-4 ${feedbackData.rating >= star ? 'fill-amber-400' : ''}`} />
                      {star}
                    </button>
                  ))}
                </div>
              </div>

              <div>
                <label className="block font-semibold text-slate-700 mb-1">Evaluation & Observations *</label>
                <textarea
                  required
                  rows="3"
                  placeholder="Detail candidate problem-solving, code structure, technical depth, and culture fit..."
                  value={feedbackData.feedback}
                  onChange={e => setFeedbackData({ ...feedbackData, feedback: e.target.value })}
                  className="w-full p-2.5 border rounded-lg focus:ring-2 focus:ring-amber-500 focus:outline-none"
                ></textarea>
              </div>

              <div>
                <label className="block font-semibold text-slate-700 mb-1">Outcome Decision *</label>
                <div className="grid grid-cols-2 gap-2">
                  <button
                    type="button"
                    onClick={() => setFeedbackData({ ...feedbackData, status: 'PASSED' })}
                    className={`py-2 px-3 rounded-lg border text-xs font-semibold flex items-center justify-center gap-1.5 ${
                      feedbackData.status === 'PASSED'
                        ? 'bg-emerald-50 border-emerald-500 text-emerald-800 ring-2 ring-emerald-500/20'
                        : 'border-slate-200 text-slate-600 hover:bg-slate-50'
                    }`}
                  >
                    <Check className="w-3.5 h-3.5 text-emerald-600" /> Pass Round
                  </button>

                  <button
                    type="button"
                    onClick={() => setFeedbackData({ ...feedbackData, status: 'FAILED' })}
                    className={`py-2 px-3 rounded-lg border text-xs font-semibold flex items-center justify-center gap-1.5 ${
                      feedbackData.status === 'FAILED'
                        ? 'bg-rose-50 border-rose-500 text-rose-800 ring-2 ring-rose-500/20'
                        : 'border-slate-200 text-slate-600 hover:bg-slate-50'
                    }`}
                  >
                    <X className="w-3.5 h-3.5 text-rose-600" /> Fail Round
                  </button>
                </div>
              </div>

              <div className="flex justify-end gap-2 pt-4 border-t border-slate-100">
                <button
                  type="button"
                  onClick={() => setShowFeedbackModal(false)}
                  className="px-4 py-2 border border-slate-200 text-slate-600 rounded-lg font-medium hover:bg-slate-50"
                >
                  Cancel
                </button>
                <button
                  type="submit"
                  className="px-4 py-2 bg-amber-600 text-white rounded-lg font-semibold hover:bg-amber-700"
                >
                  Save Feedback
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
}
