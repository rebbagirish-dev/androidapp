import React, { useState } from 'react';
import { ArrowLeft, X, Image as ImageIcon } from 'lucide-react';

export default function MediaGallery({ messages, onBack }) {
  const mediaMessages = messages.filter(m => !m.isDeleted && m.imagePath);
  const [selectedImage, setSelectedImage] = useState(null);

  return (
    <div className="flex-1 flex flex-col h-screen overflow-hidden text-white relative p-4 max-w-md mx-auto w-full">
      {/* Top Bar */}
      <div className="flex items-center justify-between mb-4 pb-3 border-b border-white/10">
        <button onClick={onBack} className="p-2 rounded-full hover:bg-white/10 transition">
          <ArrowLeft className="w-5 h-5" />
        </button>
        <h2 className="text-lg font-bold">Shared Media Gallery</h2>
        <div className="w-9" />
      </div>

      {mediaMessages.length === 0 ? (
        <div className="flex-1 flex flex-col items-center justify-center text-gray-500 opacity-60">
          <ImageIcon className="w-12 h-12 mb-2" />
          <p className="text-sm">No shared media found in this vault</p>
        </div>
      ) : (
        <div className="grid grid-cols-3 gap-2 overflow-y-auto flex-1">
          {mediaMessages.map((msg, i) => (
            <img
              key={msg.id || i}
              src={msg.imagePath}
              alt="Media"
              onClick={() => setSelectedImage(msg.imagePath)}
              className="w-full h-28 object-cover rounded-xl border border-white/10 cursor-pointer hover:scale-105 transition"
            />
          ))}
        </div>
      )}

      {/* Fullscreen Image Zoom Viewer Modal */}
      {selectedImage && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/95 backdrop-blur-md p-4">
          <button
            onClick={() => setSelectedImage(null)}
            className="absolute top-6 right-6 p-3 rounded-full bg-white/10 text-white hover:bg-white/20 z-10"
          >
            <X className="w-6 h-6" />
          </button>
          <img
            src={selectedImage}
            alt="Zoomed Media"
            className="max-w-full max-h-full object-contain rounded-2xl animate-fade-in"
          />
        </div>
      )}
    </div>
  );
}
