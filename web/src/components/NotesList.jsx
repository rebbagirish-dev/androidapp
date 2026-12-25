import React, { useState } from 'react';
import { Plus, Search, Pin, CheckSquare, Square, Trash2, Lightbulb } from 'lucide-react';

export default function NotesList({ notes, onAddNote, onEditNote, onDeleteNote, onOpenChatVault }) {
  const [searchQuery, setSearchQuery] = useState('');
  const [bulbPressTimer, setBulbPressTimer] = useState(null);

  const filteredNotes = notes.filter(n =>
    n.title?.toLowerCase().includes(searchQuery.toLowerCase()) ||
    n.content?.toLowerCase().includes(searchQuery.toLowerCase())
  );

  const handleBulbMouseDown = () => {
    const timer = setTimeout(() => {
      onOpenChatVault();
    }, 3000); // 3 seconds long-press
    setBulbPressTimer(timer);
  };

  const handleBulbMouseUp = () => {
    if (bulbPressTimer) {
      clearTimeout(bulbPressTimer);
      setBulbPressTimer(null);
    }
  };

  return (
    <div className="flex-1 flex flex-col h-screen overflow-hidden text-white relative p-4 max-w-md mx-auto w-full">
      {/* Header & Search Bar */}
      <div className="mb-6 space-y-4">
        <h1 className="text-3xl font-extrabold tracking-tight bg-gradient-to-r from-purple-400 to-pink-400 bg-clip-text text-transparent">
          Notes & Lists
        </h1>

        <div className="relative">
          <Search className="absolute left-3.5 top-3.5 w-4 h-4 text-gray-400" />
          <input
            type="text"
            value={searchQuery}
            onChange={(e) => setSearchQuery(e.target.value)}
            placeholder="Search notes and checklists..."
            className="w-full glass-input rounded-2xl py-3 pl-10 pr-4 text-sm"
          />
        </div>
      </div>

      {/* Notes Grid List */}
      <div className="flex-1 overflow-y-auto pr-1 pb-20">
        {filteredNotes.length === 0 ? (
          <div className="h-full flex flex-col items-center justify-center text-center opacity-60 mt-16">
            {/* Lower-center Fingerprint Zone Lightbulb for Stealth Long-Press Access */}
            <button
              onMouseDown={handleBulbMouseDown}
              onMouseUp={handleBulbMouseUp}
              onTouchStart={handleBulbMouseDown}
              onTouchEnd={handleBulbMouseUp}
              className="w-24 h-24 rounded-full glass-panel flex items-center justify-center mb-4 text-amber-400 border border-amber-400/30 shadow-xl shadow-amber-500/20 active:scale-95 transition"
              title="Hold for 3 seconds to access vault"
            >
              <Lightbulb className="w-12 h-12" />
            </button>
            <p className="text-sm text-gray-400">No notes or lists found</p>
          </div>
        ) : (
          <div className="grid grid-cols-2 gap-4">
            {filteredNotes.map((note) => {
              const checklistItems = note.checklistJson ? JSON.parse(note.checklistJson) : [];
              const completedCount = checklistItems.filter(i => i.isDone).length;

              return (
                <div
                  key={note.id}
                  onClick={() => onEditNote(note)}
                  className="glass-card rounded-2xl p-4 border border-white/10 hover:border-purple-400/40 transition cursor-pointer relative group flex flex-col justify-between"
                  style={{ backgroundColor: note.color || 'rgba(255,255,255,0.06)' }}
                >
                  <div>
                    <div className="flex items-start justify-between gap-1 mb-2">
                      <h3 className="font-bold text-sm text-white line-clamp-1">{note.title || 'Untitled'}</h3>
                      {note.isPinned && <Pin className="w-3.5 h-3.5 text-purple-400 flex-shrink-0" />}
                    </div>

                    {note.isChecklist ? (
                      <div className="space-y-1 mb-3">
                        <p className="text-[11px] text-purple-300 font-semibold mb-1">
                          {completedCount}/{checklistItems.length} completed
                        </p>
                        {checklistItems.slice(0, 3).map((item, idx) => (
                          <div key={idx} className="flex items-center gap-1.5 text-xs opacity-80">
                            {item.isDone ? (
                              <CheckSquare className="w-3.5 h-3.5 text-purple-400" />
                            ) : (
                              <Square className="w-3.5 h-3.5 opacity-50" />
                            )}
                            <span className={item.isDone ? 'line-through opacity-50' : ''}>{item.text}</span>
                          </div>
                        ))}
                      </div>
                    ) : (
                      <p className="text-xs opacity-80 line-clamp-4 mb-3 font-normal leading-relaxed">
                        {note.content}
                      </p>
                    )}
                  </div>

                  <div className="flex items-center justify-between text-[10px] opacity-50 pt-2 border-t border-white/10">
                    <span>{new Date(note.timestamp).toLocaleDateString()}</span>
                    <button
                      onClick={(e) => {
                        e.stopPropagation();
                        onDeleteNote(note.id);
                      }}
                      className="p-1 hover:text-rose-400 transition"
                    >
                      <Trash2 className="w-3.5 h-3.5" />
                    </button>
                  </div>
                </div>
              );
            })}
          </div>
        )}
      </div>

      {/* Floating Add Note Action Button */}
      <button
        onClick={onAddNote}
        className="fixed bottom-6 right-6 w-14 h-14 rounded-full bg-purple-600 hover:bg-purple-500 active:scale-95 transition flex items-center justify-center text-white border border-purple-400/40 shadow-xl shadow-purple-600/40 z-30"
      >
        <Plus className="w-7 h-7" />
      </button>
    </div>
  );
}
