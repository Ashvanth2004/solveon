import React from 'react';

interface SolveonIconProps {
  size?: number;
  animated?: boolean;
  drawIn?: boolean;
  className?: string;
}

/**
 * Vector representation of the Solveon interlocking 3D ribbon knot
 * in purple, coral-orange, cyan, and deep navy with seamless 60fps
 * rotation, weave, and glossy light reflection animations.
 */
export function SolveonIcon({
  size = 40,
  animated = false,
  drawIn = false,
  className = '',
}: SolveonIconProps) {
  const uid = React.useId().replace(/:/g, '');

  return (
    <svg
      width={size}
      height={size}
      viewBox="0 0 120 120"
      fill="none"
      xmlns="http://www.w3.org/2000/svg"
      className={`${animated ? 'solveon-knot-spin' : ''} ${className}`}
      aria-hidden="true"
    >
      <defs>
        <linearGradient id={`${uid}-purple`} x1="15" y1="10" x2="105" y2="110" gradientUnits="userSpaceOnUse">
          <stop offset="0%" stopColor="#7C3AED" />
          <stop offset="50%" stopColor="#6366F1" />
          <stop offset="100%" stopColor="#4F46E5" />
        </linearGradient>

        <linearGradient id={`${uid}-coral`} x1="10" y1="40" x2="110" y2="85" gradientUnits="userSpaceOnUse">
          <stop offset="0%" stopColor="#FF5A36" />
          <stop offset="55%" stopColor="#F97316" />
          <stop offset="100%" stopColor="#EC4899" />
        </linearGradient>

        <linearGradient id={`${uid}-cyan`} x1="25" y1="95" x2="95" y2="25" gradientUnits="userSpaceOnUse">
          <stop offset="0%" stopColor="#10B981" />
          <stop offset="50%" stopColor="#06B6D4" />
          <stop offset="100%" stopColor="#3B82F6" />
        </linearGradient>

        <linearGradient id={`${uid}-navy`} x1="30" y1="15" x2="90" y2="105" gradientUnits="userSpaceOnUse">
          <stop offset="0%" stopColor="#0B1120" />
          <stop offset="100%" stopColor="#1E293B" />
        </linearGradient>

        <linearGradient id={`${uid}-gloss`} x1="0%" y1="0%" x2="100%" y2="100%">
          <stop offset="0%" stopColor="#FFFFFF" stopOpacity="0" />
          <stop offset="45%" stopColor="#FFFFFF" stopOpacity="0.65" />
          <stop offset="55%" stopColor="#FFFFFF" stopOpacity="0.85" />
          <stop offset="100%" stopColor="#FFFFFF" stopOpacity="0" />
        </linearGradient>
      </defs>

      <g className={animated ? 'solveon-knot-breathe' : ''}>
        {/* Deep navy shadow depth ribbon (vertical infinity) */}
        <path
          d="M60 60 C40 36, 36 14, 60 14 C84 14, 80 36, 60 60 C40 84, 36 106, 60 106 C84 106, 80 84, 60 60 Z"
          stroke={`url(#${uid}-navy)`}
          strokeWidth="15"
          strokeLinecap="round"
          strokeLinejoin="round"
          transform="translate(-3, 2)"
          opacity="0.92"
        />

        {/* Coral-orange horizontal infinity ribbon */}
        <path
          d="M60 60 C36 40, 14 36, 14 60 C14 84, 36 80, 60 60 C84 40, 106 36, 106 60 C106 84, 84 80, 60 60 Z"
          stroke={`url(#${uid}-coral)`}
          strokeWidth="13.5"
          strokeLinecap="round"
          strokeLinejoin="round"
          className={drawIn ? 'solveon-ribbon-draw' : ''}
        />

        {/* Cyan inner accent weave along horizontal/diagonal curve */}
        <path
          d="M20 65 C22 80, 40 78, 60 60 C80 42, 98 40, 100 55"
          stroke={`url(#${uid}-cyan)`}
          strokeWidth="7.5"
          strokeLinecap="round"
          className={animated ? 'solveon-sheen-flow' : ''}
        />

        {/* Purple vertical infinity ribbon */}
        <path
          d="M60 60 C40 36, 36 14, 60 14 C84 14, 80 36, 60 60 C40 84, 36 106, 60 106 C84 106, 80 84, 60 60 Z"
          stroke={`url(#${uid}-purple)`}
          strokeWidth="12.5"
          strokeLinecap="round"
          strokeLinejoin="round"
          className={drawIn ? 'solveon-ribbon-draw-delayed' : ''}
        />

        {/* Cyan-blue central interlocking over-bridge for authentic 3D over/under weave */}
        <path
          d="M46 44 C52 52, 68 68, 74 76"
          stroke={`url(#${uid}-cyan)`}
          strokeWidth="11.5"
          strokeLinecap="round"
        />
        <path
          d="M44 74 C52 66, 68 54, 76 46"
          stroke={`url(#${uid}-coral)`}
          strokeWidth="11.5"
          strokeLinecap="round"
        />

        {/* Glossy studio highlight reflection gliding along curves */}
        {animated && (
          <path
            d="M60 60 C40 36, 36 14, 60 14 C84 14, 80 36, 60 60 C40 84, 36 106, 60 106 C84 106, 80 84, 60 60 Z"
            stroke={`url(#${uid}-gloss)`}
            strokeWidth="4"
            strokeLinecap="round"
            className="solveon-gloss-glide"
          />
        )}
      </g>
    </svg>
  );
}

