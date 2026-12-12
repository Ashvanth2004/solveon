import React, { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { PlusCircle } from 'lucide-react';
import { problemApi } from '@/api/services';
import { getErrorMessage } from '@/api/client';
import { PagedResponse, ProblemDto } from '@/types';
import { Button } from '@/components/ui/Button';
import { EmptyState, ErrorState, SkeletonCard } from '@/components/ui/States';
import { ProblemCard } from '@/components/problems/ProblemCard';

export function MyProblemsPage() {
  const [data, setData] = useState<PagedResponse<ProblemDto> | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const load = async () => {
    setLoading(true);
    setError(null);
    try {
      setData(await problemApi.myProblems());
    } catch (err) {
      setError(getErrorMessage(err, 'Failed to load your problems'));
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
          <h1 className="text-2xl sm:text-3xl font-bold tracking-tight">My Problems</h1>
          <p className="mt-1 text-sm text-slate-500 dark:text-slate-400">
            Track, edit, and accept solutions for problems you published.
          </p>
        </div>
        <Link to="/problems/new">
          <Button icon={<PlusCircle className="h-4 w-4" />}>Post New Problem</Button>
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
          title="You haven't posted any problems yet"
          description="Share a technical blocker with the community and collaborate in real time."
          action={
            <Link to="/problems/new">
              <Button>Post Your First Problem</Button>
            </Link>
          }
        />
      ) : (
        <div className="space-y-4">
          {data.content.map((p) => (
            <ProblemCard key={p.id} problem={p} />
          ))}
        </div>
      )}
    </div>
  );
}
