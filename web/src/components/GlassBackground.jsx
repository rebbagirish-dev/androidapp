import React from 'react';

export default function GlassBackground({ children, isDark = true }) {
  return (
    <div className={`relative min-h-screen w-full overflow-hidden ${isDark ? 'bg-[#0F0F14]' : 'bg-[#F4F4FA]'}`}>
      {/* Ambient background light orbs for depth */}
      <div className="absolute inset-0 pointer-events-none overflow-hidden opacity-30">
        <div
          className="absolute -top-32 -left-32 w-[500px] h-[500px] rounded-full blur-[120px]"
          style={{ background: isDark ? 'radial-gradient(circle, #7C3AED 0%, transparent 70%)' : 'radial-gradient(circle, #A78BFA 0%, transparent 70%)' }}
        />
        <div
          className="absolute top-1/3 -right-32 w-[450px] h-[450px] rounded-full blur-[120px]"
          style={{ background: isDark ? 'radial-gradient(circle, #0284C7 0%, transparent 70%)' : 'radial-gradient(circle, #38BDF8 0%, transparent 70%)' }}
        />
        <div
          className="absolute -bottom-32 left-1/4 w-[550px] h-[550px] rounded-full blur-[140px]"
          style={{ background: isDark ? 'radial-gradient(circle, #DB2777 0%, transparent 70%)' : 'radial-gradient(circle, #F472B6 0%, transparent 70%)' }}
        />
      </div>

      <div className="relative z-10 min-h-screen flex flex-col">
        {children}
      </div>
    </div>
  );
}
