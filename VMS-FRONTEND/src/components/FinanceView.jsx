import React, { useState, useEffect } from 'react';
import api from '../api/client';
import { useAuth } from '../context/AuthContext';
import { DollarSign, Plus, Check, CreditCard, FileText, Download, ShieldCheck, X } from 'lucide-react';

export default function FinanceView() {
  const { user } = useAuth();
  const [invoices, setInvoices] = useState([]);
  const [joinings, setJoinings] = useState([]);
  const [loading, setLoading] = useState(true);
  const [showGenerateModal, setShowGenerateModal] = useState(false);
  const [showPaymentModal, setShowPaymentModal] = useState(false);
  const [selectedInvoice, setSelectedInvoice] = useState(null);

  const [generateForm, setGenerateForm] = useState({
    joiningId: '',
    feePercentage: 8.33,
  });

  const [paymentForm, setPaymentForm] = useState({
    amount: '',
    paymentMethod: 'BANK_TRANSFER',
    referenceNumber: 'NEFT-REF-' + Math.floor(100000 + Math.random() * 900000),
  });

  const fetchData = async () => {
    try {
      const [resInvs, resJoins] = await Promise.all([
        api.get('/invoices'),
        api.get('/joinings')
      ]);

      if (resInvs.success && resInvs.data) setInvoices(resInvs.data);
      if (resJoins.success && resJoins.data) {
        // Rule 16: Only JOINED candidates can have invoices generated!
        const joinedOnly = resJoins.data.filter(j => j.status === 'JOINED');
        setJoinings(joinedOnly);
        if (joinedOnly.length > 0 && !generateForm.joiningId) {
          setGenerateForm(prev => ({ ...prev, joiningId: joinedOnly[0].id }));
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

  const handleGenerateInvoice = async (e) => {
    e.preventDefault();
    try {
      await api.post(`/invoices/generate/${generateForm.joiningId}`, {
        feePercentage: Number(generateForm.feePercentage)
      });
      setShowGenerateModal(false);
      fetchData();
      alert('Invoice generated successfully with 18% GST calculation');
    } catch (err) {
      alert(err.response?.data?.message || 'Invoice generation failed');
    }
  };

  const handleApproveInvoice = async (id) => {
    try {
      await api.patch(`/invoices/${id}/approve`);
      fetchData();
      alert('Invoice approved and delivered to Client for payment');
    } catch (err) {
      alert(err.response?.data?.message || 'Approval failed');
    }
  };

  const handleRecordPayment = async (e) => {
    e.preventDefault();
    if (!selectedInvoice) return;

    try {
      await api.post(`/invoices/${selectedInvoice.id}/payments`, {
        amount: Number(paymentForm.amount),
        paymentMethod: paymentForm.paymentMethod,
        referenceNumber: paymentForm.referenceNumber,
      });

      setShowPaymentModal(false);
      setSelectedInvoice(null);
      fetchData();
      alert('Payment successfully cleared');
    } catch (err) {
      alert(err.response?.data?.message || 'Payment recording failed');
    }
  };

  const totalInvoiced = invoices.reduce((acc, curr) => acc + (curr.totalAmount || 0), 0);
  const totalPaid = invoices.reduce((acc, curr) => acc + (curr.paidAmount || 0), 0);
  const totalOutstanding = totalInvoiced - totalPaid;

  return (
    <div className="space-y-6 animate-fade-in">
      {/* Financial Summary Cards */}
      <div className="grid grid-cols-1 sm:grid-cols-3 gap-4">
        <div className="bg-white p-5 rounded-xl border border-slate-200 shadow-xs">
          <p className="text-xs font-semibold text-slate-500 uppercase tracking-wider">Total Commission Invoiced</p>
          <p className="text-2xl font-bold text-slate-900 mt-1">₹{totalInvoiced.toLocaleString()}</p>
          <span className="text-[11px] text-slate-400">Includes 18% GST</span>
        </div>

        <div className="bg-white p-5 rounded-xl border border-slate-200 shadow-xs">
          <p className="text-xs font-semibold text-slate-500 uppercase tracking-wider">Payments Collected</p>
          <p className="text-2xl font-bold text-emerald-600 mt-1">₹{totalPaid.toLocaleString()}</p>
          <span className="text-[11px] text-emerald-600 font-semibold">Cleared to Vendor accounts</span>
        </div>

        <div className="bg-white p-5 rounded-xl border border-slate-200 shadow-xs">
          <p className="text-xs font-semibold text-slate-500 uppercase tracking-wider">Outstanding Balance</p>
          <p className="text-2xl font-bold text-amber-600 mt-1">₹{totalOutstanding.toLocaleString()}</p>
          <span className="text-[11px] text-amber-600 font-medium">Pending client clearance</span>
        </div>
      </div>

      {/* Header and Actions */}
      <div className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-4 bg-white p-5 rounded-xl border border-slate-200">
        <div>
          <h2 className="text-lg font-bold text-slate-900 flex items-center gap-2">
            <DollarSign className="w-5 h-5 text-teal-600" />
            Vendor Invoicing & Commission Settlement (M11)
          </h2>
          <p className="text-xs text-slate-500 mt-0.5">
            Rule 16 & 17: Invoices triggered on confirmed joining with agreed commission %, statutory tax (GST 18%), and audit tracking.
          </p>
        </div>

        <button
          onClick={() => setShowGenerateModal(true)}
          className="flex items-center space-x-1.5 bg-teal-600 hover:bg-teal-700 text-white px-3.5 py-1.5 rounded-lg text-xs font-semibold shadow-xs transition-colors"
        >
          <Plus className="w-4 h-4" />
          <span>Generate Invoice</span>
        </button>
      </div>

      {/* Invoices Table */}
      <div className="bg-white rounded-xl border border-slate-200 overflow-hidden shadow-xs">
        <div className="overflow-x-auto">
          <table className="w-full text-left text-xs">
            <thead className="bg-slate-50 text-slate-500 uppercase tracking-wider font-semibold border-b border-slate-200">
              <tr>
                <th className="py-3 px-4">Invoice #</th>
                <th className="py-3 px-4">Placed Candidate</th>
                <th className="py-3 px-4">Billed Client & Vendor</th>
                <th className="py-3 px-4">Fee Breakdown</th>
                <th className="py-3 px-4">Total Amount (GST 18%)</th>
                <th className="py-3 px-4">Status</th>
                <th className="py-3 px-4 text-right">Settlement Action</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100">
              {loading ? (
                <tr><td colSpan="7" className="p-8 text-center text-slate-400">Loading invoices...</td></tr>
              ) : invoices.length === 0 ? (
                <tr><td colSpan="7" className="p-8 text-center text-slate-400">No invoices generated yet.</td></tr>
              ) : (
                invoices.map((inv) => (
                  <tr key={inv.id} className="hover:bg-slate-50/70 transition-colors">
                    <td className="py-3.5 px-4 font-mono font-bold text-blue-600">
                      {inv.invoiceNumber}
                      <div className="text-[10px] text-slate-400 font-normal">Due: {inv.dueDate}</div>
                    </td>

                    <td className="py-3.5 px-4 font-semibold text-slate-900">
                      {inv.candidateName}
                      <div className="text-[11px] text-slate-400 font-normal">CTC: ₹{(inv.ctc / 100000).toFixed(1)} LPA</div>
                    </td>

                    <td className="py-3.5 px-4">
                      <div className="font-semibold text-slate-800">{inv.clientName}</div>
                      <div className="text-[11px] text-slate-500">To: {inv.vendorName}</div>
                    </td>

                    <td className="py-3.5 px-4 text-slate-600">
                      <div>Base ({inv.feePercentage}%): <strong>₹{inv.baseAmount?.toLocaleString()}</strong></div>
                      <div className="text-[11px] text-slate-400">GST (18%): ₹{inv.gstAmount?.toLocaleString()}</div>
                    </td>

                    <td className="py-3.5 px-4 font-bold text-slate-900 text-sm">
                      ₹{inv.totalAmount?.toLocaleString()}
                      {inv.paidAmount > 0 && (
                        <div className="text-[10px] text-emerald-600 font-semibold">
                          Paid: ₹{inv.paidAmount?.toLocaleString()}
                        </div>
                      )}
                    </td>

                    <td className="py-3.5 px-4">
                      <span className={`badge badge-${inv.status.toLowerCase()}`}>
                        {inv.status?.replace('_', ' ')}
                      </span>
                    </td>

                    <td className="py-3.5 px-4 text-right space-x-2">
                      {inv.status === 'PENDING_APPROVAL' && (
                        <button
                          onClick={() => handleApproveInvoice(inv.id)}
                          className="inline-flex items-center gap-1 px-2.5 py-1 bg-teal-50 text-teal-800 hover:bg-teal-100 rounded border border-teal-200 text-xs font-semibold"
                        >
                          <Check className="w-3.5 h-3.5" /> Approve Invoice
                        </button>
                      )}

                      {inv.status === 'APPROVED' && (
                        <button
                          onClick={() => {
                            setSelectedInvoice(inv);
                            setPaymentForm(prev => ({ ...prev, amount: inv.totalAmount - (inv.paidAmount || 0) }));
                            setShowPaymentModal(true);
                          }}
                          className="inline-flex items-center gap-1 px-2.5 py-1 bg-emerald-600 hover:bg-emerald-700 text-white rounded text-xs font-semibold shadow-xs"
                        >
                          <CreditCard className="w-3.5 h-3.5" /> Record Payment
                        </button>
                      )}

                      {inv.status === 'PAID' && (
                        <span className="text-emerald-600 font-bold text-xs flex items-center justify-end gap-1">
                          <ShieldCheck className="w-4 h-4" /> Fully Cleared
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

      {/* Generate Invoice Modal */}
      {showGenerateModal && (
        <div className="fixed inset-0 bg-slate-900/50 backdrop-blur-xs flex items-center justify-center p-4 z-50 animate-fade-in">
          <div className="bg-white rounded-xl shadow-xl max-w-md w-full p-6 border border-slate-200">
            <div className="flex justify-between items-center mb-4">
              <h3 className="font-bold text-slate-900 text-base">Generate Commission Invoice</h3>
              <button onClick={() => setShowGenerateModal(false)} className="text-slate-400 hover:text-slate-600">
                <X className="w-5 h-5" />
              </button>
            </div>

            <form onSubmit={handleGenerateInvoice} className="space-y-3.5 text-xs">
              <div>
                <label className="block font-semibold text-slate-700 mb-1">Select Confirmed Joined Candidate *</label>
                {joinings.length === 0 ? (
                  <p className="text-xs text-rose-600 bg-rose-50 p-2.5 rounded border border-rose-200">
                    No confirmed joinings available yet. Candidates must complete onboarding and have actual joining date verified before invoicing (Rule 16).
                  </p>
                ) : (
                  <select
                    required
                    value={generateForm.joiningId}
                    onChange={e => setGenerateForm({ ...generateForm, joiningId: e.target.value })}
                    className="w-full px-3 py-2 border rounded-lg focus:ring-2 focus:ring-teal-500 focus:outline-none"
                  >
                    {joinings.map(j => (
                      <option key={j.id} value={j.id}>
                        {j.candidateName} — {j.clientName} (Vendor: {j.vendorName})
                      </option>
                    ))}
                  </select>
                )}
              </div>

              <div>
                <label className="block font-semibold text-slate-700 mb-1">Agreed Commission Fee (%) *</label>
                <input
                  required
                  type="number"
                  step="0.01"
                  value={generateForm.feePercentage}
                  onChange={e => setGenerateForm({ ...generateForm, feePercentage: e.target.value })}
                  placeholder="8.33"
                  className="w-full px-3 py-2 border rounded-lg focus:ring-2 focus:ring-teal-500 focus:outline-none"
                />
                <p className="text-[10px] text-slate-400 mt-1">Standard market rate is 8.33% (~1 month CTC). 18% GST will be applied automatically.</p>
              </div>

              <div className="flex justify-end gap-2 pt-4 border-t border-slate-100">
                <button
                  type="button"
                  onClick={() => setShowGenerateModal(false)}
                  className="px-4 py-2 border border-slate-200 text-slate-600 rounded-lg font-medium hover:bg-slate-50"
                >
                  Cancel
                </button>
                <button
                  type="submit"
                  disabled={joinings.length === 0}
                  className="px-4 py-2 bg-teal-600 disabled:opacity-50 text-white rounded-lg font-semibold hover:bg-teal-700"
                >
                  Generate Invoice
                </button>
              </div>
            </form>
          </div>
        </div>
      )}

      {/* Record Payment Modal */}
      {showPaymentModal && selectedInvoice && (
        <div className="fixed inset-0 bg-slate-900/50 backdrop-blur-xs flex items-center justify-center p-4 z-50 animate-fade-in">
          <div className="bg-white rounded-xl shadow-xl max-w-sm w-full p-6 border border-slate-200">
            <h3 className="font-bold text-slate-900 text-base mb-1">Record Client Payment</h3>
            <p className="text-xs text-slate-500 mb-4">
              Recording payment for Invoice <strong>{selectedInvoice.invoiceNumber}</strong>.
            </p>

            <form onSubmit={handleRecordPayment} className="space-y-3.5 text-xs">
              <div>
                <label className="block font-semibold text-slate-700 mb-1">Amount to Pay (₹) *</label>
                <input
                  required
                  type="number"
                  step="1"
                  value={paymentForm.amount}
                  onChange={e => setPaymentForm({ ...paymentForm, amount: e.target.value })}
                  className="w-full px-3 py-2 border rounded-lg focus:ring-2 focus:ring-emerald-500 focus:outline-none font-bold"
                />
              </div>

              <div>
                <label className="block font-semibold text-slate-700 mb-1">Payment Method</label>
                <select
                  value={paymentForm.paymentMethod}
                  onChange={e => setPaymentForm({ ...paymentForm, paymentMethod: e.target.value })}
                  className="w-full px-3 py-2 border rounded-lg focus:ring-2 focus:ring-emerald-500 focus:outline-none"
                >
                  <option value="BANK_TRANSFER">NEFT / RTGS Bank Transfer</option>
                  <option value="CHEQUE">Corporate Cheque</option>
                  <option value="ONLINE">Corporate Online Portal</option>
                </select>
              </div>

              <div>
                <label className="block font-semibold text-slate-700 mb-1">Reference / UTR Number *</label>
                <input
                  required
                  type="text"
                  value={paymentForm.referenceNumber}
                  onChange={e => setPaymentForm({ ...paymentForm, referenceNumber: e.target.value })}
                  className="w-full px-3 py-2 border rounded-lg focus:ring-2 focus:ring-emerald-500 focus:outline-none font-mono"
                />
              </div>

              <div className="flex justify-end gap-2 pt-4 border-t border-slate-100">
                <button
                  type="button"
                  onClick={() => setShowPaymentModal(false)}
                  className="px-4 py-2 border border-slate-200 text-slate-600 rounded-lg font-medium hover:bg-slate-50"
                >
                  Cancel
                </button>
                <button
                  type="submit"
                  className="px-4 py-2 bg-emerald-600 text-white rounded-lg font-semibold hover:bg-emerald-700"
                >
                  Confirm Payment
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
}
