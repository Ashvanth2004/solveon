import React, { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { Award, CheckCircle2, Crown, Trophy } from 'lucide-react';
import { problemApi, userApi } from '@/api/services';
import { getErrorMessage } from '@/api/client';
import { DomainDto, LeaderboardEntryDto } from '@/types';
import { Card } from '@/components/ui/Card';
import { Avatar } from '@/components/ui/Avatar';
import { Badge } from '@/components/ui/Badge';
import { Button } from '@/components/ui/Button';
import { EmptyState, ErrorState, SkeletonCard } from '@/components/ui/States';

export function LeaderboardPage() {
  const [period, setPeriod] = useState<'all-time' | 'weekly'>('all-time');
  const [domain, setDomain] = useState<string>('all');
  const [domains, setDomains] = useState<DomainDto[]>([]);
  const [entries, setEntries] = useState<LeaderboardEntryDto[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    problemApi.getDomains().then(setDomains).catch(() => {});
  }, []);

  const load = async (targetPeriod = period, targetDomain = domain) => {
    setLoading(true);
    setError(null);
    try {
      setEntries(await userApi.getLeaderboard(targetPeriod, targetDomain, 25));
    } catch (err) {
      setError(getErrorMessage(err, 'Failed to load leaderboard'));
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    load(period, domain);
  }, [period, domain]);

  return (
    <div className="max-w-4xl mx-auto space-y-6 animate-fade-in">
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl sm:text-3xl font-bold tracking-tight flex items-center gap-2.5">
            <Trophy className="h-7 w-7 text-amber-400" />
            Multi-Domain Leaderboard
          </h1>
          <p className="mt-1 text-sm text-slate-500 dark:text-slate-400">
            Top contributors ranked by accepted solutions (+20), AI draft verification (+10), and helpful upvotes (+2).
          </p>
        </div>

        <div className="inline-flex rounded-xl border border-slate-200 dark:border-indigo-500/20 bg-white dark:bg-navy-900 p-1">
          <Button
            size="sm"
            variant={period === 'all-time' ? 'primary' : 'ghost'}
            onClick={() => setPeriod('all-time')}
          >
            All-Time
          </Button>
          <Button
            size="sm"
            variant={period === 'weekly' ? 'primary' : 'ghost'}
            onClick={() => setPeriod('weekly')}
          >
            This Week
          </Button>
        </div>
      </div>

      {/* Domain Filter Pills */}
      {domains.length > 0 && (
        <div className="flex items-center gap-2 overflow-x-auto pb-1">
          <button
            onClick={() => setDomain('all')}
            className={`shrink-0 rounded-full px-3.5 py-1.5 text-xs font-semibold border transition-all ${
              domain === 'all'
                ? 'gradient-btn border-transparent'
                : 'border-slate-300 dark:border-slate-700 text-slate-600 dark:text-slate-300 hover:border-indigo-400'
            }`}
          >
            All Domains
          </button>
          {domains.map((d) => (
            <button
              key={d.slug}
              onClick={() => setDomain(d.slug)}
              className={`shrink-0 rounded-full px-3.5 py-1.5 text-xs font-semibold border transition-all ${
                domain === d.slug
                  ? 'gradient-btn border-transparent'
                  : 'border-slate-300 dark:border-slate-700 text-slate-600 dark:text-slate-300 hover:border-indigo-400'
              }`}
            >
              {d.shortLabel}
            </button>
          ))}
        </div>
      )}

      {loading ? (
        <div className="space-y-3">
          <SkeletonCard />
          <SkeletonCard />
        </div>
      ) : error ? (
        <ErrorState message={error} onRetry={() => load(period, domain)} />
      ) : entries.length === 0 ? (
        <EmptyState
          title="No rankings for this domain/period yet"
          description="Be the first to earn reputation points here by solving or verifying an AI draft!"
        />
      ) : (
        <Card padding="none" className="overflow-hidden">
          <div className="divide-y divide-slate-200/70 dark:divide-slate-700/50">
            {entries.map((entry) => (
              <div
                key={entry.user.id}
                className="flex flex-wrap items-center justify-between gap-4 px-5 py-4 hover:bg-slate-50 dark:hover:bg-white/5 transition-colors"
              >
                <div className="flex items-center gap-4 min-w-0">
                  <div className="w-8 text-center font-mono font-bold text-base">
                    {entry.rank === 1 ? (
                      <Crown className="h-5 w-5 text-amber-400 mx-auto" />
                    ) : (
                      <span className="text-slate-400">#{entry.rank}</span>
                    )}
                  </div>
                  <Avatar username={entry.user.username} avatarUrl={entry.user.avatarUrl} size="md" />
                  <div className="min-w-0">
                    <Link
                      to={`/profile/${entry.user.username}`}
                      className="font-bold text-slate-900 dark:text-white hover:text-indigo-400"
                    >
                      {entry.user.fullName || entry.user.username}
                    </Link>
                    <p className="text-xs text-slate-500 dark:text-slate-400">
                      @{entry.user.username} • {entry.user.skills?.slice(0, 3).join(', ') || 'Solver'}
                    </p>
                  </div>
                </div>

                <div className="flex items-center gap-3 text-xs">
                  <Badge variant="emerald">
                    <CheckCircle2 className="h-3.5 w-3.5" /> {entry.acceptedSolutionsCount} accepted
                  </Badge>
                  <Badge variant="indigo">{entry.solutionsCount} solutions</Badge>
                  <Badge variant="purple" className="text-sm font-bold px-3 py-1">
                    <Award className="h-3.5 w-3.5" /> {entry.points} pts
                  </Badge>
                </div>
              </div>
            ))}
          </div>
        </Card>
      )}
    </div>
  );
}
