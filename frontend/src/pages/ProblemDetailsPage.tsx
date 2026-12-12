import React, { useCallback, useEffect, useState } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import {
  ArrowUp,
  Bot,
  CheckCircle2,
  Clock,
  Edit3,
  Eye,
  Flag,
  Flame,
  MessageSquare,
  MessageSquareCode,
  Send,
  ShieldCheck,
  Sparkles,
  Trash2,
} from 'lucide-react';
import { Client } from '@stomp/stompjs';
import SockJS from 'sockjs-client';
import { problemApi, reportApi, solutionApi } from '@/api/services';
import { getErrorMessage } from '@/api/client';
import { CommentDto, ProblemDto, SolutionDto } from '@/types';
import { useAuth } from '@/contexts/AuthContext';
import { useToast } from '@/contexts/ToastContext';
import { Card } from '@/components/ui/Card';
import { Button } from '@/components/ui/Button';
import { Badge, DifficultyBadge, StatusBadge } from '@/components/ui/Badge';
import { Avatar } from '@/components/ui/Avatar';
import { CodeBlock } from '@/components/ui/CodeBlock';
import { Modal } from '@/components/ui/Modal';
import { Input, TextArea } from '@/components/ui/Input';
import { EmptyState, ErrorState, LoadingSpinner } from '@/components/ui/States';
import { formatRelativeDate } from '@/components/problems/ProblemCard';
import { LiveChatPanel } from '@/components/discussion/LiveChatPanel';

