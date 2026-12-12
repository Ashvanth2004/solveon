import React, { useEffect, useState } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import { useForm } from 'react-hook-form';
import { z } from 'zod';
import { zodResolver } from '@hookform/resolvers/zod';
import { Bot, ImagePlus, Send, Sparkles, Tag as TagIcon, X } from 'lucide-react';
import { problemApi } from '@/api/services';
import { getErrorMessage } from '@/api/client';
import {
  AttachmentDto,
  CategoryDto,
  ContextType,
  DomainDto,
  ProblemDifficulty,
  SimilarProblemDto,
} from '@/types';
import { useToast } from '@/contexts/ToastContext';
import { Card } from '@/components/ui/Card';
import { Badge, StatusBadge } from '@/components/ui/Badge';
import { Input, Select, TextArea } from '@/components/ui/Input';
import { Button } from '@/components/ui/Button';
import { LoadingSpinner } from '@/components/ui/States';

const problemSchema = z.object({
  title: z.string().min(5, 'Title must be at least 5 characters').max(200),
  description: z.string().min(20, 'Description must be at least 20 characters'),
  codeSnippet: z.string().optional(),
  programmingLanguage: z.string().max(60).optional(),
  contextType: z.enum(['CODE', 'FORMULA', 'DATA_TABLE', 'SCENARIO']),
  domainSlug: z.string().optional(),
  difficulty: z.enum(['EASY', 'MEDIUM', 'HARD', 'EXPERT']),
  categoryId: z.string().optional(),
  isUrgent: z.boolean(),
  triggerAiTriage: z.boolean(),
});

type ProblemFormValues = z.infer<typeof problemSchema>;

