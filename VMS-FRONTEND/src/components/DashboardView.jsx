import React, { useState, useEffect } from 'react';
import api from '../api/client';
import {
  Building2, Users, Briefcase, FileCheck, CheckCircle2,
  Calendar, Award, DollarSign, ArrowRight, ShieldCheck, Clock
} from 'lucide-react';

export default function DashboardView({ setActiveTab }) {
  const [stats, setStats] = useState({
    clients: 0,
    vendors: 0,
    requirements: 0,
    submissions: 0,
    interviews: 0,
    joinings: 0,
    invoices: 0,
    revenue: 0,
  });
  const [recentLogs, setRecentLogs] = useState([]);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    async function loadData() {
      try {
        const [cls, vds, reqs, subs, ints, jns, invs, logs] = await Promise.all([
          api.get('/clients'),
          api.get('/vendors'),
          api.get('/requirements'),
          api.get('/submissions'),
          api.get('/interviews'),
          api.get('/joinings'),
          api.get('/invoices'),
          api.get('/audit-logs')
        ]);

        const totalRevenue = invs.data?.reduce((acc, curr) => acc + (curr.paidAmount || 0), 0) || 0;

        setStats({
          clients: cls.data?.length || 0,
          vendors: vds.data?.length || 0,
          requirements: reqs.data?.length || 0,
          submissions: subs.data?.length || 0,
          interviews: ints.data?.length || 0,
          joinings: jns.data?.length || 0,
          invoices: invs.data?.length || 0,
          revenue: totalRevenue,
        });

        setRecentLogs(logs.data?.slice(0, 6) || []);
      } catch (err) {
        console.error(err);
      } finally {
        setLoading(false);
      }
    }
    loadData();
  }, []);

  const statCards = [
    { title: 'Active Clients', count: stats.clients, icon: Building2, color: 'text-blue-600', bg: 'bg-blue-50', tab: 'clients' },
    { title: 'Empaneled Vendors', count: stats.vendors, icon: Users, color: 'text-emerald-600', bg: 'bg-emerald-50', tab: 'vendors' },
    { title: 'Hiring Requirements', count: stats.requirements, icon: Briefcase, color: 'text-indigo-600', bg: 'bg-indigo-50', tab: 'requirements' },
    { title: 'Candidate Submissions', count: stats.submissions, icon: FileCheck, color: 'text-purple-600', bg: 'bg-purple-50', tab: 'candidates' },
    { title: 'Scheduled Interviews', count: stats.interviews, icon: Calendar, color: 'text-amber-600', bg: 'bg-amber-50', tab: 'interviews' },
    { title: 'Confirmed Joinings', count: stats.joinings, icon: Award, color: 'text-rose-600', bg: 'bg-rose-50', tab: 'offers' },
    { title: 'Commission Invoiced', count: stats.invoices, icon: DollarSign, color: 'text-teal-600', bg: 'bg-teal-50', tab: 'finance' },
    { title: 'Payments Cleared', count: `₹${stats.revenue.toLocaleString()}`, icon: ShieldCheck, color: 'text-green-600', bg: 'bg-green-50', tab: 'finance' },
  ];

  const pipelineStages = [
    { name: '1. Requirement', count: stats.requirements, tab: 'requirements' },
    { name: '2. Allocation', count: stats.vendors, tab: 'allocations' },
    { name: '3. Sourcing & Consent', count: stats.submissions, tab: 'candidates' },
    { name: '4. Screening', count: stats.submissions, tab: 'screening' },
    { name: '5. Interviews', count: stats.interviews, tab: 'interviews' },
    { name: '6. Selection & Offer', count: stats.joinings, tab: 'offers' },
    { name: '7. Joining & BGV', count: stats.joinings, tab: 'offers' },
    { name: '8. Commission Invoice', count: stats.invoices, tab: 'finance' },
  ];

  return (
    <div className="space-y-6 animate-fade-in">
      {/* Welcome Banner */}
      <div className="bg-gradient-to-r from-blue-700 via-indigo-700 to-slate-900 rounded-2xl p-6 text-white shadow-md relative overflow-hidden">
        <div className="relative z-10 max-w-2xl">
          <span className="bg-blue-500/30 text-blue-200 text-xs px-2.5 py-1 rounded-full font-semibold uppercase tracking-wider border border-blue-400/20">
            Enterprise Recruitment Platform
          </span>
          <h1 className="text-2xl font-bold mt-2 text-white">Vendor Management System (VMS)</h1>
          <p className="text-blue-100 text-sm mt-1">
            Complete end-to-end recruitment lifecycle connecting clients, staffing agencies, recruiters, and candidates with automated workflows, governance, and commission settlement.
          </p>
        </div>
      </div>

      {/* Recruitment Pipeline Flow Tracker */}
      <div className="bg-white rounded-xl p-5 border border-slate-200 shadow-xs">
        <div className="flex justify-between items-center mb-4">
          <h2 className="text-sm font-bold text-slate-800 uppercase tracking-wider flex items-center gap-2">
            <span className="w-2 h-2 rounded-full bg-blue-600"></span>
            End-to-End Recruitment Lifecycle Pipeline
          </h2>
          <span className="text-xs text-slate-400 font-medium">Click any stage to navigate</span>
        </div>

        <div className="grid grid-cols-2 md:grid-cols-4 lg:grid-cols-8 gap-2">
          {pipelineStages.map((stage, idx) => (
            <div
              key={idx}
              onClick={() => setActiveTab(stage.tab)}
              className="bg-slate-50 hover:bg-blue-50/60 border border-slate-200 hover:border-blue-300 rounded-lg p-2.5 cursor-pointer transition-all text-center group"
            >
              <p className="text-[11px] font-semibold text-slate-600 group-hover:text-blue-700 truncate">{stage.name}</p>
              <p className="text-lg font-bold text-slate-900 mt-0.5 group-hover:text-blue-600">{stage.count}</p>
            </div>
          ))}
        </div>
      </div>

      {/* Metric Cards Grid */}
      <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
        {statCards.map((card, idx) => {
          const Icon = card.icon;
          return (
            <div
              key={idx}
              onClick={() => setActiveTab(card.tab)}
              className="bg-white rounded-xl p-5 border border-slate-200 hover:border-blue-300 hover:shadow-sm cursor-pointer transition-all flex items-center justify-between group"
            >
              <div>
                <p className="text-xs font-semibold text-slate-500 uppercase tracking-wider">{card.title}</p>
                <p className="text-2xl font-bold text-slate-900 mt-1">{card.count}</p>
                <span className="inline-flex items-center text-xs text-blue-600 font-medium mt-1 group-hover:underline">
                  Manage records <ArrowRight className="w-3 h-3 ml-1" />
                </span>
              </div>
              <div className={`w-12 h-12 rounded-xl flex items-center justify-center ${card.bg}`}>
                <Icon className={`w-6 h-6 ${card.color}`} />
              </div>
            </div>
          );
        })}
      </div>

      {/* Bottom Grid: Recent Activity and Quick Actions */}
      <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
        {/* Recent System Activity / Audit Trail */}
        <div className="lg:col-span-2 bg-white rounded-xl p-5 border border-slate-200 shadow-xs">
          <div className="flex justify-between items-center mb-4">
            <h3 className="font-bold text-slate-900 text-sm flex items-center gap-2">
              <Clock className="w-4 h-4 text-blue-600" />
              Live Audit & Security Activity Log
            </h3>
            <button
              onClick={() => setActiveTab('audit')}
              className="text-xs text-blue-600 font-medium hover:underline"
            >
              View full audit trail
            </button>
          </div>

          <div className="space-y-3">
            {recentLogs.length === 0 ? (
              <p className="text-xs text-slate-400 py-4 text-center">No audit logs recorded yet.</p>
            ) : (
              recentLogs.map((log) => (
                <div key={log.id} className="flex items-start space-x-3 p-3 bg-slate-50 rounded-lg border border-slate-100 text-xs">
                  <div className="w-2 h-2 rounded-full bg-blue-600 mt-1.5 shrink-0" />
                  <div className="flex-1 min-w-0">
                    <div className="flex items-center justify-between">
                      <span className="font-semibold text-slate-800">{log.action?.replace('_', ' ')}</span>
                      <span className="text-[10px] text-slate-400">
                        {new Date(log.timestamp).toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' })}
                      </span>
                    </div>
                    <p className="text-slate-600 text-xs mt-0.5 truncate">{log.details}</p>
                    <span className="text-[10px] text-slate-400 font-medium">By: {log.performedBy} • Entity: {log.entityType}</span>
                  </div>
                </div>
              ))
            )}
          </div>
        </div>

        {/* Quick Lifecycle Actions */}
        <div className="bg-white rounded-xl p-5 border border-slate-200 shadow-xs flex flex-col justify-between">
          <div>
            <h3 className="font-bold text-slate-900 text-sm mb-3">Enterprise Governance</h3>
            <p className="text-xs text-slate-500 mb-4 leading-relaxed">
              Every transition in the recruitment lifecycle is strictly controlled by Role-Based Access Control (RBAC), KYC verification, consent checks, and audit trails.
            </p>

            <div className="space-y-2">
              <div className="p-3 bg-blue-50/60 rounded-lg border border-blue-100 text-xs">
                <p className="font-semibold text-blue-900">Rule 8: Candidate Consent</p>
                <p className="text-blue-700 text-[11px] mt-0.5">Profiles can only be submitted when active candidate consent is recorded.</p>
              </div>

              <div className="p-3 bg-emerald-50/60 rounded-lg border border-emerald-100 text-xs">
                <p className="font-semibold text-emerald-900">Rule 16: Confirmed Joining</p>
                <p className="text-emerald-700 text-[11px] mt-0.5">Commission invoices trigger only after verified onboarding & joining date.</p>
              </div>

              <div className="p-3 bg-purple-50/60 rounded-lg border border-purple-100 text-xs">
                <p className="font-semibold text-purple-900">Empanelment Tiers</p>
                <p className="text-purple-700 text-[11px] mt-0.5">Gold, Silver, Bronze tiers dynamically reflect vendor SLA delivery and KPI scorecards.</p>
              </div>
            </div>
          </div>

          <div className="pt-4 border-t border-slate-100 mt-4 flex items-center justify-between text-xs text-slate-400">
            <span>Spring Boot 3 + React 18</span>
            <span className="text-emerald-600 font-semibold">● System Healthy</span>
          </div>
        </div>
      </div>
    </div>
  );
}
