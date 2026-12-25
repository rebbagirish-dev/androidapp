import React, { useState } from 'react';
import { Check, CheckCheck, Trash2, Copy, Heart, ThumbsUp, Laugh, Flame } from 'lucide-react';

export default function ChatBubble({ message, isFromUser, onReaction, onDelete, isDark = true }) {
  const [showMenu, setShowMenu] = useState(false);

  // Link parser for clickable URLs
  const renderMessageText = (text) => {
    if (!text) return null;
    const urlRegex = /(https?:\/\/[^\s]+|www\.[^\s]+)/g;
    const parts = text.split(urlRegex);

    return parts.map((part, i) => {
      if (part.match(urlRegex)) {
        const href = part.startsWith('www.') ? `https://${part}` : part;
        return (
          <a
            key={i}
            href={href}
            target="_blank"
            rel="noopener noreferrer"
            className="underline font-semibold text-cyan-300 hover:text-cyan-200 break-all"
            onClick={(e) => e.stopPropagation()}
          >
            {part}
          </a>
        );
      }
      return part;
    });
  };

  const formattedTime = new Date(message.timestamp).toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' });
  const reactionsMap = message.reactions ? JSON.parse(message.reactions) : {};

  return (
    <div className={`flex flex-col mb-3 ${isFromUser ? 'items-end' : 'items-start'}`}>
      <div
        onContextMenu={(e) => {
          e.preventDefault();
          setShowMenu(true);
        }}
        onClick={() => setShowMenu(prev => !prev)}
        className={`relative max-w-[80%] rounded-3xl px-4 py-2.5 transition-all shadow-md cursor-pointer ${
          isFromUser
            ? 'bg-[#6750A4]/90 text-white rounded-br-sm border border-white/20'
            : isDark
            ? 'bg-[#2A2B36]/80 text-white/95 rounded-bl-sm border border-white/10'
            : 'bg-[#EFEFF8] text-gray-900 rounded-bl-sm border border-gray-300'
        }`}
      >
        {/* Reply Preview if exists */}
        {message.replyToText && (
          <div className="mb-2 p-2 rounded-xl bg-white/10 text-xs border-l-2 border-purple-400">
            <span className="font-bold text-purple-300 block">{message.replyToSender || 'Unknown'}</span>
            <span className="truncate block opacity-80">{message.replyToText}</span>
          </div>
        )}

        {/* Media Image if exists */}
        {message.imagePath && (
          <img
            src={message.imagePath}
            alt="Attachment"
            className="rounded-2xl max-h-64 object-cover mb-2 border border-white/20"
          />
        )}

        {/* Message Text */}
        <p className="text-sm font-medium leading-relaxed whitespace-pre-wrap break-words">
          {message.isDeleted ? (
            <span className="italic opacity-60">🚫 This message was deleted</span>
          ) : (
            renderMessageText(message.messageText)
          )}
        </p>

        {/* Reactions List */}
        {Object.keys(reactionsMap).length > 0 && !message.isDeleted && (
          <div className="flex gap-1 mt-1.5 flex-wrap">
            {Object.entries(reactionsMap).map(([user, emoji]) => (
              <span key={user} className="bg-white/20 px-2 py-0.5 rounded-full text-xs font-semibold backdrop-blur-sm">
                {emoji}
              </span>
            ))}
          </div>
        )}

        {/* Timestamp & Status checkmarks */}
        <div className="flex items-center justify-end gap-1 text-[10px] opacity-70 mt-1">
          {message.isEdited && !message.isDeleted && <span className="italic mr-1">edited</span>}
          <span>{formattedTime}</span>
          {isFromUser && !message.isDeleted && (
            <span>
              {message.status === 'READ' ? (
                <CheckCheck className="w-3.5 h-3.5 text-cyan-400 inline" />
              ) : (
                <Check className="w-3.5 h-3.5 opacity-70 inline" />
              )}
            </span>
          )}
        </div>
      </div>

      {/* Context Menu Modal / Dropdown for Reactions & Actions */}
      {showMenu && !message.isDeleted && (
        <div
          className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/60 backdrop-blur-sm"
          onClick={() => setShowMenu(false)}
        >
          <div
            className="glass-panel p-4 rounded-3xl max-w-xs w-full space-y-3 bg-[#181824]/90 border border-white/20"
            onClick={(e) => e.stopPropagation()}
          >
            {/* Quick Emoji Reaction Row */}
            <div className="flex justify-between p-2 glass-card rounded-2xl">
              {['👍', '❤️', '😂', '😮', '😢', '🔥', '💯'].map((emoji) => (
                <button
                  key={emoji}
                  onClick={() => {
                    onReaction(message, emoji);
                    setShowMenu(false);
                  }}
                  className="text-xl hover:scale-125 transition transform"
                >
                  {emoji}
                </button>
              ))}
            </div>

            <div className="space-y-1">
              <button
                onClick={() => {
                  navigator.clipboard.writeText(message.messageText);
                  setShowMenu(false);
                }}
                className="w-full py-2 px-3 hover:bg-white/10 rounded-xl text-xs font-semibold flex items-center gap-2 text-left"
              >
                <Copy className="w-4 h-4" /> Copy Text
              </button>
              <button
                onClick={() => {
                  onDelete(message, true);
                  setShowMenu(false);
                }}
                className="w-full py-2 px-3 hover:bg-rose-500/20 text-rose-400 rounded-xl text-xs font-semibold flex items-center gap-2 text-left"
              >
                <Trash2 className="w-4 h-4" /> Delete for Everyone
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
