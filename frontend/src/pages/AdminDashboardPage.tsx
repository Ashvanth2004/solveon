import React, { useEffect, useState } from 'react';
import { Ban, CheckCircle, Flag, ShieldAlert, Trash2, Users } from 'lucide-react';
import { adminApi } from '@/api/services';
import { getErrorMessage } from '@/api/client';
import { AdminStatsDto, ReportDto, UserProfile } from '@/types';
import { useToast } from '@/contexts/ToastContext';
import { Card } from '@/components/ui/Card';
import { Badge } from '@/components/ui/Badge';
import { Button } from '@/components/ui/Button';
import { ErrorState, LoadingSpinner } from '@/components/ui/States';

export function AdminDashboardPage() {
  const toast = useToast();
  const [stats, setStats] = useState<AdminStatsDto | null>(null);
  const [users, setUsers] = useState<UserProfile[]>([]);
  const [reports, setReports] = useState<ReportDto[]>([]);
  const [userSearch, setUserSearch] = useState('');
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const loadAll = async (q = userSearch) => {
    setLoading(true);
    setError(null);
    try {
      const [s, uPage, rPage] = await Promise.all([
        adminApi.getStats(),
        adminApi.listUsers(q, 0, 20),
        adminApi.listReports('', 0, 20),
      ]);
      setStats(s);
      setUsers(uPage.content);
      setReports(rPage.content);
    } catch (err) {
      setError(getErrorMessage(err, 'Failed to load admin console'));
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadAll('');
  }, []);

  const handleToggleSuspend = async (u: UserProfile) => {
    const next = !u.isSuspended;
    try {
      const updated = await adminApi.toggleSuspend(
        u.id,
        next,
        next ? 'Suspended by community moderator' : undefined
      );
      setUsers((prev) => prev.map((item) => (item.id === u.id ? updated : item)));
      toast.success(next ? `Suspended ${u.username}` : `Restored ${u.username}`);
    } catch (err) {
      toast.error(getErrorMessage(err, 'Action failed'));
    }
  };

  const handleResolveReport = async (r: ReportDto, status: 'RESOLVED' | 'DISMISSED') => {
    try {
      const updated = await adminApi.resolveReport(r.id, status, `Marked ${status} by admin`);
      setReports((prev) => prev.map((item) => (item.id === r.id ? updated : item)));
      toast.success(`Report #${r.id} ${status.toLowerCase()}`);
    } catch (err) {
      toast.error(getErrorMessage(err, 'Failed to update report'));
    }
  };

  const handleDeleteReportedProblem = async (problemId: number, reportId: number) => {
    if (!window.confirm(`Remove problem #${problemId} permanently?`)) return;
    try {
      await adminApi.deleteProblem(problemId);
      await adminApi.resolveReport(reportId, 'RESOLVED', 'Inappropriate problem removed');
      toast.success('Problem removed and report resolved');
      loadAll(userSearch);
    } catch (err) {
      toast.error(getErrorMessage(err, 'Failed to remove problem'));
    }
  };

  const [reportFilter, setReportFilter] = useState<'ALL' | 'PENDING' | 'AI_GUARDRAIL'>('ALL');
  const visibleReports = reports.filter((r) => {
    if (reportFilter === 'PENDING') return r.status === 'PENDING';
    if (reportFilter === 'AI_GUARDRAIL') return r.targetType === 'AI_GUARDRAIL';
    return true;
  });

  if (loading) return <LoadingSpinner label="Loading admin console..." />;
  if (error || !stats) return <ErrorState message={error || 'Admin access required'} onRetry={() => loadAll()} />;

  return (
    <div className="space-y-8 animate-fade-in">
      <div>
        <h1 className="text-2xl sm:text-3xl font-bold tracking-tight flex items-center gap-2.5">
          <ShieldAlert className="h-7 w-7 text-purple-400" />
          Admin Moderation Console
        </h1>
        <p className="mt-1 text-sm text-slate-500 dark:text-slate-400">
          Monitor platform health, manage user accounts, and resolve moderation reports.
        </p>
      </div>

      {/* Platform Stats */}
      <div className="grid grid-cols-2 sm:grid-cols-5 gap-4">
        <Card padding="sm">
          <p className="text-xs text-slate-400">Total Users</p>
          <p className="text-2xl font-extrabold">{stats.totalUsers}</p>
        </Card>
        <Card padding="sm">
          <p className="text-xs text-slate-400">Suspended Users</p>
          <p className="text-2xl font-extrabold text-rose-400">{stats.suspendedUsers}</p>
        </Card>
        <Card padding="sm">
          <p className="text-xs text-slate-400">Problems / Solved</p>
          <p className="text-2xl font-extrabold text-emerald-400">
            {stats.totalProblems} / {stats.solvedProblems}
          </p>
        </Card>
        <Card padding="sm">
          <p className="text-xs text-slate-400">Total Solutions</p>
          <p className="text-2xl font-extrabold text-indigo-400">{stats.totalSolutions}</p>
        </Card>
        <Card padding="sm">
          <p className="text-xs text-slate-400">Pending Reports</p>
          <p className="text-2xl font-extrabold text-amber-400">{stats.pendingReports}</p>
        </Card>
      </div>

      {/* Reports & AI Guardrail Queue */}
      <Card className="space-y-4">
        <div className="flex flex-wrap items-center justify-between gap-3">
          <h2 className="text-lg font-bold flex items-center gap-2">
            <Flag className="h-5 w-5 text-amber-400" />
            Moderation &amp; AI Guardrail Queue ({visibleReports.length})
          </h2>
          <div className="flex gap-1.5">
            {(['ALL', 'PENDING', 'AI_GUARDRAIL'] as const).map((tab) => (
              <Button
                key={tab}
                size="sm"
                variant={reportFilter === tab ? 'primary' : 'outline'}
                onClick={() => setReportFilter(tab)}
              >
                {tab === 'AI_GUARDRAIL' ? 'AI Guardrails' : tab === 'PENDING' ? 'Pending' : 'All'}
              </Button>
            ))}
          </div>
        </div>
        {visibleReports.length === 0 ? (
          <p className="text-sm text-slate-500 dark:text-slate-400">No reports in this view.</p>
        ) : (
          <div className="space-y-3">
            {visibleReports.map((r) => (
              <div
                key={r.id}
                className="rounded-xl border border-slate-200 dark:border-slate-700/60 p-4 flex flex-col sm:flex-row sm:items-center justify-between gap-3"
              >
                <div className="space-y-1">
                  <div className="flex flex-wrap items-center gap-2">
                    <Badge variant={r.status === 'PENDING' ? 'amber' : 'emerald'}>{r.status}</Badge>
                    <Badge variant={r.targetType === 'AI_GUARDRAIL' ? 'purple' : 'indigo'}>
                      {r.targetType} #{r.targetId}
                    </Badge>
                    <span className="text-xs text-slate-400">by @{r.reporterUsername}</span>
                  </div>
                  <p className="text-sm font-semibold">{r.reason}</p>
                  {r.details && <p className="text-xs text-slate-500 dark:text-slate-400">{r.details}</p>}
                </div>
                <div className="flex flex-wrap items-center gap-2">
                  {r.targetType === 'PROBLEM' && r.status === 'PENDING' && (
                    <Button
                      size="sm"
                      variant="danger"
                      onClick={() => handleDeleteReportedProblem(r.targetId, r.id)}
                      icon={<Trash2 className="h-3.5 w-3.5" />}
                    >
                      Remove Problem
                    </Button>
                  )}
                  {r.status === 'PENDING' && (
                    <>
                      <Button
                        size="sm"
                        variant="secondary"
                        onClick={() => handleResolveReport(r, 'RESOLVED')}
                        icon={<CheckCircle className="h-3.5 w-3.5" />}
                      >
                        Resolve
                      </Button>
                      <Button size="sm" variant="ghost" onClick={() => handleResolveReport(r, 'DISMISSED')}>
                        Dismiss
                      </Button>
                    </>
                  )}
                </div>
              </div>
            ))}
          </div>
        )}
      </Card>

      {/* User Management */}
      <Card className="space-y-4">
        <div className="flex flex-wrap items-center justify-between gap-3">
          <h2 className="text-lg font-bold flex items-center gap-2">
            <Users className="h-5 w-5 text-indigo-400" />
            User Directory
          </h2>
          <form
            onSubmit={(e) => {
              e.preventDefault();
              loadAll(userSearch);
            }}
            className="flex gap-2"
          >
            <input
              type="text"
              value={userSearch}
              onChange={(e) => setUserSearch(e.target.value)}
              placeholder="Search username or email..."
              className="rounded-xl border border-slate-300 dark:border-slate-700/80 bg-white dark:bg-navy-900/80 px-3 py-1.5 text-sm"
            />
            <Button type="submit" size="sm" variant="secondary">
              Filter
            </Button>
          </form>
        </div>

        <div className="overflow-x-auto">
          <table className="w-full text-left text-sm">
            <thead className="border-b border-slate-200 dark:border-slate-700/60 text-xs uppercase text-slate-400">
              <tr>
                <th className="py-2.5 pr-4">User</th>
                <th className="py-2.5 pr-4">Email</th>
                <th className="py-2.5 pr-4">Rep</th>
                <th className="py-2.5 pr-4">Status</th>
                <th className="py-2.5 text-right">Action</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-200/60 dark:divide-slate-800/70">
              {users.map((u) => (
                <tr key={u.id}>
                  <td className="py-3 pr-4 font-semibold">{u.username}</td>
                  <td className="py-3 pr-4 text-slate-500 dark:text-slate-400">{u.email}</td>
                  <td className="py-3 pr-4">{u.reputationPoints}</td>
                  <td className="py-3 pr-4">
                    {u.isSuspended ? (
                      <Badge variant="rose">Suspended</Badge>
                    ) : (
                      <Badge variant="emerald">Active</Badge>
                    )}
                  </td>
                  <td className="py-3 text-right">
                    {!u.roles.includes('ROLE_ADMIN') && (
                      <Button
                        size="sm"
                        variant={u.isSuspended ? 'secondary' : 'danger'}
                        onClick={() => handleToggleSuspend(u)}
                        icon={<Ban className="h-3.5 w-3.5" />}
                      >
                        {u.isSuspended ? 'Unsuspend' : 'Suspend'}
                      </Button>
                    )}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </Card>
    </div>
  );
}
