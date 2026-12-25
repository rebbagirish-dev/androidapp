import React, { useState, useEffect } from 'react';
import { io } from 'socket.io-client';
import GlassBackground from './components/GlassBackground';
import PinPad from './components/PinPad';
import VaultRegistration from './components/VaultRegistration';
import NotesList from './components/NotesList';
import NoteEditor from './components/NoteEditor';
import ChatView from './components/ChatView';
import VaultSwitcher from './components/VaultSwitcher';
import Settings from './components/Settings';
import MediaGallery from './components/MediaGallery';

const SOCKET_SERVER_URL = window.location.hostname === 'localhost'
  ? 'http://localhost:3000'
  : 'https://notes-production-e67c.up.railway.app';

export default function App() {
  const [screen, setScreen] = useState('notesList'); // 'pinPad', 'registration', 'notesList', 'noteEdit', 'chatView', 'settings', 'mediaGallery'
  const [isDecoyMode, setIsDecoyMode] = useState(false);
  const [themeMode, setThemeMode] = useState(parseInt(localStorage.getItem('pwa_theme_mode') || '0'));
  const [notes, setNotes] = useState(JSON.parse(localStorage.getItem('pwa_notes') || '[]'));
  const [editingNote, setEditingNote] = useState(null);

  // Vault Registration & Rooms
  const [username, setUsername] = useState(localStorage.getItem('pwa_chat_username') || '');
  const [roomId, setRoomId] = useState(localStorage.getItem('pwa_chat_room_id') || 'GAR');
  const [savedVaults, setSavedVaults] = useState(
    JSON.parse(localStorage.getItem('pwa_saved_vaults') || '[]')
  );

  // Chat State
  const [socket, setSocket] = useState(null);
  const [messages, setMessages] = useState([]);
  const [presence, setPresence] = useState(null);
  const [showVaultSwitcher, setShowVaultSwitcher] = useState(false);

  const isRagUser = username?.trim()?.toUpperCase() === 'RAG';

  // Initialize Saved Vaults
  useEffect(() => {
    if (username && roomId) {
      if (!savedVaults.some(v => v.roomId === roomId)) {
        const updated = [{ roomId, alias: username, roomName: roomId }, ...savedVaults];
        setSavedVaults(updated);
        localStorage.setItem('pwa_saved_vaults', JSON.stringify(updated));
      }
    }
  }, [username, roomId]);

  // Socket.IO Connection Lifecycle
  useEffect(() => {
    if (screen === 'chatView' && username && roomId) {
      const newSocket = io(SOCKET_SERVER_URL, {
        transports: ['websocket', 'polling']
      });

      newSocket.on('connect', () => {
        newSocket.emit('join:room', { roomId, username });
      });

      newSocket.on('presence:initial', (others) => {
        if (others && others.length > 0) {
          setPresence(others[0]);
        }
      });

      newSocket.on('presence:update', (data) => {
        if (data && data.userId !== username) {
          setPresence(prev => ({
            userId: data.userId,
            isOnline: data.isOnline !== undefined ? data.isOnline : (prev?.isOnline || false),
            lastSeenAt: data.lastSeenAt || prev?.lastSeenAt,
            isTyping: data.isTyping !== undefined ? data.isTyping : (prev?.isTyping || false)
          }));
        }
      });

      newSocket.on('message:received', (msg) => {
        setMessages(prev => {
          if (prev.some(m => m.id === msg.id || m.firestoreDocumentName === msg.id)) return prev;
          return [...prev, { ...msg, firestoreDocumentName: msg.id || msg.firestoreDocumentName, roomId }];
        });
      });

      newSocket.on('message:edit', (updatedMsg) => {
        setMessages(prev => prev.map(m => (m.id === updatedMsg.id || m.firestoreDocumentName === updatedMsg.id) ? { ...m, ...updatedMsg } : m));
      });

      newSocket.on('message:deleted', (data) => {
        setMessages(prev => prev.map(m => (m.id === data.id || m.firestoreDocumentName === data.id) ? { ...m, isDeleted: true, messageText: 'This message was deleted' } : m));
      });

      newSocket.on('room:cleared', () => {
        setMessages([]);
      });

      newSocket.on('message:reaction', ({ messageId, username: rUser, emoji }) => {
        setMessages(prev => prev.map(m => {
          if (m.id === messageId || m.firestoreDocumentName === messageId) {
            const current = m.reactions ? JSON.parse(m.reactions) : {};
            current[rUser] = emoji;
            return { ...m, reactions: JSON.stringify(current) };
          }
          return m;
        }));
      });

      setSocket(newSocket);

      return () => {
        newSocket.emit('presence:leave', { roomId, username });
        newSocket.disconnect();
      };
    }
  }, [screen, roomId, username]);

  // Save Notes to LocalStorage
  const handleSaveNote = (note) => {
    let updated;
    if (notes.some(n => n.id === note.id)) {
      updated = notes.map(n => n.id === note.id ? note : n);
    } else {
      updated = [note, ...notes];
    }
    setNotes(updated);
    localStorage.setItem('pwa_notes', JSON.stringify(updated));
  };

  const handleDeleteNote = (noteId) => {
    const updated = notes.filter(n => n.id !== noteId);
    setNotes(updated);
    localStorage.setItem('pwa_notes', JSON.stringify(updated));
  };

  // Vault Registration
  const handleRegisterVault = (newAlias, newRoomId) => {
    setUsername(newAlias);
    setRoomId(newRoomId);
    localStorage.setItem('pwa_chat_username', newAlias);
    localStorage.setItem('pwa_chat_room_id', newRoomId);

    const updatedVaults = [{ roomId: newRoomId, alias: newAlias, roomName: newRoomId }, ...savedVaults.filter(v => v.roomId !== newRoomId)];
    setSavedVaults(updatedVaults);
    localStorage.setItem('pwa_saved_vaults', JSON.stringify(updatedVaults));

    setMessages([]);
    setScreen('chatView');
  };

  // Switch Active Vault Room
  const handleSwitchVault = (vault) => {
    setUsername(vault.alias);
    setRoomId(vault.roomId);
    localStorage.setItem('pwa_chat_username', vault.alias);
    localStorage.setItem('pwa_chat_room_id', vault.roomId);

    setMessages([]);
    setPresence(null);
  };

  const handleDeleteVault = (rId) => {
    const updated = savedVaults.filter(v => v.roomId !== rId);
    setSavedVaults(updated);
    localStorage.setItem('pwa_saved_vaults', JSON.stringify(updated));

    if (rId === roomId) {
      if (updated.length > 0) {
        handleSwitchVault(updated[0]);
      } else {
        setScreen('registration');
      }
    }
  };

  // Send Message
  const handleSendMessage = (text) => {
    if (!socket || !text) return;
    const msgId = Date.now().toString();
    const newMsg = {
      id: msgId,
      firestoreDocumentName: msgId,
      roomId,
      sender: username,
      messageText: text,
      timestamp: Date.now(),
      status: 'SENT'
    };

    setMessages(prev => [...prev, newMsg]);

    socket.emit('message:send', newMsg, (res) => {
      if (res && res.status === 'SENT') {
        setMessages(prev => prev.map(m => m.id === msgId ? { ...m, status: 'SENT' } : m));
      }
    });
  };

  // Clear Room History for Everyone
  const handleClearHistory = () => {
    if (socket && roomId) {
      socket.emit('room:clear', { roomId });
      setMessages([]);
    }
  };

  // Reactions & Delete
  const handleReaction = (message, emoji) => {
    if (socket) {
      socket.emit('message:reaction', { roomId, messageId: message.id || message.firestoreDocumentName, username, emoji });
    }
  };

  const handleDeleteMessage = (message, forEveryone) => {
    if (socket && forEveryone) {
      socket.emit('message:delete', { roomId, messageId: message.id || message.firestoreDocumentName });
    }
  };

  // Determine theme mode
  const isDarkTheme = themeMode === 0
    ? window.matchMedia('(prefers-color-scheme: dark)').matches
    : themeMode === 1;

  return (
    <GlassBackground isDark={isDarkTheme}>
      {screen === 'pinPad' && (
        <PinPad
          onSuccess={(decoy) => {
            setIsDecoyMode(decoy);
            if (username && roomId) {
              setScreen('chatView');
            } else {
              setScreen('registration');
            }
          }}
        />
      )}

      {screen === 'registration' && (
        <VaultRegistration onRegister={handleRegisterVault} />
      )}

      {screen === 'notesList' && (
        <NotesList
          notes={notes}
          onAddNote={() => {
            setEditingNote(null);
            setScreen('noteEdit');
          }}
          onEditNote={(note) => {
            setEditingNote(note);
            setScreen('noteEdit');
          }}
          onDeleteNote={handleDeleteNote}
          onOpenChatVault={() => setScreen('pinPad')}
        />
      )}

      {screen === 'noteEdit' && (
        <NoteEditor
          note={editingNote}
          onSave={handleSaveNote}
          onBack={() => setScreen('notesList')}
        />
      )}

      {screen === 'chatView' && (
        <ChatView
          socket={socket}
          username={username}
          roomId={roomId}
          savedVaults={savedVaults}
          messages={isDecoyMode ? [] : messages}
          presence={presence}
          isRagUser={isRagUser}
          onSendMessage={handleSendMessage}
          onClearHistory={handleClearHistory}
          onReaction={handleReaction}
          onDeleteMessage={handleDeleteMessage}
          onOpenVaultSwitcher={() => setShowVaultSwitcher(true)}
          onOpenSettings={() => setScreen('settings')}
          onOpenMediaGallery={() => setScreen('mediaGallery')}
          onBackToNotes={() => setScreen('notesList')}
          isDark={isDarkTheme}
        />
      )}

      {screen === 'settings' && (
        <Settings
          username={username}
          onBack={() => setScreen('chatView')}
          themeMode={themeMode}
          onUpdateThemeMode={(mode) => {
            setThemeMode(mode);
            localStorage.setItem('pwa_theme_mode', mode);
          }}
        />
      )}

      {screen === 'mediaGallery' && (
        <MediaGallery
          messages={messages}
          onBack={() => setScreen('chatView')}
        />
      )}

      {/* Vault Switcher Modal */}
      <VaultSwitcher
        isOpen={showVaultSwitcher}
        onClose={() => setShowVaultSwitcher(false)}
        savedVaults={savedVaults}
        activeRoomId={roomId}
        onSwitch={handleSwitchVault}
        onDelete={handleDeleteVault}
        onAdd={(newRId, newAlias) => handleRegisterVault(newAlias, newRId)}
      />
    </GlassBackground>
  );
}
