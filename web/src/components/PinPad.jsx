import React, { useState } from 'react';
import { Lock, Shield, KeyRound, Delete } from 'lucide-react';

export default function PinPad({ onSuccess, isSetup = false }) {
  const [pin, setPin] = useState('');
  const [confirmPin, setConfirmPin] = useState('');
  const [step, setStep] = useState(isSetup ? 'enter_pin' : 'verify');
  const [error, setError] = useState('');

  const handleKeyPress = (num) => {
    if (pin.length < 4) {
      const nextPin = pin + num;
      setPin(nextPin);
      setError('');

      if (nextPin.length === 4) {
        processPin(nextPin);
      }
    }
  };

  const handleDelete = () => {
    setPin(prev => prev.slice(0, -1));
    setError('');
  };

  const processPin = (enteredPin) => {
    if (isSetup) {
      if (step === 'enter_pin') {
        setConfirmPin(enteredPin);
        setPin('');
        setStep('confirm_pin');
      } else if (step === 'confirm_pin') {
        if (enteredPin === confirmPin) {
          localStorage.setItem('pwa_chat_pin', enteredPin);
          onSuccess(false); // Normal mode
        } else {
          setError('PINs do not match. Try again.');
          setPin('');
          setStep('enter_pin');
        }
      }
    } else {
      const savedPin = localStorage.getItem('pwa_chat_pin') || '1234';
      const savedDecoy = localStorage.getItem('pwa_decoy_pin');

      if (enteredPin === savedPin) {
        onSuccess(false); // Normal mode
      } else if (savedDecoy && enteredPin === savedDecoy) {
        onSuccess(true); // Decoy mode
      } else {
        setError('Incorrect PIN. Please try again.');
        setPin('');
      }
    }
  };

  return (
    <div className="flex-1 flex flex-col items-center justify-center p-6 text-white max-w-sm mx-auto w-full">
      <div className="w-20 h-20 rounded-full glass-panel flex items-center justify-center mb-6 border border-purple-500/30 text-purple-400 shadow-lg shadow-purple-500/20">
        <Lock className="w-10 h-10" />
      </div>

      <h2 className="text-2xl font-bold mb-2 text-center tracking-wide">
        {isSetup
          ? (step === 'enter_pin' ? 'Set Vault PIN' : 'Confirm Vault PIN')
          : 'Enter Vault PIN'}
      </h2>
      <p className="text-sm text-gray-400 mb-8 text-center">
        {isSetup ? 'Create a 4-digit PIN to secure your vault' : 'Enter your 4-digit PIN to access vault'}
      </p>

      {/* PIN Dots */}
      <div className="flex gap-4 mb-8">
        {[0, 1, 2, 3].map(i => (
          <div
            key={i}
            className={`w-4 h-4 rounded-full border border-purple-400/50 transition-all duration-300 ${
              i < pin.length ? 'bg-purple-500 scale-110 shadow-lg shadow-purple-500/50' : 'bg-white/10'
            }`}
          />
        ))}
      </div>

      {error && <p className="text-rose-400 text-sm mb-4 text-center font-medium animate-bounce">{error}</p>}

      {/* Number Pad Grid */}
      <div className="grid grid-cols-3 gap-4 w-full max-w-[280px]">
        {[1, 2, 3, 4, 5, 6, 7, 8, 9].map(num => (
          <button
            key={num}
            onClick={() => handleKeyPress(num.toString())}
            className="w-18 h-18 rounded-full glass-card hover:bg-white/20 active:scale-95 transition flex items-center justify-center text-2xl font-semibold text-white/90 border border-white/10"
          >
            {num}
          </button>
        ))}
        <div />
        <button
          onClick={() => handleKeyPress('0')}
          className="w-18 h-18 rounded-full glass-card hover:bg-white/20 active:scale-95 transition flex items-center justify-center text-2xl font-semibold text-white/90 border border-white/10"
        >
          0
        </button>
        <button
          onClick={handleDelete}
          className="w-18 h-18 rounded-full glass-card hover:bg-rose-500/20 active:scale-95 transition flex items-center justify-center text-gray-300 border border-white/10"
        >
          <Delete className="w-6 h-6" />
        </button>
      </div>
    </div>
  );
}
