import React from 'react';
import { Link } from 'react-router-dom';
import { Compass, Home, SearchX } from 'lucide-react';
import { Button } from '@/components/ui/Button';

export function NotFoundPage() {
  return (
    <div className="min-h-screen flex items-center justify-center bg-slate-50 dark:bg-navy-950 px-4">
      <div className="glass-card max-w-md w-full p-8 text-center space-y-5">
        <div className="mx-auto flex h-16 w-16 items-center justify-center rounded-2xl bg-indigo-500/10 text-indigo-400 border border-indigo-500/20">
          <SearchX className="h-8 w-8" />
        </div>
        <div>
          <p className="text-xs font-mono font-semibold uppercase tracking-widest text-indigo-400">
            Error 404
          </p>
          <h1 className="mt-1 text-2xl font-bold text-slate-900 dark:text-white">Page not found</h1>
          <p className="mt-2 text-sm text-slate-500 dark:text-slate-400">
            The route you requested does not exist or may have been moved.
          </p>
        </div>
        <div className="flex flex-wrap items-center justify-center gap-3 pt-2">
          <Link to="/dashboard">
            <Button icon={<Home className="h-4 w-4" />}>Go to Dashboard</Button>
          </Link>
          <Link to="/explore">
            <Button variant="outline" icon={<Compass className="h-4 w-4" />}>
              Explore Problems
            </Button>
          </Link>
        </div>
      </div>
    </div>
  );
}
