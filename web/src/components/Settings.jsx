import React, { useState } from 'react';
import { ArrowLeft, Heart, Copy, RefreshCw, Sparkles } from 'lucide-react';
import { generateLoveMessage } from '../utils/loveMessageGenerator';

export default function Settings({ username, onBack, themeMode, onUpdateThemeMode }) {
  const isRagUser = username?.trim()?.toUpperCase() === 'RAG';
  const [loveMsg, setLoveMsg] = useState(localStorage.getItem('pwa_daily_love_message') || '');
  const [copied, setCopied] = useState(false);

  const handleGenerateMsg = () => {
    const newMsg = generateLoveMessage();
    setLoveMsg(newMsg);
  };

  const handleCopy = () => {
    if (loveMsg) {
      navigator.clipboard.writeText(loveMsg);
      setCopied(true);
      setTimeout(() => setCopied(false), 2000);
    }
  };

  return (
    <div className="flex-1 flex flex-col h-screen overflow-hidden text-white relative p-4 max-w-md mx-auto w-full">
      {/* Top Bar */}
      <div className="flex items-center justify-between mb-6 pb-3 border-b border-white/10">
        <button onClick={onBack} className="p-2 rounded-full hover:bg-white/10 transition">
          <ArrowLeft className="w-5 h-5" />
        </button>
        <h2 className="text-xl font-bold">Settings</h2>
        <div className="w-9" />
      </div>

      <div className="flex-1 overflow-y-auto space-y-6">
        {/* Glass UI Theme Settings */}
        <div>
          <h3 className="text-sm font-bold text-purple-400 mb-3 uppercase tracking-wider">Glass UI Theme Mode</h3>
          <div className="flex gap-2">
            {[
              { id: 0, label: 'System Default' },
              { id: 1, label: 'Glass Dark' },
              { id: 2, label: 'Glass Light' }
            ].map((mode) => (
              <button
                key={mode.id}
                onClick={() => onUpdateThemeMode(mode.id)}
                className={`flex-1 py-3 rounded-2xl text-xs font-bold transition border ${
                  themeMode === mode.id
                    ? 'bg-purple-600/40 border-purple-400 text-white shadow-lg shadow-purple-500/20'
                    : 'glass-card border-white/10 text-gray-400 hover:bg-white/10'
                }`}
              >
                {mode.label}
              </button>
            ))}
          </div>
        </div>

        {/* Express Your Love Generator (Restricted Exclusively to Username RAG) */}
        {isRagUser && (
          <div className="space-y-3">
            <h3 className="text-sm font-bold text-purple-400 uppercase tracking-wider">Express Your Love</h3>

            <div className="glass-panel rounded-3xl p-5 border border-pink-500/30 bg-pink-500/10 space-y-4">
              <div className="flex items-center gap-2">
                <Heart className="w-6 h-6 text-pink-500 fill-pink-500" />
                <h4 className="font-bold text-base text-white">Message for Girlfriend / Wife</h4>
              </div>

              {loveMsg ? (
                <div className="space-y-4">
                  <p className="text-sm text-gray-200 leading-relaxed font-medium bg-black/20 p-4 rounded-2xl border border-white/10">
                    "{loveMsg}"
                  </p>
                  <div className="flex gap-2">
                    <button
                      onClick={handleCopy}
                      className="flex-1 py-3 bg-purple-600 hover:bg-purple-500 rounded-2xl font-bold text-xs flex items-center justify-center gap-1.5 shadow-md shadow-purple-600/30"
                    >
                      <Copy className="w-4 h-4" />
                      <span>{copied ? 'Copied!' : 'Copy Message'}</span>
                    </button>
                    <button
                      onClick={handleGenerateMsg}
                      className="flex-1 py-3 glass-card hover:bg-white/10 border border-white/20 rounded-2xl font-bold text-xs flex items-center justify-center gap-1.5"
                    >
                      <RefreshCw className="w-4 h-4" />
                      <span>New Message</span>
                    </button>
                  </div>
                </div>
              ) : (
                <div className="space-y-3">
                  <p className="text-xs text-gray-300">
                    Generate a natural, everyday 4-sentence message in Telugu (typed in English script) expressing your love and care.
                  </p>
                  <button
                    onClick={handleGenerateMsg}
                    className="w-full py-3 bg-gradient-to-r from-pink-500 to-purple-600 hover:opacity-90 rounded-2xl font-bold text-sm flex items-center justify-center gap-2 shadow-lg shadow-pink-500/30"
                  >
                    <Sparkles className="w-5 h-5" />
                    <span>Generate Love Message</span>
                  </button>
                </div>
              )}
            </div>
          </div>
        )}
      </div>
    </div>
  );
}