export function CreateProblemPage() {
  const { id } = useParams();
  const isEditing = Boolean(id);
  const navigate = useNavigate();
  const toast = useToast();

  const [categories, setCategories] = useState<CategoryDto[]>([]);
  const [domains, setDomains] = useState<DomainDto[]>([]);
  const [similarProblems, setSimilarProblems] = useState<SimilarProblemDto[]>([]);
  const [tags, setTags] = useState<string[]>([]);
  const [tagInput, setTagInput] = useState('');
  const [attachments, setAttachments] = useState<AttachmentDto[]>([]);
  const [uploading, setUploading] = useState(false);
  const [loadingExisting, setLoadingExisting] = useState(isEditing);

  const {
    register,
    handleSubmit,
    watch,
    reset,
    formState: { errors, isSubmitting },
  } = useForm<ProblemFormValues>({
    resolver: zodResolver(problemSchema),
    defaultValues: {
      difficulty: 'MEDIUM',
      contextType: 'CODE',
      domainSlug: 'tech',
      isUrgent: false,
      triggerAiTriage: true,
    },
  });

  const watchedTitle = watch('title');
  const watchedDomain = watch('domainSlug');

  useEffect(() => {
    problemApi.getCategories().then(setCategories).catch(() => {});
    problemApi.getDomains().then(setDomains).catch(() => {});

    if (id) {
      problemApi
        .getById(id)
        .then((p) => {
          reset({
            title: p.title,
            description: p.description,
            codeSnippet: p.codeSnippet || '',
            programmingLanguage: p.programmingLanguage || '',
            contextType: p.contextType || 'CODE',
            domainSlug: p.domain?.slug || 'tech',
            difficulty: p.difficulty,
            categoryId: p.category ? String(p.category.id) : '',
            isUrgent: p.isUrgent,
            triggerAiTriage: false,
          });
          setTags(p.tags || []);
          setAttachments(p.attachments || []);
        })
        .catch((err) => toast.error(getErrorMessage(err, 'Failed to load problem')))
        .finally(() => setLoadingExisting(false));
    }
  }, [id, reset]);

  // Live semantic duplicate & similar problem discovery as user types
  useEffect(() => {
    const q = (watchedTitle || '').trim();
    if (q.length < 4) {
      setSimilarProblems([]);
      return;
    }
    const timer = window.setTimeout(() => {
      problemApi
        .findSimilar(q, watchedDomain, 4)
        .then(setSimilarProblems)
        .catch(() => {});
    }, 350);
    return () => window.clearTimeout(timer);
  }, [watchedTitle, watchedDomain]);

  const addTag = () => {
    const clean = tagInput.trim().toLowerCase().replace(/^#/, '');
    if (!clean || tags.includes(clean) || tags.length >= 8) return;
    setTags((prev) => [...prev, clean]);
    setTagInput('');
  };

  const handleFileUpload = async (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    if (!file) return;
    setUploading(true);
    try {
      const uploaded = await problemApi.uploadAttachment(file);
      setAttachments((prev) => [...prev, uploaded]);
      toast.success('Screenshot attached');
    } catch (err) {
      toast.error(getErrorMessage(err, 'Failed to upload screenshot'));
    } finally {
      setUploading(false);
      e.target.value = '';
    }
  };

  const onSubmit = async (values: ProblemFormValues) => {
    try {
      if (isEditing && id) {
        const updated = await problemApi.update(id, {
          title: values.title,
          description: values.description,
          codeSnippet: values.codeSnippet,
          programmingLanguage: values.programmingLanguage,
          contextType: values.contextType as ContextType,
          domainSlug: values.domainSlug,
          difficulty: values.difficulty as ProblemDifficulty,
          categoryId: values.categoryId ? Number(values.categoryId) : undefined,
          tags,
          isUrgent: values.isUrgent,
        });
        toast.success('Problem updated!');
        navigate(`/problems/${updated.id}`);
      } else {
        const created = await problemApi.create({
          title: values.title,
          description: values.description,
          codeSnippet: values.codeSnippet,
          programmingLanguage: values.programmingLanguage,
          contextType: values.contextType as ContextType,
          domainSlug: values.domainSlug,
          difficulty: values.difficulty as ProblemDifficulty,
          categoryId: values.categoryId ? Number(values.categoryId) : undefined,
          tags,
          isUrgent: values.isUrgent,
          attachmentIds: attachments.map((a) => a.id),
          triggerAiTriage: values.triggerAiTriage,
        });
        toast.success(
          values.triggerAiTriage
            ? 'Problem published with instant Solveon AI draft!'
            : 'Problem published!'
        );
        navigate(`/problems/${created.id}`);
      }
    } catch (err) {
      toast.error(getErrorMessage(err, 'Failed to save problem'));
    }
  };

  if (loadingExisting) {
    return <LoadingSpinner label="Loading problem editor..." />;
  }

  return (
    <div className="max-w-6xl mx-auto space-y-6 animate-fade-in">
      <div>
        <h1 className="text-2xl sm:text-3xl font-bold tracking-tight">
          {isEditing ? 'Edit Problem' : 'Publish a Multi-Domain Problem'}
        </h1>
        <p className="mt-1 text-sm text-slate-500 dark:text-slate-400">
          Select your domain, attach adaptive context, and let Solveon AI Co-Pilot + community experts help.
        </p>
      </div>

      <div className="grid lg:grid-cols-12 gap-6 items-start">
        <Card className="lg:col-span-8">
          <form onSubmit={handleSubmit(onSubmit)} className="space-y-5" noValidate>
            <Input
              label="Problem Title"
              placeholder="e.g. Reducing B2B onboarding latency or Fixing Spring Boot N+1 queries"
              error={errors.title?.message}
              {...register('title')}
            />

            <div className="grid sm:grid-cols-2 gap-4">
              <Select label="Domain" {...register('domainSlug')}>
                {domains.length === 0 ? (
                  <option value="tech">Software &amp; IT</option>
                ) : (
                  domains.map((d) => (
                    <option key={d.slug} value={d.slug}>
                      {d.name}
                    </option>
                  ))
                )}
              </Select>

              <Select label="Adaptive Context Block" {...register('contextType')}>
                <option value="CODE">Code Snippet</option>
                <option value="FORMULA">Formula / Equation</option>
                <option value="DATA_TABLE">Data Table / Metrics</option>
                <option value="SCENARIO">Scenario / Workflow</option>
              </Select>
            </div>

            <div className="grid sm:grid-cols-3 gap-4">
              <Select label="Category (optional)" {...register('categoryId')}>
                <option value="">Select category</option>
                {categories.map((c) => (
                  <option key={c.id} value={c.id}>
                    {c.name}
                  </option>
                ))}
              </Select>

              <Select label="Difficulty" {...register('difficulty')} error={errors.difficulty?.message}>
                <option value="EASY">Easy</option>
                <option value="MEDIUM">Medium</option>
                <option value="HARD">Hard</option>
                <option value="EXPERT">Expert</option>
              </Select>

              <Input
                label="Language / Tool"
                placeholder="Java, Excel, CAD, SQL..."
                error={errors.programmingLanguage?.message}
                {...register('programmingLanguage')}
              />
            </div>

            <TextArea
              label="Detailed Description"
              rows={6}
              placeholder="Describe the goal, constraints, expected outcome, and what you have already tried..."
              error={errors.description?.message}
              {...register('description')}
            />

            <TextArea
              label="Context Block (Code, Formula, Table, or Scenario)"
              rows={5}
              className="font-mono text-xs sm:text-sm"
              placeholder="Paste reproducible code, formula, CSV/table, or operational breakdown..."
              error={errors.codeSnippet?.message}
              {...register('codeSnippet')}
            />

            {/* Tags Builder */}
            <div className="space-y-2">
              <label className="block text-sm font-medium text-slate-700 dark:text-slate-200">
                Tags (up to 8)
              </label>
              <div className="flex gap-2">
                <input
                  type="text"
                  value={tagInput}
                  onChange={(e) => setTagInput(e.target.value)}
                  onKeyDown={(e) => {
                    if (e.key === 'Enter') {
                      e.preventDefault();
                      addTag();
                    }
                  }}
                  placeholder="Add a tag (e.g. unit-economics) and press Enter"
                  className="flex-1 rounded-xl border border-slate-300 dark:border-slate-700/80 bg-white dark:bg-navy-900/80 px-3.5 py-2 text-sm focus:border-indigo-500 focus:outline-none"
                />
                <Button type="button" variant="secondary" onClick={addTag} icon={<TagIcon className="h-4 w-4" />}>
                  Add
                </Button>
              </div>
              {tags.length > 0 && (
                <div className="flex flex-wrap gap-2 pt-1">
                  {tags.map((t) => (
                    <span
                      key={t}
                      className="inline-flex items-center gap-1.5 rounded-full bg-indigo-500/10 border border-indigo-500/30 px-3 py-1 text-xs font-mono text-indigo-500 dark:text-indigo-300"
                    >
                      #{t}
                      <button
                        type="button"
                        onClick={() => setTags((prev) => prev.filter((item) => item !== t))}
                        className="hover:text-rose-400"
                      >
                        <X className="h-3 w-3" />
                      </button>
                    </span>
                  ))}
                </div>
              )}
            </div>

            {!isEditing && (
              <div className="space-y-2">
                <label className="block text-sm font-medium text-slate-700 dark:text-slate-200">
                  Attach Screenshots (PNG, JPG, WEBP — max 5 MB)
                </label>
                <label className="inline-flex cursor-pointer items-center gap-2 rounded-xl border border-dashed border-slate-300 dark:border-indigo-500/40 px-4 py-2.5 text-sm font-medium hover:bg-slate-100 dark:hover:bg-indigo-500/10 transition-colors">
                  <ImagePlus className="h-4 w-4 text-indigo-400" />
                  <span>{uploading ? 'Uploading...' : 'Choose Screenshot'}</span>
                  <input
                    type="file"
                    accept="image/png,image/jpeg,image/gif,image/webp"
                    className="hidden"
                    disabled={uploading}
                    onChange={handleFileUpload}
                  />
                </label>
                {attachments.length > 0 && (
                  <div className="grid grid-cols-2 sm:grid-cols-3 gap-3 pt-2">
                    {attachments.map((att) => (
                      <div key={att.id} className="relative rounded-xl overflow-hidden border border-slate-700/50">
                        <img src={att.url} alt={att.fileName} className="h-24 w-full object-cover" />
                        <button
                          type="button"
                          onClick={() => setAttachments((prev) => prev.filter((a) => a.id !== att.id))}
                          className="absolute top-1 right-1 rounded-full bg-black/70 p-1 text-white"
                        >
                          <X className="h-3 w-3" />
                        </button>
                      </div>
                    ))}
                  </div>
                )}
              </div>
            )}

            <div className="space-y-2.5">
              <label className="flex items-center gap-2.5 text-sm font-medium cursor-pointer">
                <input
                  type="checkbox"
                  className="h-4 w-4 rounded border-slate-400 text-indigo-600 focus:ring-indigo-500"
                  {...register('isUrgent')}
                />
                <span>Mark as Urgent (highlights for rapid community response)</span>
              </label>

              {!isEditing && (
                <label className="flex items-center gap-2.5 text-sm font-medium cursor-pointer">
                  <input
                    type="checkbox"
                    className="h-4 w-4 rounded border-slate-400 text-purple-600 focus:ring-purple-500"
                    {...register('triggerAiTriage')}
                  />
                  <span className="inline-flex items-center gap-1.5">
                    <Bot className="h-4 w-4 text-purple-400" />
                    Generate instant Solveon AI Co-Pilot triage &amp; draft solution
                  </span>
                </label>
              )}
            </div>

            <div className="flex justify-end gap-3 pt-2">
              <Button type="button" variant="outline" onClick={() => navigate(-1)}>
                Cancel
              </Button>
              <Button type="submit" loading={isSubmitting} icon={<Send className="h-4 w-4" />}>
                {isEditing ? 'Save Changes' : 'Publish Problem'}
              </Button>
            </div>
          </form>
        </Card>

        {/* Live Semantic Similar-Problem Finder Sidebar */}
        <Card className="lg:col-span-4 lg:sticky lg:top-24 space-y-4">
          <div className="flex items-center gap-2">
            <Sparkles className="h-4 w-4 text-purple-400" />
            <h2 className="text-sm font-bold">Semantic Similar-Problem Finder</h2>
          </div>
          <p className="text-xs text-slate-500 dark:text-slate-400">
            As you type your title, Solveon searches vector embeddings to surface solved or active problems in this domain.
          </p>

          {similarProblems.length === 0 ? (
            <div className="rounded-xl border border-dashed border-slate-300 dark:border-slate-700 p-4 text-xs text-slate-400 text-center">
              Start typing a problem title (4+ characters) to discover matching problems.
            </div>
          ) : (
            <div className="space-y-2.5">
              {similarProblems.map((sp) => (
                <Link
                  key={sp.id}
                  to={`/problems/${sp.id}`}
                  className="block rounded-xl border border-slate-200 dark:border-slate-700/60 p-3 hover:border-indigo-500/40 transition-colors space-y-1.5"
                >
                  <div className="flex items-center justify-between gap-2">
                    <StatusBadge status={sp.status} />
                    <Badge variant="purple">{Math.round(sp.similarityScore * 100)}% match</Badge>
                  </div>
                  <p className="text-xs font-semibold text-slate-900 dark:text-white line-clamp-2">
                    {sp.title}
                  </p>
                  <p className="text-[11px] text-slate-400">
                    {sp.domainLabel} • {sp.solutionCount} solutions
                  </p>
                </Link>
              ))}
            </div>
          )}
        </Card>
      </div>
    </div>
  );
}
