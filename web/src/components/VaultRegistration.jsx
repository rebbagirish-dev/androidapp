import React, { useState } from 'react';
import { Rocket, RefreshCw, KeyRound, User, ArrowRight } from 'lucide-react';

export default function VaultRegistration({ onRegister }) {
  const [alias, setAlias] = useState(localStorage.getItem('pwa_chat_username') || '');
  const [roomId, setRoomId] = useState(localStorage.getItem('pwa_chat_room_id') || 'GAR');

  const generateRoomId = () => {
    const random = 'ROOM-' + Math.random().toString(36).substring(2, 8).toUpperCase();
    setRoomId(random);
  };

  const handleSubmit = (e) => {
    e.preventDefault();
    if (alias.trim() && roomId.trim()) {
      onRegister(alias.trim(), roomId.trim());
    }
  };

  return (
    <div className="flex-1 flex flex-col items-center justify-center p-6 max-w-sm mx-auto w-full text-white">
      <div className="w-24 h-24 rounded-full glass-panel flex items-center justify-center mb-6 border border-purple-500/30 text-purple-400 shadow-xl shadow-purple-500/20">
        <Rocket className="w-12 h-12" />
      </div>

      <h1 className="text-3xl font-extrabold mb-2 text-center bg-gradient-to-r from-purple-400 to-pink-400 bg-clip-text text-transparent">
        Join Secret Vault
      </h1>
      <p className="text-sm text-gray-400 mb-8 text-center">
        Enter your agent alias and vault room code to connect
      </p>

      <form onSubmit={handleSubmit} className="w-full space-y-4">
        <div>
          <label className="block text-xs font-semibold text-gray-300 mb-1.5 uppercase tracking-wider">Agent Alias</label>
          <div className="relative">
            <User className="absolute left-3.5 top-3.5 w-5 h-5 text-purple-400" />
            <input
              type="text"
              value={alias}
              onChange={(e) => setAlias(e.target.value)}
              placeholder="e.g. RAG, Ghost, Partner"
              className="w-full glass-input rounded-2xl py-3 pl-11 pr-4 text-sm font-medium"
              required
            />
          </div>
        </div>

        <div>
          <label className="block text-xs font-semibold text-gray-300 mb-1.5 uppercase tracking-wider">Vault Room ID</label>
          <div className="relative">
            <KeyRound className="absolute left-3.5 top-3.5 w-5 h-5 text-purple-400" />
            <input
              type="text"
              value={roomId}
              onChange={(e) => setRoomId(e.target.value)}
              placeholder="e.g. GAR, ROOM-X1Y2Z3"
              className="w-full glass-input rounded-2xl py-3 pl-11 pr-12 text-sm font-medium uppercase"
              required
            />
            <button
              type="button"
              onClick={generateRoomId}
              className="absolute right-3 top-3 p-1 text-gray-400 hover:text-white transition"
              title="Generate Random Vault ID"
            >
              <RefreshCw className="w-4 h-4" />
            </button>
          </div>
        </div>

        <button
          type="submit"
          disabled={!alias.trim() || !roomId.trim()}
          className="w-full py-4 glass-panel bg-purple-600/60 hover:bg-purple-600/80 active:scale-98 transition rounded-2xl font-bold text-lg flex items-center justify-center gap-2 border border-purple-400/40 shadow-lg shadow-purple-600/30 disabled:opacity-50"
        >
          <span>Join Vault</span>
          <ArrowRight className="w-5 h-5" />
        </button>
      </form>
    </div>
  );
}
