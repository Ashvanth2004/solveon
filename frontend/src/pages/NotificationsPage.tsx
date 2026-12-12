import React, { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { Bell, CheckCheck, ExternalLink } from 'lucide-react';
import { notificationApi } from '@/api/services';
import { getErrorMessage } from '@/api/client';
import { NotificationDto, PagedResponse } from '@/types';
import { useToast } from '@/contexts/ToastContext';
import { Card } from '@/components/ui/Card';
import { Badge } from '@/components/ui/Badge';
import { Button } from '@/components/ui/Button';
import { EmptyState, ErrorState, SkeletonCard } from '@/components/ui/States';
import { formatRelativeDate } from '@/components/problems/ProblemCard';

export function NotificationsPage() {
  const toast = useToast();
  const [data, setData] = useState<PagedResponse<NotificationDto> | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const load = async () => {
    setLoading(true);
    setError(null);
    try {
      setData(await notificationApi.list());
    } catch (err) {
      setError(getErrorMessage(err, 'Failed to load notifications'));
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    load();
  }, []);

  const handleMarkRead = async (id: number) => {
    try {
      await notificationApi.markRead(id);
      setData((prev) =>
        prev
          ? {
              ...prev,
              content: prev.content.map((n) => (n.id === id ? { ...n, isRead: true } : n)),
            }
          : prev
      );
      window.dispatchEvent(new CustomEvent('solveon:notifications-updated'));
    } catch (err) {
      toast.error(getErrorMessage(err, 'Failed to mark notification read'));
    }
  };

  const handleMarkAllRead = async () => {
    try {
      await notificationApi.markAllRead();
      setData((prev) =>
        prev ? { ...prev, content: prev.content.map((n) => ({ ...n, isRead: true })) } : prev
      );
      window.dispatchEvent(new CustomEvent('solveon:notifications-updated'));
      toast.success('All notifications marked as read');
    } catch (err) {
      toast.error(getErrorMessage(err, 'Failed to mark all as read'));
    }
  };

  return (
    <div className="max-w-3xl mx-auto space-y-6 animate-fade-in">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl sm:text-3xl font-bold tracking-tight">Notifications</h1>
          <p className="mt-1 text-sm text-slate-500 dark:text-slate-400">
            Live activity for solutions, upvotes, comments, and discussion rooms.
          </p>
        </div>
        <Button variant="outline" size="sm" onClick={handleMarkAllRead} icon={<CheckCheck className="h-4 w-4" />}>
          Mark All Read
        </Button>
      </div>

      {loading ? (
        <div className="space-y-3">
          <SkeletonCard />
          <SkeletonCard />
        </div>
      ) : error ? (
        <ErrorState message={error} onRetry={load} />
      ) : !data || data.content.length === 0 ? (
        <EmptyState
          icon={<Bell className="h-7 w-7" />}
          title="You're all caught up"
          description="New solutions, upvotes, comments, and mentions will appear here in real time."
        />
      ) : (
        <div className="space-y-3">
          {data.content.map((n) => (
            <Card
              key={n.id}
              className={`flex flex-col sm:flex-row sm:items-center justify-between gap-3 ${
                !n.isRead ? 'border-indigo-500/40 bg-indigo-500/5' : ''
              }`}
            >
              <div className="space-y-1">
                <div className="flex items-center gap-2">
                  {!n.isRead && <span className="h-2 w-2 rounded-full bg-indigo-500" />}
                  <span className="font-semibold text-sm text-slate-900 dark:text-white">{n.title}</span>
                  <Badge variant="default">{n.type.replace('_', ' ')}</Badge>
                </div>
                <p className="text-sm text-slate-600 dark:text-slate-300">{n.message}</p>
                <p className="text-xs text-slate-400">{formatRelativeDate(n.createdAt)}</p>
              </div>
              <div className="flex items-center gap-2 shrink-0">
                {n.linkUrl && (
                  <Link to={n.linkUrl} onClick={() => !n.isRead && handleMarkRead(n.id)}>
                    <Button size="sm" variant="secondary" icon={<ExternalLink className="h-3.5 w-3.5" />}>
                      View
                    </Button>
                  </Link>
                )}
                {!n.isRead && (
                  <Button size="sm" variant="ghost" onClick={() => handleMarkRead(n.id)}>
                    Mark read
                  </Button>
                )}
              </div>
            </Card>
          ))}
        </div>
      )}
    </div>
  );
}
