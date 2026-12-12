import React, { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { ArrowUp, CheckCircle2, Compass } from 'lucide-react';
import { solutionApi } from '@/api/services';
import { getErrorMessage } from '@/api/client';
import { PagedResponse, SolutionDto } from '@/types';
import { Card } from '@/components/ui/Card';
import { Badge } from '@/components/ui/Badge';
import { Button } from '@/components/ui/Button';
import { EmptyState, ErrorState, SkeletonCard } from '@/components/ui/States';
import { formatRelativeDate } from '@/components/problems/ProblemCard';

export function MySolutionsPage() {
  const [data, setData] = useState<PagedResponse<SolutionDto> | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const load = async () => {
    setLoading(true);
    setError(null);
    try {
      setData(await solutionApi.mySolutions());
    } catch (err) {
      setError(getErrorMessage(err, 'Failed to load your solutions'));
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    load();
  }, []);

  return (
    <div className="space-y-6 animate-fade-in">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl sm:text-3xl font-bold tracking-tight">My Solutions</h1>
          <p className="mt-1 text-sm text-slate-500 dark:text-slate-400">
            Review every solution you submitted, its upvotes, and acceptance status.
          </p>
        </div>
        <Link to="/explore">
          <Button variant="outline" icon={<Compass className="h-4 w-4" />}>
            Find Problems to Solve
          </Button>
        </Link>
      </div>

      {loading ? (
        <div className="space-y-4">
          <SkeletonCard />
          <SkeletonCard />
        </div>
      ) : error ? (
        <ErrorState message={error} onRetry={load} />
      ) : !data || data.content.length === 0 ? (
        <EmptyState
          title="No solutions submitted yet"
          description="Browse open problems and help fellow engineers unblock their code."
          action={
            <Link to="/explore">
              <Button>Explore Open Problems</Button>
            </Link>
          }
        />
      ) : (
        <div className="space-y-4">
          {data.content.map((s) => (
            <Card key={s.id} hover className="space-y-3">
              <div className="flex flex-wrap items-center justify-between gap-2">
                <Link
                  to={`/problems/${s.problemId}`}
                  className="text-base font-bold text-indigo-500 hover:text-indigo-400"
                >
                  {s.problemTitle || `Problem #${s.problemId}`}
                </Link>
                <div className="flex items-center gap-2">
                  {s.isAccepted && (
                    <Badge variant="emerald">
                      <CheckCircle2 className="h-3.5 w-3.5" /> Accepted (+20 rep)
                    </Badge>
                  )}
                  <Badge variant="indigo">
                    <ArrowUp className="h-3.5 w-3.5" /> {s.upvoteCount} upvotes
                  </Badge>
                </div>
              </div>
              <p className="text-sm text-slate-600 dark:text-slate-300 line-clamp-3 whitespace-pre-wrap">
                {s.content}
              </p>
              <p className="text-xs text-slate-400">Submitted {formatRelativeDate(s.createdAt)}</p>
            </Card>
          ))}
        </div>
      )}
    </div>
  );
}
