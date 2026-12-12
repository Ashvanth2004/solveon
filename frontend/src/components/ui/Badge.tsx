import React from 'react';
import { ProblemDifficulty, ProblemStatus } from '@/types';

interface BadgeProps {
  children: React.ReactNode;
  variant?: 'default' | 'indigo' | 'emerald' | 'amber' | 'rose' | 'purple' | 'cyan';
  className?: string;
}

const variantClasses: Record<NonNullable<BadgeProps['variant']>, string> = {
  default: 'bg-slate-100 text-slate-700 border-slate-200 dark:bg-slate-800/80 dark:text-slate-300 dark:border-slate-700',
  indigo: 'bg-indigo-50 text-indigo-700 border-indigo-200 dark:bg-indigo-500/15 dark:text-indigo-300 dark:border-indigo-500/30',
  emerald: 'bg-emerald-50 text-emerald-700 border-emerald-200 dark:bg-emerald-500/15 dark:text-emerald-300 dark:border-emerald-500/30',
  amber: 'bg-amber-50 text-amber-700 border-amber-200 dark:bg-amber-500/15 dark:text-amber-300 dark:border-amber-500/30',
  rose: 'bg-rose-50 text-rose-700 border-rose-200 dark:bg-rose-500/15 dark:text-rose-300 dark:border-rose-500/30',
  purple: 'bg-purple-50 text-purple-700 border-purple-200 dark:bg-purple-500/15 dark:text-purple-300 dark:border-purple-500/30',
  cyan: 'bg-cyan-50 text-cyan-700 border-cyan-200 dark:bg-cyan-500/15 dark:text-cyan-300 dark:border-cyan-500/30',
};

export function Badge({ children, variant = 'default', className = '' }: BadgeProps) {
  return (
    <span
      className={`inline-flex items-center gap-1 rounded-full border px-2.5 py-0.5 text-xs font-medium ${variantClasses[variant]} ${className}`}
    >
      {children}
    </span>
  );
}

export function StatusBadge({ status }: { status: ProblemStatus }) {
  const map: Record<ProblemStatus, { label: string; variant: BadgeProps['variant'] }> = {
    OPEN: { label: 'Open', variant: 'cyan' },
    AI_DRAFTED: { label: 'AI Drafted', variant: 'purple' },
    IN_PROGRESS: { label: 'In Progress', variant: 'amber' },
    SOLVED: { label: 'Solved', variant: 'emerald' },
    CLOSED: { label: 'Closed', variant: 'default' },
  };
  const cfg = map[status] || map.OPEN;
  return <Badge variant={cfg.variant}>{cfg.label}</Badge>;
}

export function DifficultyBadge({ difficulty }: { difficulty: ProblemDifficulty }) {
  const map: Record<ProblemDifficulty, { label: string; variant: BadgeProps['variant'] }> = {
    EASY: { label: 'Easy', variant: 'emerald' },
    MEDIUM: { label: 'Medium', variant: 'indigo' },
    HARD: { label: 'Hard', variant: 'amber' },
    EXPERT: { label: 'Expert', variant: 'rose' },
  };
  const cfg = map[difficulty] || map.MEDIUM;
  return <Badge variant={cfg.variant}>{cfg.label}</Badge>;
}
