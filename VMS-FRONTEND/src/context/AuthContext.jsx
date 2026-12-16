import React, { createContext, useContext, useState, useEffect } from 'react';
import api from '../api/client';

const AuthContext = createContext(null);

export const PRESET_ACCOUNTS = [
  { role: 'SUPER_ADMIN', email: 'admin@vms.com', label: 'Super Admin', desc: 'Full platform governance & approvals' },
  { role: 'CLIENT_ADMIN', email: 'client@acme.com', label: 'Client Admin (Acme)', desc: 'Post requirements & hire' },
  { role: 'VENDOR_ADMIN', email: 'vendor@apexstaffing.com', label: 'Vendor Admin (Apex)', desc: 'Manage agency & allocations' },
  { role: 'VENDOR_RECRUITER', email: 'recruiter@apexstaffing.com', label: 'Vendor Recruiter', desc: 'Source & submit candidates' },
  { role: 'INTERNAL_RECRUITER', email: 'screener@vms.com', label: 'Internal Recruiter', desc: 'Screen & coordinate' }
];

export const AuthProvider = ({ children }) => {
  const [user, setUser] = useState(() => {
    const saved = localStorage.getItem('vms_user');
    return saved ? JSON.parse(saved) : null;
  });
  const [token, setToken] = useState(() => localStorage.getItem('vms_token'));
  const [loading, setLoading] = useState(false);

  // Default to Super Admin on first launch for ease of demo
  useEffect(() => {
    if (!token) {
      switchRole('SUPER_ADMIN');
    }
  }, []);

  const login = async (email, password) => {
    setLoading(true);
    try {
      const res = await api.post('/auth/login', { email, password });
      if (res.success && res.data) {
        setUser(res.data);
        setToken(res.data.token);
        localStorage.setItem('vms_user', JSON.stringify(res.data));
        localStorage.setItem('vms_token', res.data.token);
        return { success: true };
      }
      return { success: false, message: res.message };
    } catch (err) {
      return { success: false, message: err.response?.data?.message || err.message };
    } finally {
      setLoading(false);
    }
  };

  const switchRole = async (targetRole) => {
    const account = PRESET_ACCOUNTS.find(a => a.role === targetRole) || PRESET_ACCOUNTS[0];
    return await login(account.email, 'Password123!');
  };

  const logout = () => {
    setUser(null);
    setToken(null);
    localStorage.removeItem('vms_user');
    localStorage.removeItem('vms_token');
  };

  return (
    <AuthContext.Provider value={{ user, token, loading, login, switchRole, logout }}>
      {children}
    </AuthContext.Provider>
  );
};

export const useAuth = () => useContext(AuthContext);
