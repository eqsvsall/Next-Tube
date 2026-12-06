import React from 'react';

interface SurfaceProps extends React.HTMLAttributes<HTMLDivElement> {
  muted?: boolean;
}

export const Surface: React.FC<SurfaceProps> = ({ muted = false, className = '', children, ...props }) => (
  <div
    {...props}
    className={`border border-[var(--border-default)] rounded-[var(--radius-card)] ${
      muted ? 'bg-[var(--bg-secondary)]' : 'bg-[var(--bg-main)]'
    } ${className}`}
  >
    {children}
  </div>
);
