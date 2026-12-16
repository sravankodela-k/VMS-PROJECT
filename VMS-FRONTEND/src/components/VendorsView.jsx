import React, { useState, useEffect } from 'react';
import api from '../api/client';
import { Users, Plus, Check, Search, Star, Award, CreditCard, Mail, Phone, X } from 'lucide-react';

export default function VendorsView() {
  const [vendors, setVendors] = useState([]);
  const [loading, setLoading] = useState(true);
  const [searchTerm, setSearchTerm] = useState('');
  const [showAddModal, setShowAddModal] = useState(false);
  const [showStatusModal, setShowStatusModal] = useState(false);
  const [selectedVendor, setSelectedVendor] = useState(null);
  const [statusReason, setStatusReason] = useState('');
  const [selectedTier, setSelectedTier] = useState('GOLD');

  const [formData, setFormData] = useState({
    agencyName: '',
    contactPerson: '',
    email: '',
    phone: '',
    panNumber: '',
    gstNumber: '',
    bankAccountNumber: '',
    bankIfsc: '',
  });

  const fetchVendors = async () => {
    try {
      const res = await api.get('/vendors');
      if (res.success && res.data) {
        setVendors(res.data);
      }
    } catch (err) {
      console.error(err);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    fetchVendors();
  }, []);

  const handleCreateVendor = async (e) => {
    e.preventDefault();
    try {
      await api.post('/vendors', formData);
      setShowAddModal(false);
      setFormData({ agencyName: '', contactPerson: '', email: '', phone: '', panNumber: '', gstNumber: '', bankAccountNumber: '', bankIfsc: '' });
      fetchVendors();
    } catch (err) {
      alert(err.response?.data?.message || 'Failed to register vendor');
    }
  };

  const handleUpdateStatus = async (status) => {
    if (!selectedVendor) return;
    try {
      await api.patch(`/vendors/${selectedVendor.id}/status`, {
        status,
        reason: statusReason
      });
      setShowStatusModal(false);
      setSelectedVendor(null);
      setStatusReason('');
      fetchVendors();
    } catch (err) {
      alert(err.response?.data?.message || 'Failed to update status');
    }
  };

  const handleUpdateTier = async (vendorId, tier) => {
    try {
      await api.patch(`/vendors/${vendorId}/tier`, { tier });
      fetchVendors();
    } catch (err) {
      alert('Failed to update tier');
    }
  };

  const filteredVendors = vendors.filter(v =>
    v.agencyName.toLowerCase().includes(searchTerm.toLowerCase()) ||
    v.contactPerson?.toLowerCase().includes(searchTerm.toLowerCase()) ||
    v.email.toLowerCase().includes(searchTerm.toLowerCase())
  );

  return (
    <div className="space-y-6 animate-fade-in">
      {/* Header and Controls */}
      <div className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-4 bg-white p-5 rounded-xl border border-slate-200">
        <div>
          <h2 className="text-lg font-bold text-slate-900 flex items-center gap-2">
            <Users className="w-5 h-5 text-emerald-600" />
            Staffing Vendors & Agencies (M3)
          </h2>
          <p className="text-xs text-slate-500 mt-0.5">
            Empanelment tiers (Gold, Silver, Bronze), agency agreements, and recruiter governance.
          </p>
        </div>

        <div className="flex items-center space-x-3">
          <div className="relative">
            <Search className="w-4 h-4 text-slate-400 absolute left-3 top-2.5" />
            <input
              type="text"
              placeholder="Search agencies..."
              value={searchTerm}
              onChange={(e) => setSearchTerm(e.target.value)}
              className="pl-9 pr-3 py-1.5 text-xs border border-slate-200 rounded-lg focus:outline-none focus:ring-2 focus:ring-blue-500 w-48 sm:w-64"
            />
          </div>

          <button
            onClick={() => setShowAddModal(true)}
            className="flex items-center space-x-1.5 bg-emerald-600 hover:bg-emerald-700 text-white px-3.5 py-1.5 rounded-lg text-xs font-semibold shadow-xs transition-colors"
          >
            <Plus className="w-4 h-4" />
            <span>Empanel Agency</span>
          </button>
        </div>
      </div>

      {/* Vendors Table */}
      <div className="bg-white rounded-xl border border-slate-200 overflow-hidden shadow-xs">
        <div className="overflow-x-auto">
          <table className="w-full text-left text-xs">
            <thead className="bg-slate-50 text-slate-500 uppercase tracking-wider font-semibold border-b border-slate-200">
              <tr>
                <th className="py-3 px-4">Agency Details</th>
                <th className="py-3 px-4">Empanelment Tier</th>
                <th className="py-3 px-4">Compliance & Banking</th>
                <th className="py-3 px-4">Performance Rating</th>
                <th className="py-3 px-4">Status</th>
                <th className="py-3 px-4 text-right">Actions</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100">
              {loading ? (
                <tr><td colSpan="6" className="p-8 text-center text-slate-400">Loading agencies...</td></tr>
              ) : filteredVendors.length === 0 ? (
                <tr><td colSpan="6" className="p-8 text-center text-slate-400">No staffing agencies found.</td></tr>
              ) : (
                filteredVendors.map((vendor) => (
                  <tr key={vendor.id} className="hover:bg-slate-50/70 transition-colors">
                    <td className="py-3.5 px-4">
                      <div className="font-semibold text-slate-900">{vendor.agencyName}</div>
                      <div className="text-[11px] text-slate-500 mt-0.5">Contact: {vendor.contactPerson}</div>
                      <div className="flex items-center gap-2 text-[11px] text-slate-400 mt-0.5">
                        <span className="flex items-center gap-1"><Mail className="w-3 h-3" /> {vendor.email}</span>
                        {vendor.phone && <span className="flex items-center gap-1"><Phone className="w-3 h-3" /> {vendor.phone}</span>}
                      </div>
                    </td>

                    <td className="py-3.5 px-4">
                      <select
                        value={vendor.tier}
                        onChange={(e) => handleUpdateTier(vendor.id, e.target.value)}
                        className={`text-xs font-semibold px-2 py-1 rounded border ${
                          vendor.tier === 'GOLD' ? 'bg-amber-50 text-amber-800 border-amber-300' :
                          vendor.tier === 'SILVER' ? 'bg-slate-100 text-slate-800 border-slate-300' :
                          'bg-orange-50 text-orange-800 border-orange-300'
                        }`}
                      >
                        <option value="GOLD">GOLD Tier</option>
                        <option value="SILVER">SILVER Tier</option>
                        <option value="BRONZE">BRONZE Tier</option>
                      </select>
                    </td>

                    <td className="py-3.5 px-4 text-slate-600">
                      <div className="text-[11px]">PAN: <span className="font-mono text-slate-800">{vendor.panNumber || 'N/A'}</span></div>
                      <div className="text-[11px]">GST: <span className="font-mono text-slate-800">{vendor.gstNumber || 'N/A'}</span></div>
                      {vendor.bankAccountNumber && (
                        <div className="text-[10px] text-slate-400 flex items-center gap-1 mt-0.5">
                          <CreditCard className="w-3 h-3 text-slate-400" />
                          A/C: ****{vendor.bankAccountNumber.slice(-4)} ({vendor.bankIfsc})
                        </div>
                      )}
                    </td>

                    <td className="py-3.5 px-4">
                      <div className="flex items-center gap-1 text-amber-500 font-bold">
                        <Star className="w-4 h-4 fill-amber-400" />
                        <span className="text-slate-900">{vendor.rating || 4.0}</span>
                        <span className="text-slate-400 font-normal text-[11px]">/ 5.0</span>
                      </div>
                    </td>

                    <td className="py-3.5 px-4">
                      <span className={`badge badge-${vendor.status.toLowerCase()}`}>
                        {vendor.status}
                      </span>
                    </td>

                    <td className="py-3.5 px-4 text-right space-x-2">
                      {vendor.status === 'PENDING' && (
                        <button
                          onClick={() => { setSelectedVendor(vendor); setShowStatusModal(true); }}
                          className="inline-flex items-center gap-1 px-2.5 py-1 bg-emerald-50 text-emerald-700 hover:bg-emerald-100 rounded border border-emerald-200 text-xs font-semibold"
                        >
                          <Check className="w-3.5 h-3.5" /> Verify Agency
                        </button>
                      )}
                      {vendor.status === 'APPROVED' && (
                        <span className="text-[11px] text-emerald-600 font-medium">Eligible for Allocation</span>
                      )}
                    </td>
                  </tr>
                ))
              )}
            </tbody>
          </table>
        </div>
      </div>

      {/* Add Vendor Modal */}
      {showAddModal && (
        <div className="fixed inset-0 bg-slate-900/50 backdrop-blur-xs flex items-center justify-center p-4 z-50 animate-fade-in">
          <div className="bg-white rounded-xl shadow-xl max-w-md w-full p-6 border border-slate-200">
            <div className="flex justify-between items-center mb-4">
              <h3 className="font-bold text-slate-900 text-base">Register Staffing Agency</h3>
              <button onClick={() => setShowAddModal(false)} className="text-slate-400 hover:text-slate-600">
                <X className="w-5 h-5" />
              </button>
            </div>

            <form onSubmit={handleCreateVendor} className="space-y-3 text-xs">
              <div>
                <label className="block font-semibold text-slate-700 mb-1">Agency Name *</label>
                <input
                  required
                  type="text"
                  placeholder="e.g. Apex Staffing Solutions"
                  value={formData.agencyName}
                  onChange={e => setFormData({ ...formData, agencyName: e.target.value })}
                  className="w-full px-3 py-2 border rounded-lg focus:ring-2 focus:ring-emerald-500 focus:outline-none"
                />
              </div>

              <div className="grid grid-cols-2 gap-3">
                <div>
                  <label className="block font-semibold text-slate-700 mb-1">Contact Person *</label>
                  <input
                    required
                    type="text"
                    placeholder="Full Name"
                    value={formData.contactPerson}
                    onChange={e => setFormData({ ...formData, contactPerson: e.target.value })}
                    className="w-full px-3 py-2 border rounded-lg focus:ring-2 focus:ring-emerald-500 focus:outline-none"
                  />
                </div>
                <div>
                  <label className="block font-semibold text-slate-700 mb-1">Phone</label>
                  <input
                    type="text"
                    placeholder="+91 99887 76655"
                    value={formData.phone}
                    onChange={e => setFormData({ ...formData, phone: e.target.value })}
                    className="w-full px-3 py-2 border rounded-lg focus:ring-2 focus:ring-emerald-500 focus:outline-none"
                  />
                </div>
              </div>

              <div>
                <label className="block font-semibold text-slate-700 mb-1">Official Email *</label>
                <input
                  required
                  type="email"
                  placeholder="contact@agency.com"
                  value={formData.email}
                  onChange={e => setFormData({ ...formData, email: e.target.value })}
                  className="w-full px-3 py-2 border rounded-lg focus:ring-2 focus:ring-emerald-500 focus:outline-none"
                />
              </div>

              <div className="grid grid-cols-2 gap-3">
                <div>
                  <label className="block font-semibold text-slate-700 mb-1">PAN Identifier</label>
                  <input
                    type="text"
                    placeholder="ABCDE1234F"
                    value={formData.panNumber}
                    onChange={e => setFormData({ ...formData, panNumber: e.target.value.toUpperCase() })}
                    className="w-full px-3 py-2 border rounded-lg focus:ring-2 focus:ring-emerald-500 focus:outline-none"
                  />
                </div>
                <div>
                  <label className="block font-semibold text-slate-700 mb-1">GST Number</label>
                  <input
                    type="text"
                    placeholder="27ABCDE1234F1Z5"
                    value={formData.gstNumber}
                    onChange={e => setFormData({ ...formData, gstNumber: e.target.value.toUpperCase() })}
                    className="w-full px-3 py-2 border rounded-lg focus:ring-2 focus:ring-emerald-500 focus:outline-none"
                  />
                </div>
              </div>

              <div className="grid grid-cols-2 gap-3">
                <div>
                  <label className="block font-semibold text-slate-700 mb-1">Bank A/C Number</label>
                  <input
                    type="text"
                    placeholder="Account Number"
                    value={formData.bankAccountNumber}
                    onChange={e => setFormData({ ...formData, bankAccountNumber: e.target.value })}
                    className="w-full px-3 py-2 border rounded-lg focus:ring-2 focus:ring-emerald-500 focus:outline-none"
                  />
                </div>
                <div>
                  <label className="block font-semibold text-slate-700 mb-1">Bank IFSC</label>
                  <input
                    type="text"
                    placeholder="e.g. HDFC0001234"
                    value={formData.bankIfsc}
                    onChange={e => setFormData({ ...formData, bankIfsc: e.target.value.toUpperCase() })}
                    className="w-full px-3 py-2 border rounded-lg focus:ring-2 focus:ring-emerald-500 focus:outline-none"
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
                  className="px-4 py-2 bg-emerald-600 text-white rounded-lg font-semibold hover:bg-emerald-700"
                >
                  Submit Agency
                </button>
              </div>
            </form>
          </div>
        </div>
      )}

      {/* Verify Vendor Modal */}
      {showStatusModal && selectedVendor && (
        <div className="fixed inset-0 bg-slate-900/50 backdrop-blur-xs flex items-center justify-center p-4 z-50 animate-fade-in">
          <div className="bg-white rounded-xl shadow-xl max-w-sm w-full p-6 border border-slate-200">
            <h3 className="font-bold text-slate-900 text-base mb-1">Verify Agency Empanelment</h3>
            <p className="text-xs text-slate-500 mb-4">
              Reviewing agency <strong>{selectedVendor.agencyName}</strong>.
            </p>

            <div className="mb-4">
              <label className="block text-xs font-semibold text-slate-700 mb-1">Comments / Rejection Reason</label>
              <textarea
                rows="3"
                placeholder="Optional notes or rejection explanation..."
                value={statusReason}
                onChange={e => setStatusReason(e.target.value)}
                className="w-full text-xs p-2.5 border rounded-lg focus:ring-2 focus:ring-emerald-500 focus:outline-none"
              ></textarea>
            </div>

            <div className="flex justify-end gap-2">
              <button
                onClick={() => setShowStatusModal(false)}
                className="px-3 py-1.5 border border-slate-200 text-slate-600 text-xs rounded-lg font-medium hover:bg-slate-50"
              >
                Cancel
              </button>
              <button
                onClick={() => handleUpdateStatus('REJECTED')}
                className="px-3 py-1.5 bg-red-600 text-white text-xs rounded-lg font-semibold hover:bg-red-700"
              >
                Reject Agency
              </button>
              <button
                onClick={() => handleUpdateStatus('APPROVED')}
                className="px-3.5 py-1.5 bg-emerald-600 text-white text-xs rounded-lg font-semibold hover:bg-emerald-700"
              >
                Approve Agency
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
