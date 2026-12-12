import React, { useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { Award, CheckCircle2, Edit3, FileCode2, Flag, FolderGit2, Trophy } from 'lucide-react';
import { reportApi, userApi } from '@/api/services';
import { getErrorMessage } from '@/api/client';
import { UserProfile } from '@/types';
import { useAuth } from '@/contexts/AuthContext';
import { useToast } from '@/contexts/ToastContext';
import { Card } from '@/components/ui/Card';
import { Avatar } from '@/components/ui/Avatar';
import { Badge } from '@/components/ui/Badge';
import { Button } from '@/components/ui/Button';
import { Input, TextArea } from '@/components/ui/Input';
import { Modal } from '@/components/ui/Modal';
import { ErrorState, LoadingSpinner } from '@/components/ui/States';
import { formatRelativeDate } from '@/components/problems/ProblemCard';

export function UserProfilePage() {
  const { username } = useParams<{ username: string }>();
  const { user: currentUser, isAuthenticated } = useAuth();
  const toast = useToast();
  const targetUsername = username || currentUser?.username;

  const [profile, setProfile] = useState<UserProfile | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [reportOpen, setReportOpen] = useState(false);
  const [reportReason, setReportReason] = useState('');
  const [reportDetails, setReportDetails] = useState('');

  useEffect(() => {
    if (!targetUsername) return;
    setLoading(true);
    setError(null);
    userApi
      .getProfile(targetUsername)
      .then(setProfile)
      .catch((err) => setError(getErrorMessage(err, 'Profile not found')))
      .finally(() => setLoading(false));
  }, [targetUsername]);

  if (loading) return <LoadingSpinner label="Loading profile..." />;
  if (error || !profile) return <ErrorState message={error || 'Profile not found'} />;

  const isOwnProfile = currentUser?.id === profile.id;

  const metrics = [
    { label: 'Reputation', value: profile.reputationPoints, icon: Trophy, color: 'text-amber-400' },
    { label: 'Problems Posted', value: profile.problemsPostedCount, icon: FolderGit2, color: 'text-blue-400' },
    { label: 'Problems Solved', value: profile.problemsSolvedCount, icon: CheckCircle2, color: 'text-emerald-400' },
    { label: 'Solutions Submitted', value: profile.solutionsSubmittedCount, icon: FileCode2, color: 'text-indigo-400' },
    { label: 'Accepted Solutions', value: profile.acceptedSolutionsCount, icon: Award, color: 'text-purple-400' },
  ];

  return (
    <div className="max-w-4xl mx-auto space-y-6 animate-fade-in">
      <Card className="flex flex-col sm:flex-row sm:items-center justify-between gap-6">
        <div className="flex flex-col sm:flex-row sm:items-center gap-5">
          <Avatar username={profile.username} avatarUrl={profile.avatarUrl} size="xl" />
          <div className="space-y-2">
            <div className="flex flex-wrap items-center gap-2.5">
              <h1 className="text-2xl font-extrabold text-slate-900 dark:text-white">
                {profile.fullName || profile.username}
              </h1>
              <Badge variant="indigo">@{profile.username}</Badge>
              {profile.roles.includes('ROLE_ADMIN') && <Badge variant="purple">Admin</Badge>}
              {profile.roles.includes('ROLE_DOMAIN_EXPERT') && <Badge variant="emerald">Domain Expert</Badge>}
              {(profile.aiVerifiedCount ?? 0) > 0 && (
                <Badge variant="cyan">AI Verifier ({profile.aiVerifiedCount})</Badge>
              )}
              {profile.acceptedSolutionsCount > 0 && (
                <Badge variant="amber">Verified Solver</Badge>
              )}
            </div>
            <p className="text-sm text-slate-600 dark:text-slate-300 max-w-xl">
              {profile.bio || 'No biography added yet.'}
            </p>
            {profile.skills.length > 0 && (
              <div className="flex flex-wrap gap-1.5 pt-1">
                {profile.skills.map((skill) => (
                  <Badge key={skill} variant="cyan">
                    {skill}
                  </Badge>
                ))}
              </div>
            )}
          </div>
        </div>

        {isOwnProfile ? (
          <Link to="/profile/edit" className="shrink-0">
            <Button variant="outline" icon={<Edit3 className="h-4 w-4" />}>
              Edit Profile
            </Button>
          </Link>
        ) : (
          isAuthenticated && (
            <Button
              variant="ghost"
              size="sm"
              onClick={() => setReportOpen(true)}
              icon={<Flag className="h-4 w-4" />}
            >
              Report User
            </Button>
          )
        )}
      </Card>

      <div className="grid grid-cols-2 sm:grid-cols-5 gap-3.5">
        {metrics.map((m) => (
          <Card key={m.label} padding="sm" className="text-center space-y-1">
            <m.icon className={`h-5 w-5 mx-auto ${m.color}`} />
            <p className="text-2xl font-extrabold text-slate-900 dark:text-white">{m.value}</p>
            <p className="text-[11px] font-medium text-slate-500 dark:text-slate-400">{m.label}</p>
          </Card>
        ))}
      </div>

      <Card className="space-y-4">
        <h2 className="text-lg font-bold">Recent Reputation &amp; Contribution History</h2>
        {profile.recentContributions.length === 0 ? (
          <p className="text-sm text-slate-500 dark:text-slate-400">
            No reputation transactions recorded yet. Submit solutions or upvote fixes to earn points!
          </p>
        ) : (
          <div className="divide-y divide-slate-200/70 dark:divide-slate-700/50">
            {profile.recentContributions.map((tx) => (
              <div key={tx.id} className="py-3 flex items-center justify-between gap-4 text-sm">
                <div>
                  <p className="font-medium text-slate-800 dark:text-slate-200">
                    {tx.description || tx.reason}
                  </p>
                  <p className="text-xs text-slate-400">{formatRelativeDate(tx.createdAt)}</p>
                </div>
                <Badge variant="emerald">+{tx.points} pts</Badge>
              </div>
            ))}
          </div>
        )}
      </Card>

      <Modal open={reportOpen} onClose={() => setReportOpen(false)} title={`Report @${profile.username}`}>
        <form
          onSubmit={async (e) => {
            e.preventDefault();
            if (!reportReason.trim()) return;
            try {
              await reportApi.create({
                targetType: 'USER',
                targetId: profile.id,
                reason: reportReason.trim(),
                details: reportDetails.trim() || undefined,
              });
              toast.success('User report submitted to moderators');
              setReportOpen(false);
              setReportReason('');
              setReportDetails('');
            } catch (err) {
              toast.error(getErrorMessage(err, 'Failed to submit report'));
            }
          }}
          className="space-y-4"
        >
          <Input
            label="Reason"
            value={reportReason}
            onChange={(e) => setReportReason(e.target.value)}
            placeholder="Abusive behavior, spam, harassment..."
            required
          />
          <TextArea
            label="Details (optional)"
            rows={3}
            value={reportDetails}
            onChange={(e) => setReportDetails(e.target.value)}
          />
          <div className="flex justify-end gap-2">
            <Button type="button" variant="outline" onClick={() => setReportOpen(false)}>
              Cancel
            </Button>
            <Button type="submit" variant="danger">
              Submit Report
            </Button>
          </div>
        </form>
      </Modal>
    </div>
  );
}
