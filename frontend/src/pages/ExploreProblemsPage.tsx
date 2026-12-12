import React, { useEffect, useState } from 'react';
import { Link, useSearchParams } from 'react-router-dom';
import { Filter, PlusCircle, Search, X } from 'lucide-react';
import { problemApi } from '@/api/services';
import { getErrorMessage } from '@/api/client';
import {
  CategoryDto,
  DomainDto,
  PagedResponse,
  ProblemDifficulty,
  ProblemDto,
  ProblemStatus,
} from '@/types';
import { useAuth } from '@/contexts/AuthContext';
import { Button } from '@/components/ui/Button';
import { Card } from '@/components/ui/Card';
import { EmptyState, ErrorState, SkeletonCard } from '@/components/ui/States';
import { ProblemCard } from '@/components/problems/ProblemCard';
import { LiveChatPanel } from '@/components/discussion/LiveChatPanel';

export function ExploreProblemsPage() {
  const { isAuthenticated } = useAuth();
  const [searchParams, setSearchParams] = useSearchParams();

  const [q, setQ] = useState(searchParams.get('q') || '');
  const [language, setLanguage] = useState(searchParams.get('language') || '');
  const [domain, setDomain] = useState(searchParams.get('domain') || 'all');
  const [categoryId, setCategoryId] = useState(searchParams.get('categoryId') || '');
  const [tag, setTag] = useState(searchParams.get('tag') || '');
  const [difficulty, setDifficulty] = useState<ProblemDifficulty | ''>(
    (searchParams.get('difficulty') as ProblemDifficulty) || ''
  );
  const [status, setStatus] = useState<ProblemStatus | ''>(
    (searchParams.get('status') as ProblemStatus) || ''
  );
  const [sort, setSort] = useState(searchParams.get('sort') || 'newest');
  const [page, setPage] = useState(0);

  const [categories, setCategories] = useState<CategoryDto[]>([]);
  const [domains, setDomains] = useState<DomainDto[]>([]);
  const [result, setResult] = useState<PagedResponse<ProblemDto> | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    problemApi.getCategories().then(setCategories).catch(() => {});
    problemApi.getDomains().then(setDomains).catch(() => {});
  }, []);

  const fetchProblems = async (targetPage = page) => {
    setLoading(true);
    setError(null);
    try {
      const data = await problemApi.list({
        q: q.trim() || undefined,
        language: language.trim() || undefined,
        domain: domain !== 'all' ? domain : undefined,
        categoryId: categoryId || undefined,
        tag: tag.trim() || undefined,
        difficulty,
        status,
        sort,
        page: targetPage,
        size: 10,
      });
      setResult(data);
    } catch (err) {
      setError(getErrorMessage(err, 'Failed to search problems'));
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    fetchProblems(page);
  }, [domain, categoryId, difficulty, status, sort, page]);

  const handleSearchSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    setPage(0);
    fetchProblems(0);
  };

  const clearFilters = () => {
    setQ('');
    setLanguage('');
    setDomain('all');
    setCategoryId('');
    setTag('');
    setDifficulty('');
    setStatus('');
    setSort('newest');
    setPage(0);
    setSearchParams({});
  };

  return (
    <div className="space-y-6 animate-fade-in">
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl sm:text-3xl font-bold tracking-tight">Explore Multi-Domain Problems</h1>
          <p className="mt-1 text-sm text-slate-500 dark:text-slate-400">
            Filter across domains, review AI-triaged drafts, and collaborate in real time.
          </p>
        </div>
        {isAuthenticated && (
          <Link to="/problems/new">
            <Button icon={<PlusCircle className="h-4 w-4" />}>Post Problem</Button>
          </Link>
        )}
      </div>

      {/* Domain Filter Pills */}
      {domains.length > 0 && (
        <div className="flex items-center gap-2 overflow-x-auto pb-1">
          <button
            onClick={() => {
              setDomain('all');
              setPage(0);
            }}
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
              onClick={() => {
                setDomain(d.slug);
                setPage(0);
              }}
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

      {/* Filter Bar */}
      <Card className="space-y-4">
        <form onSubmit={handleSearchSubmit} className="flex flex-col md:flex-row gap-3">
          <div className="relative flex-1">
            <Search className="absolute left-3.5 top-1/2 -translate-y-1/2 h-4 w-4 text-slate-400" />
            <input
              type="text"
              value={q}
              onChange={(e) => setQ(e.target.value)}
              placeholder="Search by problem title or description..."
              className="w-full rounded-xl border border-slate-300 dark:border-slate-700/80 bg-white dark:bg-navy-900/80 pl-10 pr-4 py-2.5 text-sm focus:border-indigo-500 focus:outline-none"
            />
          </div>
          <input
            type="text"
            value={language}
            onChange={(e) => setLanguage(e.target.value)}
            placeholder="Language / Tool"
            className="md:w-44 rounded-xl border border-slate-300 dark:border-slate-700/80 bg-white dark:bg-navy-900/80 px-3.5 py-2.5 text-sm focus:border-indigo-500 focus:outline-none"
          />
          <input
            type="text"
            value={tag}
            onChange={(e) => setTag(e.target.value)}
            placeholder="Tag (e.g. websocket)"
            className="md:w-44 rounded-xl border border-slate-300 dark:border-slate-700/80 bg-white dark:bg-navy-900/80 px-3.5 py-2.5 text-sm focus:border-indigo-500 focus:outline-none"
          />
          <Button type="submit" icon={<Filter className="h-4 w-4" />}>
            Search
          </Button>
        </form>

        <div className="flex flex-wrap items-center gap-3">
          <select
            value={categoryId}
            onChange={(e) => {
              setCategoryId(e.target.value);
              setPage(0);
            }}
            className="rounded-xl border border-slate-300 dark:border-slate-700/80 bg-white dark:bg-navy-900/80 px-3 py-2 text-xs sm:text-sm"
          >
            <option value="">All Categories</option>
            {categories.map((c) => (
              <option key={c.id} value={c.id}>
                {c.name}
              </option>
            ))}
          </select>

          <select
            value={difficulty}
            onChange={(e) => {
              setDifficulty(e.target.value as ProblemDifficulty | '');
              setPage(0);
            }}
            className="rounded-xl border border-slate-300 dark:border-slate-700/80 bg-white dark:bg-navy-900/80 px-3 py-2 text-xs sm:text-sm"
          >
            <option value="">All Difficulties</option>
            <option value="EASY">Easy</option>
            <option value="MEDIUM">Medium</option>
            <option value="HARD">Hard</option>
            <option value="EXPERT">Expert</option>
          </select>

          <select
            value={status}
            onChange={(e) => {
              setStatus(e.target.value as ProblemStatus | '');
              setPage(0);
            }}
            className="rounded-xl border border-slate-300 dark:border-slate-700/80 bg-white dark:bg-navy-900/80 px-3 py-2 text-xs sm:text-sm"
          >
            <option value="">All Statuses</option>
            <option value="OPEN">Open</option>
            <option value="AI_DRAFTED">AI Drafted</option>
            <option value="IN_PROGRESS">In Progress</option>
            <option value="SOLVED">Solved</option>
            <option value="CLOSED">Closed</option>
          </select>

          <select
            value={sort}
            onChange={(e) => {
              setSort(e.target.value);
              setPage(0);
            }}
            className="rounded-xl border border-slate-300 dark:border-slate-700/80 bg-white dark:bg-navy-900/80 px-3 py-2 text-xs sm:text-sm"
          >
            <option value="newest">Newest First</option>
            <option value="popular">Most Viewed</option>
            <option value="solutions">Most Solutions</option>
            <option value="urgent">Urgent First</option>
            <option value="oldest">Oldest First</option>
          </select>

          <Button variant="ghost" size="sm" onClick={clearFilters} icon={<X className="h-3.5 w-3.5" />}>
            Reset
          </Button>
        </div>
      </Card>

      {/* Results + Live Collaboration Split View */}
      <div className="grid lg:grid-cols-12 gap-6 items-start">
        <div className="lg:col-span-8 space-y-4">
          {loading ? (
            <div className="space-y-4">
              {[1, 2, 3].map((i) => (
                <SkeletonCard key={i} />
              ))}
            </div>
          ) : error ? (
            <ErrorState message={error} onRetry={() => fetchProblems(page)} />
          ) : !result || result.content.length === 0 ? (
            <EmptyState
              title="No matching problems found"
              description="Try broadening your search keywords or resetting your active filters."
              action={<Button onClick={clearFilters}>Clear Filters</Button>}
            />
          ) : (
            <>
              <div className="flex items-center justify-between text-xs text-slate-500 dark:text-slate-400">
                <span>
                  Showing {result.content.length} of {result.totalElements} problems
                </span>
                <span>
                  Page {result.page + 1} of {Math.max(result.totalPages, 1)}
                </span>
              </div>

              <div className="space-y-4">
                {result.content.map((problem) => (
                  <ProblemCard key={problem.id} problem={problem} />
                ))}
              </div>

              {result.totalPages > 1 && (
                <div className="flex items-center justify-center gap-3 pt-4">
                  <Button
                    variant="outline"
                    size="sm"
                    disabled={result.page === 0}
                    onClick={() => setPage((p) => Math.max(0, p - 1))}
                  >
                    Previous
                  </Button>
                  <span className="text-sm font-medium">
                    {result.page + 1} / {result.totalPages}
                  </span>
                  <Button
                    variant="outline"
                    size="sm"
                    disabled={result.last}
                    onClick={() => setPage((p) => p + 1)}
                  >
                    Next
                  </Button>
                </div>
              )}
            </>
          )}
        </div>

        <div className="lg:col-span-4 lg:sticky lg:top-24">
          <LiveChatPanel problems={result?.content || []} domainSlug={domain} compact defaultMode="ai" />
        </div>
      </div>
    </div>
  );
}
