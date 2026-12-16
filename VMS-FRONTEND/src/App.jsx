import React, { useState } from 'react';
import { AuthProvider, useAuth } from './context/AuthContext';
import Navbar from './components/Navbar';
import DashboardView from './components/DashboardView';
import ClientsView from './components/ClientsView';
import VendorsView from './components/VendorsView';
import RequirementsView from './components/RequirementsView';
import AllocationsView from './components/AllocationsView';
import CandidatesView from './components/CandidatesView';
import ScreeningView from './components/ScreeningView';
import InterviewsView from './components/InterviewsView';
import OffersAndJoiningView from './components/OffersAndJoiningView';
import FinanceView from './components/FinanceView';
import PerformanceView from './components/PerformanceView';
import AuditLogsView from './components/AuditLogsView';

function MainLayout() {
  const [activeTab, setActiveTab] = useState('dashboard');
  const { user } = useAuth();

  const renderContent = () => {
    switch (activeTab) {
      case 'dashboard':
        return <DashboardView setActiveTab={setActiveTab} />;
      case 'clients':
        return <ClientsView />;
      case 'vendors':
        return <VendorsView />;
      case 'requirements':
        return <RequirementsView />;
      case 'allocations':
        return <AllocationsView />;
      case 'candidates':
        return <CandidatesView />;
      case 'screening':
        return <ScreeningView />;
      case 'interviews':
        return <InterviewsView />;
      case 'offers':
        return <OffersAndJoiningView />;
      case 'finance':
        return <FinanceView />;
      case 'performance':
        return <PerformanceView />;
      case 'audit':
        return <AuditLogsView />;
      default:
        return <DashboardView setActiveTab={setActiveTab} />;
    }
  };

  return (
    <div className="min-h-screen flex flex-col bg-slate-50 text-slate-800">
      <Navbar activeTab={activeTab} setActiveTab={setActiveTab} />
      <main className="flex-1 max-w-7xl w-full mx-auto px-4 sm:px-6 lg:px-8 py-6">
        {renderContent()}
      </main>
      <footer className="bg-white border-t border-slate-200 py-4 text-center text-xs text-slate-400">
        <p>Enterprise Vendor Management System (VMS) • React Frontend & Spring Boot Backend</p>
      </footer>
    </div>
  );
}

export default function App() {
  return (
    <AuthProvider>
      <MainLayout />
    </AuthProvider>
  );
}
