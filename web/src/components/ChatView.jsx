import React, { useState, useEffect, useRef } from 'react';
import { ArrowLeft, Send, Paperclip, ChevronDown, Search, MoreVertical, Trash2, Settings, Image as ImageIcon, X } from 'lucide-react';
import ChatBubble from './ChatBubble';

export default function ChatView({
  socket,
  username,
  roomId,
  savedVaults,
  messages,
  presence,
  isRagUser,
  onSendMessage,
  onClearHistory,
  onReaction,
  onDeleteMessage,
  onOpenVaultSwitcher,
  onOpenSettings,
  onOpenMediaGallery,
  onBackToNotes,
  isDark = true
}) {
  const [inputText, setInputText] = useState('');
  const [searchQuery, setSearchQuery] = useState('');
  const [showSearch, setShowSearch] = useState(false);
  const [showMenu, setShowMenu] = useState(false);
  const messagesEndRef = useRef(null);

  useEffect(() => {
    messagesEndRef.current?.scrollIntoView({ behavior: 'smooth' });
  }, [messages]);

  const handleSend = (e) => {
    e.preventDefault();
    if (inputText.trim()) {
      onSendMessage(inputText.trim());
      setInputText('');
    }
  };

  const filteredMessages = searchQuery
    ? messages.filter(m => m.messageText?.toLowerCase().includes(searchQuery.toLowerCase()))
    : messages;

  const formattedLastSeen = presence?.lastSeenAt
    ? `Last seen at ${new Date(presence.lastSeenAt).toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' })}`
    : 'Offline';

  return (
    <div className="flex-1 flex flex-col h-screen overflow-hidden text-white relative">
      {/* Top Header Bar */}
      <header className="glass-panel sticky top-0 z-30 px-4 py-3 flex items-center justify-between border-b border-white/10">
        <div className="flex items-center gap-3">
          <button onClick={onBackToNotes} className="p-2 rounded-full hover:bg-white/10 transition">
            <ArrowLeft className="w-5 h-5" />
          </button>

          {/* User / Room Title */}
          {isRagUser ? (
            <div className="flex flex-col items-center">
              <div className="flex items-center gap-2">
                <span
                  onClick={onOpenMediaGallery}
                  className="font-bold text-base cursor-pointer hover:underline"
                >
                  {presence?.userId?.toUpperCase() || 'Vault Partner'}
                </span>
                <button
                  onClick={onOpenVaultSwitcher}
                  className="px-2 py-0.5 glass-card rounded-xl text-xs font-bold text-purple-300 flex items-center gap-1 border border-purple-500/30 hover:bg-purple-500/20 transition"
                >
                  <span>{roomId}</span>
                  <ChevronDown className="w-3.5 h-3.5" />
                </button>
              </div>
              <div className="flex items-center gap-1.5 text-xs">
                <span className={`w-2 h-2 rounded-full ${presence?.isOnline ? 'bg-emerald-400 animate-pulse' : 'bg-gray-400'}`} />
                <span className={presence?.isOnline ? 'text-emerald-400 font-medium' : 'text-gray-400'}>
                  {presence?.isTyping ? 'Typing...' : (presence?.isOnline ? 'Online' : formattedLastSeen)}
                </span>
              </div>
            </div>
          ) : (
            <div
              onClick={onOpenMediaGallery}
              className="flex flex-col cursor-pointer"
            >
              <h1 className="text-xl font-black text-white tracking-wide">
                {presence?.userId?.toUpperCase() || 'Vault Partner'}
              </h1>
              <div className="flex items-center gap-1.5 text-xs">
                <span className={`w-2 h-2 rounded-full ${presence?.isOnline ? 'bg-emerald-400 animate-pulse' : 'bg-gray-400'}`} />
                <span className={presence?.isOnline ? 'text-emerald-400 font-medium' : 'text-gray-400'}>
                  {presence?.isTyping ? 'Typing...' : (presence?.isOnline ? 'Online' : formattedLastSeen)}
                </span>
              </div>
            </div>
          )}
        </div>

        {/* Action Menu */}
        <div className="relative">
          <button onClick={() => setShowMenu(prev => !prev)} className="p-2 rounded-full hover:bg-white/10 transition">
            <MoreVertical className="w-5 h-5" />
          </button>

          {showMenu && (
            <div className="absolute right-0 top-12 z-50 glass-panel rounded-2xl p-2 w-48 space-y-1 bg-[#181824]/95 border border-white/20 shadow-xl">
              <button
                onClick={() => { setShowSearch(prev => !prev); setShowMenu(false); }}
                className="w-full py-2 px-3 hover:bg-white/10 rounded-xl text-xs font-semibold flex items-center gap-2 text-left"
              >
                <Search className="w-4 h-4" /> {showSearch ? 'Hide Search' : 'Search Messages'}
              </button>
              <button
                onClick={() => { onOpenMediaGallery(); setShowMenu(false); }}
                className="w-full py-2 px-3 hover:bg-white/10 rounded-xl text-xs font-semibold flex items-center gap-2 text-left"
              >
                <ImageIcon className="w-4 h-4" /> Shared Media Gallery
              </button>
              {isRagUser && (
                <button
                  onClick={() => { onOpenVaultSwitcher(); setShowMenu(false); }}
                  className="w-full py-2 px-3 hover:bg-white/10 rounded-xl text-xs font-semibold flex items-center gap-2 text-left"
                >
                  <ChevronDown className="w-4 h-4" /> Switch Room / Vault
                </button>
              )}
              <button
                onClick={() => { onOpenSettings(); setShowMenu(false); }}
                className="w-full py-2 px-3 hover:bg-white/10 rounded-xl text-xs font-semibold flex items-center gap-2 text-left"
              >
                <Settings className="w-4 h-4" /> Settings
              </button>
              <button
                onClick={() => { onClearHistory(); setShowMenu(false); }}
                className="w-full py-2 px-3 hover:bg-rose-500/20 text-rose-400 rounded-xl text-xs font-semibold flex items-center gap-2 text-left"
              >
                <Trash2 className="w-4 h-4" /> Clear History (Everyone)
              </button>
            </div>
          )}
        </div>
      </header>

      {/* Search Input Bar if Active */}
      {showSearch && (
        <div className="p-2 glass-panel border-b border-white/10 flex items-center gap-2">
          <Search className="w-4 h-4 text-purple-400 ml-2" />
          <input
            type="text"
            value={searchQuery}
            onChange={(e) => setSearchQuery(e.target.value)}
            placeholder="Search in chat..."
            className="flex-1 bg-transparent border-none text-sm text-white focus:outline-none"
          />
          <button onClick={() => setSearchQuery('')} className="p-1 text-gray-400 hover:text-white">
            <X className="w-4 h-4" />
          </button>
        </div>
      )}

      {/* Messages Scroll View */}
      <div className="flex-1 overflow-y-auto p-4 space-y-2">
        {filteredMessages.length === 0 ? (
          <div className="h-full flex flex-col items-center justify-center text-gray-500 opacity-60">
            <p className="text-sm font-medium">No messages in this vault yet</p>
          </div>
        ) : (
          filteredMessages.map((msg) => (
            <ChatBubble
              key={msg.id || msg.firestoreDocumentName}
              message={msg}
              isFromUser={msg.sender === username}
              onReaction={onReaction}
              onDelete={onDeleteMessage}
              isDark={isDark}
            />
          ))
        )}
        <div ref={messagesEndRef} />
      </div>

      {/* Input Row Footer */}
      <form onSubmit={handleSend} className="p-3 glass-panel border-t border-white/10 flex items-center gap-2">
        <input
          type="text"
          value={inputText}
          onChange={(e) => setInputText(e.target.value)}
          placeholder="Message..."
          className="flex-1 glass-input rounded-full px-4 py-3 text-sm font-medium"
        />

        <button
          type="submit"
          disabled={!inputText.trim()}
          className="w-11 h-11 rounded-full bg-purple-600/80 hover:bg-purple-600 active:scale-95 transition flex items-center justify-center text-white border border-purple-400/40 shadow-lg shadow-purple-600/30 disabled:opacity-40"
        >
          <Send className="w-5 h-5" />
        </button>
      </form>
    </div>
  );
}