interface SolveonLogoProps {
  size?: 'sm' | 'md' | 'lg';
  showWordmark?: boolean;
  animated?: boolean;
  uppercase?: boolean;
}

export function SolveonLogo({
  size = 'md',
  showWordmark = true,
  animated = false,
  uppercase = false,
}: SolveonLogoProps) {
  const iconSizes = { sm: 28, md: 36, lg: 48 };
  const textSizes = {
    sm: 'text-base',
    md: 'text-xl',
    lg: 'text-2xl',
  };

  return (
    <span className="inline-flex items-center gap-2.5 select-none">
      <SolveonIcon size={iconSizes[size]} animated={animated} />
      {showWordmark && (
        <span className={`${textSizes[size]} font-extrabold tracking-tight leading-none`}>
          <span className="text-slate-900 dark:text-white">
            {uppercase ? 'SOLVE' : 'Solve'}
          </span>
          <span className="text-blue-600 dark:text-blue-400">
            {uppercase ? 'ON' : 'on'}
          </span>
        </span>
      )}
    </span>
  );
}

/**
 * Minimal icon-only compact UI loader (white/clean surface compatible).
 */
export function SolveonSpinner({
  size = 44,
  label,
}: {
  size?: number;
  label?: string;
}) {
  return (
    <div className="inline-flex flex-col items-center justify-center gap-3">
      <div className="relative flex items-center justify-center">
        <div className="absolute inset-0 rounded-full bg-gradient-to-tr from-purple-500/20 via-cyan-400/20 to-orange-400/20 blur-xl animate-pulse" />
        <SolveonIcon size={size} animated className="relative z-10" />
      </div>
      {label && (
        <p className="text-sm font-medium text-slate-500 dark:text-slate-400 animate-pulse">
          {label}
        </p>
      )}
    </div>
  );
}

/**
 * Full-screen seamless looping loading splash matching the Solveon studio motion spec:
 * interlocking purple, coral-orange, cyan, and navy 3D ribbon knot rotating smoothly
 * above the centered "Solveon" wordmark with a soft breathing pulse.
 */
export function SolveonSplashLoader({
  message = 'Preparing your collaborative workspace...',
  lightStudio = false,
}: {
  message?: string;
  lightStudio?: boolean;
}) {
  return (
    <div
      className={`min-h-screen flex flex-col items-center justify-center px-4 select-none ${
        lightStudio
          ? 'bg-white text-slate-900'
          : 'bg-white dark:bg-navy-950 text-slate-900 dark:text-white'
      }`}
      role="status"
      aria-live="polite"
    >
      <div className="flex flex-col items-center gap-5">
        <div className="relative flex items-center justify-center p-4">
          <div className="absolute h-28 w-28 rounded-full bg-gradient-to-r from-purple-500/15 via-orange-400/15 to-cyan-400/15 blur-2xl animate-pulse" />
          <SolveonIcon size={96} animated drawIn className="relative z-10 drop-shadow-md" />
        </div>

        <div className="text-center space-y-2 solveon-wordmark-pulse">
          <div className="text-3xl sm:text-4xl font-extrabold tracking-tight">
            <span className={lightStudio ? 'text-[#0B1120]' : 'text-[#0B1120] dark:text-white'}>
              Solve
            </span>
            <span className="text-blue-600 dark:text-blue-400">on</span>
          </div>
          {message && (
            <p className="text-xs sm:text-sm font-medium text-slate-500 dark:text-slate-400">
              {message}
            </p>
          )}
        </div>
      </div>
    </div>
  );
}
