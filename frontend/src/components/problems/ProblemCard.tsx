import React from 'react';
import { Link } from 'react-router-dom';
import { Clock, Eye, Flame, MessageSquare, CheckCircle2 } from 'lucide-react';
import { ProblemDto } from '@/types';
import { Card } from '@/components/ui/Card';
import { Badge, DifficultyBadge, StatusBadge } from '@/components/ui/Badge';
import { Avatar } from '@/components/ui/Avatar';

export function formatRelativeDate(iso: string): string {
  const diffSec = Math.floor((Date.now() - new Date(iso).getTime()) / 1000);
  if (diffSec < 60) return 'just now';
  if (diffSec < 3600) return `${Math.floor(diffSec / 60)}m ago`;
  if (diffSec < 86400) return `${Math.floor(diffSec / 3600)}h ago`;
  if (diffSec < 604800) return `${Math.floor(diffSec / 86400)}d ago`;
  return new Date(iso).toLocaleDateString();
}

export function ProblemCard({ problem }: { problem: ProblemDto }) {
  return (
    <Card hover className="flex flex-col justify-between gap-4">
      <div className="space-y-3">
        <div className="flex flex-wrap items-center gap-2">
          <StatusBadge status={problem.status} />
          <DifficultyBadge difficulty={problem.difficulty} />
          {problem.domain && <Badge variant="indigo">{problem.domain.shortLabel}</Badge>}
          {problem.programmingLanguage && <Badge variant="purple">{problem.programmingLanguage}</Badge>}
          {problem.contextType && problem.contextType !== 'CODE' && (
            <Badge variant="cyan">{problem.contextType.replace('_', ' ')}</Badge>
          )}
          {problem.isUrgent && (
            <Badge variant="rose">
              <Flame className="h-3 w-3" /> Urgent
            </Badge>
          )}
          {problem.category && <Badge variant="default">{problem.category.name}</Badge>}
        </div>

        <Link
          to={`/problems/${problem.id}`}
          className="block text-base sm:text-lg font-bold text-slate-900 dark:text-white hover:text-indigo-500 dark:hover:text-indigo-300 transition-colors leading-snug"
        >
          {problem.title}
        </Link>

        <p className="text-sm text-slate-600 dark:text-slate-400 line-clamp-2">
          {problem.description}
        </p>

        {problem.tags.length > 0 && (
          <div className="flex flex-wrap gap-1.5">
            {problem.tags.map((tag) => (
              <span
                key={tag}
                className="rounded-md bg-slate-100 dark:bg-navy-900/90 px-2 py-0.5 text-xs font-mono text-slate-600 dark:text-indigo-300 border border-slate-200 dark:border-indigo-500/20"
              >
                #{tag}
              </span>
            ))}
          </div>
        )}
      </div>

      <div className="flex flex-wrap items-center justify-between gap-3 border-t border-slate-200/70 dark:border-slate-700/50 pt-3 text-xs text-slate-500 dark:text-slate-400">
        <Link
          to={`/profile/${problem.author.username}`}
          className="flex items-center gap-2 hover:text-indigo-400 transition-colors"
        >
          <Avatar username={problem.author.username} avatarUrl={problem.author.avatarUrl} size="xs" />
          <span className="font-medium text-slate-700 dark:text-slate-200">{problem.author.username}</span>
          <span>• {problem.author.reputationPoints} rep</span>
        </Link>

        <div className="flex items-center gap-4">
          <span className="inline-flex items-center gap-1">
            <MessageSquare className="h-3.5 w-3.5" /> {problem.solutionCount}
          </span>
          <span className="inline-flex items-center gap-1">
            <Eye className="h-3.5 w-3.5" /> {problem.viewCount}
          </span>
          {problem.acceptedSolutionId && (
            <span className="inline-flex items-center gap-1 text-emerald-500 font-medium">
              <CheckCircle2 className="h-3.5 w-3.5" /> Accepted
            </span>
          )}
          <span className="inline-flex items-center gap-1">
            <Clock className="h-3.5 w-3.5" /> {formatRelativeDate(problem.createdAt)}
          </span>
        </div>
      </div>
    </Card>
  );
}
