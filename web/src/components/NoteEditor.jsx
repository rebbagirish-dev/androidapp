import React, { useState } from 'react';
import { ArrowLeft, Save, Pin, CheckSquare, Square, Plus, Trash2 } from 'lucide-react';

export default function NoteEditor({ note, onSave, onBack }) {
  const [title, setTitle] = useState(note?.title || '');
  const [content, setContent] = useState(note?.content || '');
  const [isChecklist, setIsChecklist] = useState(note?.isChecklist || false);
  const [checklistItems, setChecklistItems] = useState(
    note?.checklistJson ? JSON.parse(note.checklistJson) : []
  );
  const [newItemText, setNewItemText] = useState('');
  const [isPinned, setIsPinned] = useState(note?.isPinned || false);

  const handleAddChecklistItem = (e) => {
    e.preventDefault();
    if (newItemText.trim()) {
      setChecklistItems([...checklistItems, { text: newItemText.trim(), isDone: false }]);
      setNewItemText('');
    }
  };

  const toggleItemDone = (index) => {
    const updated = [...checklistItems];
    updated[index].isDone = !updated[index].isDone;
    setChecklistItems(updated);
  };

  const removeItem = (index) => {
    setChecklistItems(checklistItems.filter((_, i) => i !== index));
  };

  const handleSave = () => {
    onSave({
      id: note?.id || Date.now(),
      title: title.trim(),
      content: content.trim(),
      isChecklist,
      checklistJson: JSON.stringify(checklistItems),
      isPinned,
      timestamp: Date.now()
    });
    onBack();
  };

  return (
    <div className="flex-1 flex flex-col h-screen overflow-hidden text-white relative p-4 max-w-md mx-auto w-full">
      {/* Top Action Bar */}
      <div className="flex items-center justify-between mb-6 pb-3 border-b border-white/10">
        <button onClick={onBack} className="p-2 rounded-full hover:bg-white/10 transition">
          <ArrowLeft className="w-5 h-5" />
        </button>

        <div className="flex items-center gap-2">
          <button
            onClick={() => setIsPinned(!isPinned)}
            className={`p-2 rounded-full transition ${isPinned ? 'bg-purple-500/30 text-purple-400' : 'hover:bg-white/10 text-gray-400'}`}
          >
            <Pin className="w-5 h-5" />
          </button>
          <button
            onClick={handleSave}
            className="px-4 py-2 glass-panel bg-purple-600/70 hover:bg-purple-600 rounded-xl font-bold text-sm flex items-center gap-1.5 border border-purple-400/40"
          >
            <Save className="w-4 h-4" />
            <span>Save</span>
          </button>
        </div>
      </div>

      {/* Mode Switcher */}
      <div className="flex gap-2 mb-4">
        <button
          onClick={() => setIsChecklist(false)}
          className={`flex-1 py-2 rounded-xl text-xs font-bold transition border ${
            !isChecklist ? 'bg-purple-600/40 border-purple-500 text-white' : 'glass-card border-white/10 text-gray-400'
          }`}
        >
          Text Note
        </button>
        <button
          onClick={() => setIsChecklist(true)}
          className={`flex-1 py-2 rounded-xl text-xs font-bold transition border ${
            isChecklist ? 'bg-purple-600/40 border-purple-500 text-white' : 'glass-card border-white/10 text-gray-400'
          }`}
        >
          Checklist
        </button>
      </div>

      {/* Note Title Input */}
      <input
        type="text"
        value={title}
        onChange={(e) => setTitle(e.target.value)}
        placeholder="Title..."
        className="w-full glass-input rounded-2xl p-4 text-lg font-bold mb-4"
      />

      {/* Content Editor */}
      <div className="flex-1 overflow-y-auto">
        {isChecklist ? (
          <div className="space-y-3">
            {/* Add Checklist Item Form */}
            <form onSubmit={handleAddChecklistItem} className="flex gap-2">
              <input
                type="text"
                value={newItemText}
                onChange={(e) => setNewItemText(e.target.value)}
                placeholder="Add new list item..."
                className="flex-1 glass-input rounded-xl px-3 py-2 text-sm"
              />
              <button
                type="submit"
                className="px-3 py-2 bg-purple-600 hover:bg-purple-500 rounded-xl font-bold text-xs"
              >
                <Plus className="w-4 h-4" />
              </button>
            </form>

            {/* List Items */}
            <div className="space-y-2 pt-2">
              {checklistItems.map((item, index) => (
                <div key={index} className="flex items-center justify-between p-3 glass-card rounded-xl">
                  <div className="flex items-center gap-2 cursor-pointer flex-1" onClick={() => toggleItemDone(index)}>
                    {item.isDone ? (
                      <CheckSquare className="w-5 h-5 text-purple-400" />
                    ) : (
                      <Square className="w-5 h-5 text-gray-400" />
                    )}
                    <span className={`text-sm ${item.isDone ? 'line-through text-gray-400' : 'text-white'}`}>
                      {item.text}
                    </span>
                  </div>
                  <button onClick={() => removeItem(index)} className="p-1 text-gray-400 hover:text-rose-400">
                    <Trash2 className="w-4 h-4" />
                  </button>
                </div>
              ))}
            </div>
          </div>
        ) : (
          <textarea
            value={content}
            onChange={(e) => setContent(e.target.value)}
            placeholder="Type your note content here..."
            className="w-full h-full glass-input rounded-2xl p-4 text-sm resize-none"
          />
        )}
      </div>
    </div>
  );
}
