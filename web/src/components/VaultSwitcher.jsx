import React, { useState } from 'react';
import { X, CheckCircle, Trash2, Plus, RefreshCw, KeyRound, User } from 'lucide-react';

export default function VaultSwitcher({ isOpen, onClose, savedVaults, activeRoomId, onSwitch, onDelete, onAdd }) {
  const [showAddModal, setShowAddModal] = useState(false);
  const [newRoomId, setNewRoomId] = useState('');
  const [newAlias, setNewAlias] = useState('');

  if (!isOpen) return null;

  const handleAddSubmit = (e) => {
    e.preventDefault();
    if (newRoomId.trim() && newAlias.trim()) {
      onAdd(newRoomId.trim(), newAlias.trim());
      setShowAddModal(false);
      setNewRoomId('');
      setNewAlias('');
    }
  };

  const generateRandom = () => {
    setNewRoomId('ROOM-' + Math.random().toString(36).substring(2, 8).toUpperCase());
  };

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/70 backdrop-blur-sm animate-fade-in">
      <div className="w-full max-w-sm glass-panel rounded-3xl p-6 border border-white/20 shadow-2xl relative bg-[#181824]/90">
        <div className="flex items-center justify-between mb-4">
          <h3 className="text-lg font-bold text-white">Active Vaults & Rooms</h3>
          <button onClick={onClose} className="p-1.5 rounded-full hover:bg-white/10 text-gray-400 hover:text-white transition">
            <X className="w-5 h-5" />
          </button>
        </div>

        {/* Vaults List */}
        <div className="space-y-3 max-h-64 overflow-y-auto pr-1 mb-6">
          {savedVaults.map((vault) => {
            const isSelected = vault.roomId === activeRoomId;
            return (
              <div
                key={vault.roomId}
                onClick={() => {
                  onSwitch(vault);
                  onClose();
                }}
                className={`p-3.5 rounded-2xl border transition cursor-pointer flex items-center justify-between ${
                  isSelected
                    ? 'bg-purple-600/30 border-purple-500/80 shadow-md shadow-purple-500/20'
                    : 'glass-card border-white/10 hover:bg-white/10'
                }`}
              >
                <div>
                  <h4 className="font-bold text-sm text-white">{vault.roomId}</h4>
                  <p className="text-xs text-gray-400">Alias: {vault.alias}</p>
                </div>

                <div className="flex items-center gap-2" onClick={(e) => e.stopPropagation()}>
                  {isSelected && <CheckCircle className="w-5 h-5 text-purple-400" />}
                  <button
                    onClick={() => onDelete(vault.roomId)}
                    className="p-1 text-rose-400 hover:text-rose-300 transition"
                    title="Remove Vault"
                  >
                    <Trash2 className="w-4 h-4" />
                  </button>
                </div>
              </div>
            );
          })}
        </div>

        {/* Add New Room Button */}
        <button
          onClick={() => setShowAddModal(true)}
          className="w-full py-3 glass-panel bg-purple-600/50 hover:bg-purple-600/70 transition rounded-2xl font-bold text-sm flex items-center justify-center gap-2 border border-purple-400/30"
        >
          <Plus className="w-4 h-4" />
          <span>Join / Create New Room</span>
        </button>

        {/* Add Modal Sub-dialog */}
        {showAddModal && (
          <div className="fixed inset-0 z-60 flex items-center justify-center p-4 bg-black/80 backdrop-blur-md">
            <div className="w-full max-w-xs glass-panel rounded-2xl p-5 border border-white/20 bg-[#12121C]">
              <h4 className="font-bold text-base mb-3 text-white">Join / Create Vault</h4>
              <form onSubmit={handleAddSubmit} className="space-y-3">
                <div>
                  <label className="block text-xs font-semibold text-gray-400 mb-1">Agent Alias</label>
                  <input
                    type="text"
                    value={newAlias}
                    onChange={(e) => setNewAlias(e.target.value)}
                    placeholder="e.g. RAG"
                    className="w-full glass-input rounded-xl px-3 py-2 text-sm"
                    required
                  />
                </div>
                <div>
                  <label className="block text-xs font-semibold text-gray-400 mb-1">Vault ID</label>
                  <div className="relative">
                    <input
                      type="text"
                      value={newRoomId}
                      onChange={(e) => setNewRoomId(e.target.value)}
                      placeholder="e.g. ROOM-X1Y2Z3"
                      className="w-full glass-input rounded-xl px-3 py-2 pr-8 text-sm uppercase"
                      required
                    />
                    <button
                      type="button"
                      onClick={generateRandom}
                      className="absolute right-2 top-2 text-gray-400 hover:text-white"
                    >
                      <RefreshCw className="w-4 h-4" />
                    </button>
                  </div>
                </div>

                <div className="flex gap-2 pt-2">
                  <button
                    type="button"
                    onClick={() => setShowAddModal(false)}
                    className="flex-1 py-2 glass-panel hover:bg-white/10 rounded-xl text-xs font-semibold"
                  >
                    Cancel
                  </button>
                  <button
                    type="submit"
                    className="flex-1 py-2 bg-purple-600 hover:bg-purple-700 rounded-xl text-xs font-bold text-white shadow-md shadow-purple-600/30"
                  >
                    Join Vault
                  </button>
                </div>
              </form>
            </div>
          </div>
        )}
      </div>
    </div>
  );
}