export function ProblemDetailsPage() {
  const { id } = useParams<{ id: string }>();
  const { user, token, isAuthenticated, isAdmin, refreshUser } = useAuth();
  const toast = useToast();
  const navigate = useNavigate();

  const [problem, setProblem] = useState<ProblemDto | null>(null);
  const [solutions, setSolutions] = useState<SolutionDto[]>([]);
  const [problemComments, setProblemComments] = useState<CommentDto[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  // New solution form
  const [solContent, setSolContent] = useState('');
  const [solCode, setSolCode] = useState('');
  const [solLang, setSolLang] = useState('');
  const [submittingSol, setSubmittingSol] = useState(false);

  // Edit solution state
  const [editingSol, setEditingSol] = useState<SolutionDto | null>(null);
  const [editSolContent, setEditSolContent] = useState('');
  const [editSolCode, setEditSolCode] = useState('');

  // Problem comment
  const [commentText, setCommentText] = useState('');
  const [solutionCommentDrafts, setSolutionCommentDrafts] = useState<Record<number, string>>({});

  // Report modal
  const [reportTarget, setReportTarget] = useState<{ type: 'PROBLEM' | 'SOLUTION' | 'AI_GUARDRAIL'; targetId: number } | null>(null);
  const [reportReason, setReportReason] = useState('');
  const [reportDetails, setReportDetails] = useState('');
  const [runningTriage, setRunningTriage] = useState(false);

  const loadData = useCallback(async (incrementView = false) => {
    if (!id) return;
    setError(null);
    try {
      const [p, sols, comments] = await Promise.all([
        problemApi.getById(id, incrementView),
        solutionApi.listForProblem(id),
        solutionApi.listProblemComments(id),
      ]);
      setProblem(p);
      setSolutions(sols);
      setProblemComments(comments);
      if (incrementView) {
        setSolLang(p.programmingLanguage || '');
      }
    } catch (err) {
      setError(getErrorMessage(err, 'Failed to load problem details'));
    } finally {
      setLoading(false);
    }
  }, [id]);

  useEffect(() => {
    setLoading(true);
    loadData(true);
  }, [loadData]);

  // Live updates via STOMP (new solutions, votes, solved status)
  useEffect(() => {
    if (!id || !token) return;
    const wsUrl = import.meta.env.VITE_WS_URL || '/ws';
    const client = new Client({
      webSocketFactory: () => new SockJS(wsUrl),
      connectHeaders: { Authorization: `Bearer ${token}` },
      reconnectDelay: 5000,
      onConnect: () => {
        client.subscribe(`/topic/problems/${id}/updates`, () => {
          loadData(false);
        });
      },
    });
    client.activate();
    return () => {
      client.deactivate();
    };
  }, [id, token, loadData]);

  const handleDeleteProblem = async () => {
    if (!problem || !window.confirm('Delete this problem permanently?')) return;
    try {
      await problemApi.remove(problem.id);
      toast.success('Problem deleted');
      navigate('/explore');
    } catch (err) {
      toast.error(getErrorMessage(err, 'Unable to delete problem'));
    }
  };

  const handleToggleCloseProblem = async () => {
    if (!problem) return;
    const nextStatus = problem.status === 'CLOSED' ? 'OPEN' : 'CLOSED';
    try {
      const updated = await problemApi.update(problem.id, { status: nextStatus });
      setProblem(updated);
      toast.success(nextStatus === 'CLOSED' ? 'Problem marked as CLOSED' : 'Problem reopened');
    } catch (err) {
      toast.error(getErrorMessage(err, 'Unable to update problem status'));
    }
  };

  const handleSubmitSolution = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!id || solContent.trim().length < 10) {
      toast.warning('Please provide at least 10 characters explaining your solution.');
      return;
    }
    setSubmittingSol(true);
    try {
      await solutionApi.create(id, {
        content: solContent.trim(),
        codeSnippet: solCode.trim() || undefined,
        programmingLanguage: solLang.trim() || undefined,
      });
      setSolContent('');
      setSolCode('');
      toast.success('Solution submitted!');
      await loadData(false);
    } catch (err) {
      toast.error(getErrorMessage(err, 'Failed to submit solution'));
    } finally {
      setSubmittingSol(false);
    }
  };

  const handleVote = async (solutionId: number) => {
    if (!isAuthenticated) {
      toast.info('Please sign in to vote on solutions');
      return;
    }
    try {
      const updated = await solutionApi.toggleVote(solutionId);
      setSolutions((prev) => prev.map((s) => (s.id === solutionId ? updated : s)));
      refreshUser();
    } catch (err) {
      toast.error(getErrorMessage(err, 'Unable to vote'));
    }
  };

  const handleAccept = async (solutionId: number) => {
    try {
      await solutionApi.accept(solutionId);
      toast.success('Solution accepted! Problem marked as SOLVED.');
      await loadData(false);
      refreshUser();
    } catch (err) {
      toast.error(getErrorMessage(err, 'Unable to accept solution'));
    }
  };

  const handleVerifyAiDraft = async (solutionId: number) => {
    try {
      const updated = await solutionApi.verifyAiDraft(solutionId);
      setSolutions((prev) => prev.map((s) => (s.id === solutionId ? updated : s)));
      toast.success('AI draft verified! +10 reputation awarded.');
      refreshUser();
    } catch (err) {
      toast.error(getErrorMessage(err, 'Unable to verify AI draft'));
    }
  };

  const handleRunAiTriage = async () => {
    if (!problem) return;
    setRunningTriage(true);
    try {
      await problemApi.triggerAiTriage(problem.id);
      toast.success('Solveon AI Co-Pilot triage completed');
      await loadData(false);
    } catch (err) {
      toast.error(getErrorMessage(err, 'Failed to run AI triage'));
    } finally {
      setRunningTriage(false);
    }
  };

  const handleSaveEditedSolution = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!editingSol) return;
    try {
      const updated = await solutionApi.update(editingSol.id, {
        content: editSolContent,
        codeSnippet: editSolCode,
        programmingLanguage: editingSol.programmingLanguage,
      });
      setSolutions((prev) => prev.map((s) => (s.id === updated.id ? updated : s)));
      setEditingSol(null);
      toast.success('Solution updated');
    } catch (err) {
      toast.error(getErrorMessage(err, 'Failed to update solution'));
    }
  };

  const handleDeleteSolution = async (solutionId: number) => {
    if (!window.confirm('Delete this solution?')) return;
    try {
      await solutionApi.remove(solutionId);
      toast.success('Solution deleted');
      await loadData(false);
    } catch (err) {
      toast.error(getErrorMessage(err, 'Failed to delete solution'));
    }
  };

  const handleAddProblemComment = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!id || !commentText.trim()) return;
    try {
      const added = await solutionApi.addProblemComment(id, commentText.trim());
      setProblemComments((prev) => [...prev, added]);
      setCommentText('');
    } catch (err) {
      toast.error(getErrorMessage(err, 'Failed to post comment'));
    }
  };

  const handleAddSolutionComment = async (solutionId: number) => {
    const text = (solutionCommentDrafts[solutionId] || '').trim();
    if (!text) return;
    try {
      const added = await solutionApi.addSolutionComment(solutionId, text);
      setSolutions((prev) =>
        prev.map((s) => (s.id === solutionId ? { ...s, comments: [...s.comments, added] } : s))
      );
      setSolutionCommentDrafts((prev) => ({ ...prev, [solutionId]: '' }));
    } catch (err) {
      toast.error(getErrorMessage(err, 'Failed to post comment'));
    }
  };

  const handleSubmitReport = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!reportTarget || !reportReason.trim()) return;
    try {
      await reportApi.create({
        targetType: reportTarget.type,
        targetId: reportTarget.targetId,
        reason: reportReason.trim(),
        details: reportDetails.trim() || undefined,
      });
      toast.success('Report submitted to moderators');
      setReportTarget(null);
      setReportReason('');
      setReportDetails('');
    } catch (err) {
      toast.error(getErrorMessage(err, 'Failed to submit report'));
    }
  };

  if (loading) return <LoadingSpinner label="Loading problem..." />;
  if (error || !problem) return <ErrorState message={error || 'Problem not found'} onRetry={() => loadData(false)} />;

  const isOwner = user?.id === problem.author.id;

  return (
    <div className="max-w-7xl mx-auto animate-fade-in">
      <div className="grid lg:grid-cols-12 gap-6 items-start">
        {/* Left Main Column: Problem, Comments, Solutions */}
        <div className="lg:col-span-7 xl:col-span-8 space-y-6">
          {/* Problem Header Card */}
      <Card className="space-y-5">
        <div className="flex flex-wrap items-start justify-between gap-4">
          <div className="space-y-3 flex-1 min-w-0">
            <div className="flex flex-wrap items-center gap-2">
              <StatusBadge status={problem.status} />
              <DifficultyBadge difficulty={problem.difficulty} />
              {problem.domain && <Badge variant="indigo">{problem.domain.name}</Badge>}
              {problem.programmingLanguage && <Badge variant="purple">{problem.programmingLanguage}</Badge>}
              {problem.contextType && <Badge variant="cyan">{problem.contextType.replace('_', ' ')}</Badge>}
              {problem.category && <Badge variant="default">{problem.category.name}</Badge>}
              {problem.isUrgent && (
                <Badge variant="rose">
                  <Flame className="h-3 w-3" /> Urgent
                </Badge>
              )}
            </div>
            <h1 className="text-2xl sm:text-3xl font-extrabold tracking-tight text-slate-900 dark:text-white">
              {problem.title}
            </h1>
          </div>

          <div className="flex flex-wrap items-center gap-2">
            <Link to={`/problems/${problem.id}/discuss`}>
              <Button icon={<MessageSquareCode className="h-4 w-4" />}>
                Live Discussion Room
              </Button>
            </Link>
            {(isOwner || isAdmin) && (
              <>
                {isOwner && (
                  <>
                    <Link to={`/problems/${problem.id}/edit`}>
                      <Button variant="outline" size="sm" icon={<Edit3 className="h-4 w-4" />}>
                        Edit
                      </Button>
                    </Link>
                    {problem.status !== 'SOLVED' && (
                      <Button variant="secondary" size="sm" onClick={handleToggleCloseProblem}>
                        {problem.status === 'CLOSED' ? 'Reopen' : 'Close'}
                      </Button>
                    )}
                  </>
                )}
                <Button variant="danger" size="sm" onClick={handleDeleteProblem} icon={<Trash2 className="h-4 w-4" />}>
                  Delete
                </Button>
              </>
            )}
            {isAuthenticated && !isOwner && (
              <Button
                variant="ghost"
                size="sm"
                onClick={() => setReportTarget({ type: 'PROBLEM', targetId: problem.id })}
                icon={<Flag className="h-4 w-4" />}
              >
                Report
              </Button>
            )}
          </div>
        </div>

        <div className="flex flex-wrap items-center gap-5 text-xs text-slate-500 dark:text-slate-400 border-y border-slate-200/70 dark:border-slate-700/50 py-3">
          <Link to={`/profile/${problem.author.username}`} className="flex items-center gap-2 hover:text-indigo-400">
            <Avatar username={problem.author.username} avatarUrl={problem.author.avatarUrl} size="xs" />
            <span className="font-semibold text-slate-800 dark:text-slate-200">{problem.author.username}</span>
            <span>({problem.author.reputationPoints} rep)</span>
          </Link>
          <span className="inline-flex items-center gap-1">
            <Clock className="h-3.5 w-3.5" /> Posted {formatRelativeDate(problem.createdAt)}
          </span>
          <span className="inline-flex items-center gap-1">
            <Eye className="h-3.5 w-3.5" /> {problem.viewCount} views
          </span>
          <span className="inline-flex items-center gap-1">
            <MessageSquare className="h-3.5 w-3.5" /> {solutions.length} solutions
          </span>
        </div>

        <div className="prose prose-slate dark:prose-invert max-w-none whitespace-pre-wrap text-sm sm:text-base leading-relaxed">
          {problem.description}
        </div>

        {problem.aiTriageSummary ? (
          <div className="rounded-xl border border-purple-500/30 bg-purple-500/10 p-3.5 flex items-start gap-3 text-xs sm:text-sm">
            <Bot className="h-5 w-5 text-purple-400 shrink-0 mt-0.5" />
            <div className="space-y-0.5">
              <p className="font-semibold text-purple-600 dark:text-purple-300">Solveon AI Co-Pilot Triage</p>
              <p className="text-slate-700 dark:text-slate-200">{problem.aiTriageSummary}</p>
            </div>
          </div>
        ) : (
          isAuthenticated && (
            <div className="flex justify-end">
              <Button
                size="sm"
                variant="outline"
                loading={runningTriage}
                onClick={handleRunAiTriage}
                icon={<Sparkles className="h-3.5 w-3.5 text-purple-400" />}
              >
                Analyze with Solveon AI Co-Pilot
              </Button>
            </div>
          )
        )}

        {problem.codeSnippet && (
          problem.contextType === 'FORMULA' ? (
            <div className="rounded-xl border border-cyan-500/30 bg-cyan-500/5 p-4 space-y-1.5">
              <p className="text-[11px] font-mono uppercase tracking-wider text-cyan-400">
                Mathematical / Financial Formula
              </p>
              <pre className="font-mono text-sm sm:text-base text-slate-900 dark:text-cyan-100 whitespace-pre-wrap">
                {problem.codeSnippet}
              </pre>
            </div>
          ) : problem.contextType === 'DATA_TABLE' && problem.codeSnippet.includes('|') ? (
            <div className="rounded-xl border border-indigo-500/25 overflow-x-auto bg-white/60 dark:bg-navy-900/70">
              <table className="w-full text-left text-xs sm:text-sm">
                <tbody>
                  {problem.codeSnippet
                    .split('\n')
                    .filter((row) => row.trim().length > 0)
                    .map((row, rIdx) => (
                      <tr
                        key={rIdx}
                        className={
                          rIdx === 0
                            ? 'bg-indigo-500/10 font-semibold text-slate-900 dark:text-white border-b border-indigo-500/20'
                            : 'border-b border-slate-200/60 dark:border-slate-800/60'
                        }
                      >
                        {row.split('|').map((cell, cIdx) => (
                          <td key={cIdx} className="px-3.5 py-2 font-mono">
                            {cell.trim()}
                          </td>
                        ))}
                      </tr>
                    ))}
                </tbody>
              </table>
            </div>
          ) : problem.contextType === 'SCENARIO' ? (
            <div className="rounded-xl border border-amber-500/30 bg-amber-500/5 p-4 space-y-1.5">
              <p className="text-[11px] font-mono uppercase tracking-wider text-amber-400">
                Operational / Real-World Scenario
              </p>
              <p className="text-sm text-slate-800 dark:text-slate-200 whitespace-pre-wrap">
                {problem.codeSnippet}
              </p>
            </div>
          ) : (
            <CodeBlock code={problem.codeSnippet} language={problem.programmingLanguage || 'code'} />
          )
        )}

        {problem.attachments.length > 0 && (
          <div className="space-y-2">
            <p className="text-xs font-semibold uppercase tracking-wider text-slate-500">Attachments</p>
            <div className="grid sm:grid-cols-2 gap-3">
              {problem.attachments.map((att) => (
                <a
                  key={att.id}
                  href={att.url}
                  target="_blank"
                  rel="noreferrer"
                  className="block rounded-xl overflow-hidden border border-slate-200 dark:border-slate-700/70 hover:border-indigo-500"
                >
                  <img src={att.url} alt={att.fileName} className="max-h-64 w-full object-contain bg-black/20" />
                </a>
              ))}
            </div>
          </div>
        )}

        {problem.tags.length > 0 && (
          <div className="flex flex-wrap gap-2">
            {problem.tags.map((t) => (
              <Link
                key={t}
                to={`/explore?tag=${t}`}
                className="rounded-full bg-indigo-500/10 border border-indigo-500/25 px-3 py-1 text-xs font-mono text-indigo-500 dark:text-indigo-300 hover:bg-indigo-500/20"
              >
                #{t}
              </Link>
            ))}
          </div>
        )}

        {/* Problem Comments */}
        <div className="border-t border-slate-200/70 dark:border-slate-700/50 pt-4 space-y-3">
          <h3 className="text-xs font-semibold uppercase tracking-wider text-slate-500">
            Clarifications &amp; Comments ({problemComments.length})
          </h3>
          {problemComments.map((c) => (
            <div key={c.id} className="text-xs sm:text-sm flex items-start gap-2.5 bg-slate-100/80 dark:bg-navy-900/70 rounded-xl px-3.5 py-2.5">
              <Link to={`/profile/${c.author.username}`} className="font-semibold text-indigo-500 dark:text-indigo-300 shrink-0">
                {c.author.username}
              </Link>
              <span className="text-slate-700 dark:text-slate-300 flex-1">{c.content}</span>
              <span className="text-[11px] text-slate-400 shrink-0">{formatRelativeDate(c.createdAt)}</span>
            </div>
          ))}
          {isAuthenticated && (
            <form onSubmit={handleAddProblemComment} className="flex gap-2">
              <input
                type="text"
                value={commentText}
                onChange={(e) => setCommentText(e.target.value)}
                placeholder="Ask for clarification or add a quick note..."
                className="flex-1 rounded-xl border border-slate-300 dark:border-slate-700/80 bg-white dark:bg-navy-900/80 px-3 py-2 text-xs sm:text-sm"
              />
              <Button type="submit" size="sm" variant="secondary">
                Comment
              </Button>
            </form>
          )}
        </div>
      </Card>

      {/* Solutions Section */}
      <div className="space-y-4">
        <h2 className="text-xl font-bold flex items-center gap-2">
          Community Solutions ({solutions.length})
        </h2>

        {solutions.length === 0 ? (
          <EmptyState
            title="No solutions yet"
            description="Be the first to propose a working solution or join the live discussion room to debug together."
          />
        ) : (
          solutions.map((sol) => (
            <Card
              key={sol.id}
              className={`space-y-4 ${
                sol.isAccepted
                  ? 'border-emerald-500/50 ring-1 ring-emerald-500/30'
                  : sol.authorType === 'AI_AGENT'
                  ? 'border-transparent ring-1 ring-purple-500/50 bg-gradient-to-br from-purple-500/10 via-indigo-500/5 to-cyan-500/10'
                  : ''
              }`}
            >
              <div className="flex flex-wrap items-center justify-between gap-3">
                <div className="flex items-center gap-3">
                  {sol.authorType === 'AI_AGENT' ? (
                    <div className="flex items-center gap-2.5">
                      <div className="h-8 w-8 rounded-full bg-gradient-to-br from-purple-500 to-cyan-500 flex items-center justify-center text-white">
                        <Bot className="h-4 w-4" />
                      </div>
                      <div>
                        <p className="text-sm font-semibold text-purple-600 dark:text-purple-300">
                          Solveon AI Co-Pilot
                        </p>
                        <p className="text-xs text-slate-500 dark:text-slate-400">
                          AI Draft • {formatRelativeDate(sol.createdAt)}
                        </p>
                      </div>
                    </div>
                  ) : (
                    <Link to={`/profile/${sol.author.username}`} className="flex items-center gap-2.5">
                      <Avatar username={sol.author.username} avatarUrl={sol.author.avatarUrl} size="sm" />
                      <div>
                        <p className="text-sm font-semibold text-slate-900 dark:text-white">
                          {sol.author.username}
                        </p>
                        <p className="text-xs text-slate-500 dark:text-slate-400">
                          {sol.author.reputationPoints} rep • {formatRelativeDate(sol.createdAt)}
                        </p>
                      </div>
                    </Link>
                  )}
                  {sol.authorType === 'AI_AGENT' && <Badge variant="purple">AI Draft</Badge>}
                  {sol.isAiVerified && (
                    <Badge variant="cyan">
                      <ShieldCheck className="h-3.5 w-3.5" /> Verified by @{sol.verifiedByUsername}
                    </Badge>
                  )}
                  {sol.isAccepted && (
                    <Badge variant="emerald">
                      <CheckCircle2 className="h-3.5 w-3.5" /> Accepted Solution
                    </Badge>
                  )}
                </div>

                <div className="flex flex-wrap items-center gap-2">
                  <Button
                    variant={sol.upvotedByCurrentUser ? 'primary' : 'outline'}
                    size="sm"
                    onClick={() => handleVote(sol.id)}
                    icon={<ArrowUp className="h-4 w-4" />}
                  >
                    Upvote ({sol.upvoteCount})
                  </Button>

                  {isAuthenticated && sol.authorType === 'AI_AGENT' && !sol.isAiVerified && (
                    <Button
                      variant="secondary"
                      size="sm"
                      onClick={() => handleVerifyAiDraft(sol.id)}
                      icon={<ShieldCheck className="h-4 w-4 text-cyan-400" />}
                    >
                      Verify AI Draft (+10 rep)
                    </Button>
                  )}

                  {isAuthenticated && sol.authorType === 'AI_AGENT' && (
                    <Button
                      variant="ghost"
                      size="sm"
                      onClick={() => setReportTarget({ type: 'AI_GUARDRAIL', targetId: sol.id })}
                      icon={<Flag className="h-3.5 w-3.5 text-amber-400" />}
                    >
                      Flag AI
                    </Button>
                  )}

                  {isOwner && !sol.isAccepted && (
                    <Button
                      variant="secondary"
                      size="sm"
                      onClick={() => handleAccept(sol.id)}
                      icon={<CheckCircle2 className="h-4 w-4 text-emerald-400" />}
                    >
                      Accept Solution
                    </Button>
                  )}

                  {user?.id === sol.author.id && (
                    <Button
                      variant="ghost"
                      size="sm"
                      onClick={() => {
                        setEditingSol(sol);
                        setEditSolContent(sol.content);
                        setEditSolCode(sol.codeSnippet || '');
                      }}
                      icon={<Edit3 className="h-4 w-4" />}
                    />
                  )}

                  {(user?.id === sol.author.id || isAdmin) && (
                    <Button
                      variant="ghost"
                      size="sm"
                      onClick={() => handleDeleteSolution(sol.id)}
                      icon={<Trash2 className="h-4 w-4 text-rose-400" />}
                    />
                  )}
                </div>
              </div>

              <div className="whitespace-pre-wrap text-sm sm:text-base leading-relaxed text-slate-700 dark:text-slate-200">
                {sol.content}
              </div>

              {sol.codeSnippet && (
                <CodeBlock code={sol.codeSnippet} language={sol.programmingLanguage || 'code'} />
              )}

              {/* Solution Comments */}
              <div className="border-t border-slate-200/60 dark:border-slate-700/40 pt-3 space-y-2">
                {sol.comments.map((c) => (
                  <div key={c.id} className="text-xs flex items-start gap-2 bg-slate-100/70 dark:bg-navy-900/60 rounded-lg px-3 py-2">
                    <span className="font-semibold text-indigo-500 dark:text-indigo-300">{c.author.username}:</span>
                    <span className="flex-1 text-slate-700 dark:text-slate-300">{c.content}</span>
                  </div>
                ))}
                {isAuthenticated && (
                  <div className="flex gap-2">
                    <input
                      type="text"
                      value={solutionCommentDrafts[sol.id] || ''}
                      onChange={(e) =>
                        setSolutionCommentDrafts((prev) => ({ ...prev, [sol.id]: e.target.value }))
                      }
                      placeholder="Reply to this solution..."
                      className="flex-1 rounded-lg border border-slate-300 dark:border-slate-700/80 bg-white dark:bg-navy-900/80 px-3 py-1.5 text-xs"
                    />
                    <Button size="sm" variant="ghost" onClick={() => handleAddSolutionComment(sol.id)}>
                      Reply
                    </Button>
                  </div>
                )}
              </div>
            </Card>
          ))
        )}
      </div>

      {/* Submit New Solution */}
      {isAuthenticated ? (
        problem.status !== 'CLOSED' && (
          <Card className="space-y-4">
            <h3 className="text-lg font-bold">Propose Your Solution</h3>
            <form onSubmit={handleSubmitSolution} className="space-y-4">
              <TextArea
                label="Explanation"
                rows={4}
                value={solContent}
                onChange={(e) => setSolContent(e.target.value)}
                placeholder="Explain the root cause and how your fix resolves it..."
              />
              <div className="grid sm:grid-cols-3 gap-4">
                <div className="sm:col-span-2">
                  <TextArea
                    label="Code Solution (optional)"
                    rows={5}
                    className="font-mono text-xs sm:text-sm"
                    value={solCode}
                    onChange={(e) => setSolCode(e.target.value)}
                    placeholder="Paste working code..."
                  />
                </div>
                <Input
                  label="Language"
                  value={solLang}
                  onChange={(e) => setSolLang(e.target.value)}
                  placeholder="Java, TypeScript..."
                />
              </div>
              <div className="flex justify-end">
                <Button type="submit" loading={submittingSol} icon={<Send className="h-4 w-4" />}>
                  Submit Solution
                </Button>
              </div>
            </form>
          </Card>
        )
      ) : (
        <Card className="text-center py-6 space-y-3">
          <p className="text-sm text-slate-500 dark:text-slate-400">
            Sign in to submit a solution, vote, or join the live discussion room.
          </p>
          <Link to="/login">
            <Button size="sm">Sign In to Participate</Button>
          </Link>
        </Card>
      )}

      {/* Edit Solution Modal */}
      <Modal open={Boolean(editingSol)} onClose={() => setEditingSol(null)} title="Edit Solution" maxWidth="lg">
        <form onSubmit={handleSaveEditedSolution} className="space-y-4">
          <TextArea
            label="Explanation"
            rows={4}
            value={editSolContent}
            onChange={(e) => setEditSolContent(e.target.value)}
          />
          <TextArea
            label="Code Snippet"
            rows={5}
            className="font-mono text-xs"
            value={editSolCode}
            onChange={(e) => setEditSolCode(e.target.value)}
          />
          <div className="flex justify-end gap-2">
            <Button type="button" variant="outline" onClick={() => setEditingSol(null)}>
              Cancel
            </Button>
            <Button type="submit">Save Solution</Button>
          </div>
        </form>
      </Modal>

      {/* Report Modal */}
      <Modal open={Boolean(reportTarget)} onClose={() => setReportTarget(null)} title="Report Content">
        <form onSubmit={handleSubmitReport} className="space-y-4">
          <Input
            label="Reason"
            value={reportReason}
            onChange={(e) => setReportReason(e.target.value)}
            placeholder="Spam, abusive content, off-topic..."
            required
          />
          <TextArea
            label="Additional Details (optional)"
            rows={3}
            value={reportDetails}
            onChange={(e) => setReportDetails(e.target.value)}
          />
          <div className="flex justify-end gap-2">
            <Button type="button" variant="outline" onClick={() => setReportTarget(null)}>
              Cancel
            </Button>
            <Button type="submit" variant="danger">
              Submit Report
            </Button>
          </div>
        </form>
      </Modal>
        </div>

        {/* Right Sticky Live Collaboration Column (Same Tab) */}
        <div className="lg:col-span-5 xl:col-span-4 lg:sticky lg:top-24">
          <LiveChatPanel problemId={problem.id} />
        </div>
      </div>
    </div>
  );
}
