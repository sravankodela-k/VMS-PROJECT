import React, { useState, useEffect } from 'react';
import api from '../api/client';
import { useAuth } from '../context/AuthContext';
import { TrendingUp, Star, Award, Users, CheckCircle, Clock, ArrowUpRight } from 'lucide-react';

export default function PerformanceView() {
  const { user } = useAuth();
  const [performance, setPerformance] = useState([]);
  const [loading, setLoading] = useState(true);

  const fetchPerformance = async () => {
    try {
      const res = await api.get('/performance');
      if (res.success && res.data) {
        setPerformance(res.data);
      }
    } catch (err) {
      console.error(err);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    fetchPerformance();
  }, []);

  return (
    <div className="space-y-6 animate-fade-in">
      {/* Header */}
      <div className="bg-white p-5 rounded-xl border border-slate-200">
        <h2 className="text-lg font-bold text-slate-900 flex items-center gap-2">
          <TrendingUp className="w-5 h-5 text-indigo-600" />
          Vendor Performance Scorecards & KPIs (M12)
        </h2>
        <p className="text-xs text-slate-500 mt-0.5">
          Rule 19: Consistent objective metrics measuring submission quality, conversion ratios, offer-to-join rates, and SLA adherence.
        </p>
      </div>

      {/* Performance Scorecard Cards */}
      <div className="grid grid-cols-1 md:grid-cols-2 gap-6">
        {loading ? (
          <div className="col-span-2 bg-white p-12 text-center text-xs text-slate-400 rounded-xl border">Loading vendor performance records...</div>
        ) : performance.length === 0 ? (
          <div className="col-span-2 bg-white p-12 text-center text-xs text-slate-400 rounded-xl border">No performance scorecards evaluated yet.</div>
        ) : (
          performance.map((perf) => (
            <div key={perf.id} className="bg-white rounded-xl border border-slate-200 p-6 shadow-xs space-y-5">
              {/* Agency Header & Tier */}
              <div className="flex justify-between items-start">
                <div>
                  <div className="flex items-center gap-2">
                    <h3 className="font-bold text-slate-900 text-base">{perf.vendorName}</h3>
                    <span className={`badge badge-${perf.tier?.toLowerCase()}`}>
                      {perf.tier} TIER
                    </span>
                  </div>
                  <p className="text-xs text-slate-400 mt-0.5">Evaluation Period: {perf.period || '2026-Q4'}</p>
                </div>

                <div className="flex items-center gap-1 bg-amber-50 px-2.5 py-1 rounded-lg border border-amber-200 text-amber-800 font-bold text-xs">
                  <Star className="w-4 h-4 fill-amber-400 text-amber-500" />
                  <span>{perf.rating || 4.5}</span>
                  <span className="text-[10px] text-amber-600 font-normal">/ 5.0</span>
                </div>
              </div>

              {/* Conversion Metrics Bars */}
              <div className="space-y-3 bg-slate-50 p-4 rounded-xl border border-slate-100 text-xs">
                <div>
                  <div className="flex justify-between font-semibold text-slate-700 mb-1">
                    <span>Submission-to-Interview Conversion</span>
                    <span className="text-blue-600 font-bold">{perf.submissionToInterviewRatio?.toFixed(1)}%</span>
                  </div>
                  <div className="w-full bg-slate-200 h-2 rounded-full overflow-hidden">
                    <div className="bg-blue-600 h-2 rounded-full" style={{ width: `${Math.min(perf.submissionToInterviewRatio || 0, 100)}%` }}></div>
                  </div>
                </div>

                <div>
                  <div className="flex justify-between font-semibold text-slate-700 mb-1">
                    <span>Interview-to-Join Conversion</span>
                    <span className="text-emerald-600 font-bold">{perf.interviewToOfferRatio?.toFixed(1)}%</span>
                  </div>
                  <div className="w-full bg-slate-200 h-2 rounded-full overflow-hidden">
                    <div className="bg-emerald-600 h-2 rounded-full" style={{ width: `${Math.min(perf.interviewToOfferRatio || 0, 100)}%` }}></div>
                  </div>
                </div>

                <div>
                  <div className="flex justify-between font-semibold text-slate-700 mb-1">
                    <span>Offer Acceptance Rate</span>
                    <span className="text-purple-600 font-bold">{perf.offerToJoinRatio?.toFixed(1)}%</span>
                  </div>
                  <div className="w-full bg-slate-200 h-2 rounded-full overflow-hidden">
                    <div className="bg-purple-600 h-2 rounded-full" style={{ width: `${Math.min(perf.offerToJoinRatio || 0, 100)}%` }}></div>
                  </div>
                </div>
              </div>

              {/* Volume Funnel Counts */}
              <div className="grid grid-cols-4 gap-2 text-center text-xs">
                <div className="bg-slate-50 p-2.5 rounded-lg border border-slate-100">
                  <p className="text-[10px] font-semibold text-slate-500 uppercase">Profiles</p>
                  <p className="text-base font-bold text-slate-900 mt-0.5">{perf.totalSubmissions}</p>
                </div>
                <div className="bg-slate-50 p-2.5 rounded-lg border border-slate-100">
                  <p className="text-[10px] font-semibold text-slate-500 uppercase">Screened</p>
                  <p className="text-base font-bold text-slate-900 mt-0.5">{perf.totalShortlisted}</p>
                </div>
                <div className="bg-slate-50 p-2.5 rounded-lg border border-slate-100">
                  <p className="text-[10px] font-semibold text-slate-500 uppercase">Interviews</p>
                  <p className="text-base font-bold text-slate-900 mt-0.5">{perf.totalInterviews}</p>
                </div>
                <div className="bg-emerald-50 p-2.5 rounded-lg border border-emerald-100">
                  <p className="text-[10px] font-semibold text-emerald-800 uppercase">Joined</p>
                  <p className="text-base font-bold text-emerald-700 mt-0.5">{perf.totalJoined}</p>
                </div>
              </div>

              {/* SLA Response */}
              <div className="pt-3 border-t border-slate-100 flex items-center justify-between text-xs text-slate-500">
                <span className="flex items-center gap-1">
                  <Clock className="w-3.5 h-3.5 text-slate-400" /> Average Response: <strong>{perf.averageResponseDays} Days</strong>
                </span>
                <span className="text-indigo-600 font-semibold flex items-center gap-0.5 cursor-pointer hover:underline">
                  Allocation Priority: High <ArrowUpRight className="w-3 h-3" />
                </span>
              </div>
            </div>
          ))
        )}
      </div>
    </div>
  );
}
