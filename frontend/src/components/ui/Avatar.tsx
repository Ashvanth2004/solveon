import React from 'react';

interface AvatarProps {
  username: string;
  avatarUrl?: string;
  size?: 'xs' | 'sm' | 'md' | 'lg' | 'xl';
  online?: boolean;
}

const sizeMap = {
  xs: 'h-6 w-6 text-[10px]',
  sm: 'h-8 w-8 text-xs',
  md: 'h-10 w-10 text-sm',
  lg: 'h-14 w-14 text-lg',
  xl: 'h-20 w-20 text-2xl',
};

const gradients = [
  'from-blue-500 to-indigo-600',
  'from-indigo-500 to-purple-600',
  'from-cyan-500 to-blue-600',
  'from-purple-500 to-pink-600',
  'from-emerald-500 to-teal-600',
];

export function Avatar({ username, avatarUrl, size = 'md', online }: AvatarProps) {
  const safeName = username || '?';
  const initials = safeName.slice(0, 2).toUpperCase();
  const colorIdx = safeName.charCodeAt(0) % gradients.length;

  return (
    <div className="relative inline-flex shrink-0">
      {avatarUrl ? (
        <img
          src={avatarUrl}
          alt={safeName}
          className={`${sizeMap[size]} rounded-full object-cover ring-2 ring-indigo-500/30`}
        />
      ) : (
        <div
          className={`${sizeMap[size]} rounded-full bg-gradient-to-br ${gradients[colorIdx]} flex items-center justify-center font-semibold text-white ring-2 ring-white/10`}
        >
          {initials}
        </div>
      )}
      {online !== undefined && (
        <span
          className={`absolute bottom-0 right-0 block h-2.5 w-2.5 rounded-full ring-2 ring-navy-900 ${
            online ? 'bg-emerald-400' : 'bg-slate-400'
          }`}
        />
      )}
    </div>
  );
}
