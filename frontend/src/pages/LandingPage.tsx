import React from 'react';
import { Link } from 'react-router-dom';
import {
  ArrowRight,
  Award,
  CheckCircle2,
  Code2,
  Compass,
  MessageSquareCode,
  Moon,
  ShieldCheck,
  Sun,
  Terminal,
  Trophy,
  Users,
  Zap,
} from 'lucide-react';
import { SolveonLogo } from '@/components/ui/SolveonLogo';
import { useTheme } from '@/contexts/ThemeContext';
import { Button } from '@/components/ui/Button';
import { Badge } from '@/components/ui/Badge';

export function LandingPage() {
  const { theme, toggleTheme } = useTheme();

  const features = [
    {
      icon: <Code2 className="h-6 w-6 text-blue-400" />,
      title: 'Structured Technical Problems',
      description:
        'Publish reproducible problems with syntax-formatted code snippets, difficulty tiers, language tags, urgency flags, and screenshot attachments.',
    },
    {
      icon: <MessageSquareCode className="h-6 w-6 text-indigo-400" />,
      title: 'Real-Time STOMP Discussion Rooms',
      description:
        'Collaborate live inside dedicated problem rooms powered by Spring WebSocket & STOMP with online presence, typing indicators, and persisted chat history.',
    },
    {
      icon: <CheckCircle2 className="h-6 w-6 text-emerald-400" />,
      title: 'Peer Solutions & Acceptance',
      description:
        'Submit multiple approaches, upvote the clearest fixes, and let problem authors mark the accepted solution—automatically transitioning status to SOLVED.',
    },
    {
      icon: <Trophy className="h-6 w-6 text-purple-400" />,
      title: 'Verified Reputation & Leaderboards',
      description:
        'Earn +20 points per accepted solution, +2 per upvote, and +5 when your problem is resolved—tracked with idempotent ledger transactions.',
    },
    {
      icon: <ShieldCheck className="h-6 w-6 text-cyan-400" />,
      title: 'Zero-Investment Open Stack',
      description:
        'Built 100% on free, open-source technology: React, Vite, Tailwind, Spring Boot 3, PostgreSQL, Flyway, and JWT/BCrypt security.',
    },
    {
      icon: <Users className="h-6 w-6 text-amber-400" />,
      title: 'Skill-Matched Discovery',
      description:
        'Filter problems by programming language, category, status, and tags to connect with builders who share your engineering domain.',
    },
  ];

  const steps = [
    {
      num: '01',
      title: 'Frame the Challenge',
      desc: 'Post your blocker with code context, stack tags, and urgency level.',
    },
    {
      num: '02',
      title: 'Collaborate Live',
      desc: 'Jump into the real-time problem room with peers to debug together.',
    },
    {
      num: '03',
      title: 'Accept & Grow',
      desc: 'Upvote winning solutions, accept the fix, and climb the weekly leaderboard.',
    },
  ];

  return (
    <div className="min-h-screen bg-slate-50 dark:bg-navy-950 text-slate-900 dark:text-slate-100 relative overflow-hidden">
      {/* Ambient gradient glow */}
      <div className="pointer-events-none fixed inset-0 overflow-hidden">
        <div className="absolute -top-40 -left-40 h-96 w-96 rounded-full bg-blue-600/20 blur-[120px]" />
        <div className="absolute top-1/4 -right-32 h-[28rem] w-[28rem] rounded-full bg-purple-600/20 blur-[140px]" />
        <div className="absolute bottom-0 left-1/3 h-80 w-80 rounded-full bg-indigo-500/10 blur-[120px]" />
      </div>

      {/* Top Navigation */}
      <header className="sticky top-0 z-40 border-b border-slate-200/70 dark:border-indigo-500/15 bg-white/80 dark:bg-navy-950/80 backdrop-blur-xl">
        <div className="mx-auto flex max-w-7xl items-center justify-between px-4 sm:px-6 lg:px-8 h-16">
          <Link to="/" className="flex items-center group" aria-label="SOLVEON">
            <SolveonLogo size="md" uppercase />
          </Link>

          <nav className="hidden md:flex items-center gap-7 text-sm font-medium text-slate-600 dark:text-slate-300">
            <Link to="/explore" className="hover:text-indigo-500 transition-colors">
              Explore Problems
            </Link>
            <Link to="/leaderboard" className="hover:text-indigo-500 transition-colors">
              Leaderboard
            </Link>
            <a href="#features" className="hover:text-indigo-500 transition-colors">
              Platform
            </a>
            <a href="#workflow" className="hover:text-indigo-500 transition-colors">
              How It Works
            </a>
          </nav>

          <div className="flex items-center gap-2.5">
            <button
              onClick={toggleTheme}
              className="rounded-xl p-2 text-slate-600 hover:bg-slate-200/70 dark:text-slate-300 dark:hover:bg-white/10 transition-colors"
              aria-label="Toggle color theme"
            >
              {theme === 'dark' ? <Sun className="h-5 w-5 text-amber-400" /> : <Moon className="h-5 w-5" />}
            </button>
            <Link to="/login">
              <Button variant="ghost" size="sm">
                Sign in
              </Button>
            </Link>
            <Link to="/register">
              <Button size="sm" icon={<ArrowRight className="h-4 w-4" />}>
                Join Free
              </Button>
            </Link>
          </div>
        </div>
      </header>

      {/* Hero Section */}
      <main className="relative z-10">
        <section className="mx-auto max-w-7xl px-4 sm:px-6 lg:px-8 pt-16 pb-20 lg:pt-24 lg:pb-28">
          <div className="grid lg:grid-cols-12 gap-12 items-center">
            <div className="lg:col-span-7 space-y-6">
              <div className="inline-flex items-center gap-2 rounded-full border border-indigo-500/30 bg-indigo-500/10 px-3.5 py-1.5 text-xs font-semibold text-indigo-600 dark:text-indigo-300">
                <Zap className="h-3.5 w-3.5 text-indigo-400" />
                Multi-Domain AI + Human Problem-Solving Platform
              </div>

              <h1 className="text-4xl sm:text-5xl lg:text-6xl font-extrabold tracking-tight leading-[1.08]">
                Any Domain. Any Problem.{' '}
                <span className="gradient-text">Solved Together</span>{' '}
                with AI &amp; Human Minds.
              </h1>

              <p className="text-base sm:text-lg text-slate-600 dark:text-slate-300 max-w-2xl leading-relaxed">
                Solveon unites instant domain-aware AI Co-Pilot triage, semantic discovery, and real-time human collaboration rooms across Software &amp; IT, Business, Engineering, Finance, Science, Design, and Everyday DIY.
              </p>

              <div className="flex flex-wrap items-center gap-3.5 pt-2">
                <Link to="/register">
                  <Button size="lg" icon={<ArrowRight className="h-5 w-5" />}>
                    Start Solving Free
                  </Button>
                </Link>
                <Link to="/explore">
                  <Button variant="outline" size="lg" icon={<Compass className="h-5 w-5" />}>
                    Explore Open Problems
                  </Button>
                </Link>
              </div>

              <div className="flex flex-wrap items-center gap-6 pt-4 text-xs sm:text-sm text-slate-500 dark:text-slate-400">
                <span className="inline-flex items-center gap-1.5">
                  <CheckCircle2 className="h-4 w-4 text-emerald-400" />
                  100% Free & Open-Source Stack
                </span>
                <span className="inline-flex items-center gap-1.5">
                  <CheckCircle2 className="h-4 w-4 text-indigo-400" />
                  Live WebSocket War Rooms
                </span>
                <span className="inline-flex items-center gap-1.5">
                  <CheckCircle2 className="h-4 w-4 text-purple-400" />
                  PostgreSQL + JWT Secured
                </span>
              </div>
            </div>

            {/* Interactive UI Preview Mockup */}
            <div className="lg:col-span-5">
              <div className="glass-card p-5 sm:p-6 shadow-glow space-y-4">
                <div className="flex items-center justify-between border-b border-slate-200/80 dark:border-slate-700/60 pb-3">
                  <div className="flex items-center gap-2">
                    <span className="h-2.5 w-2.5 rounded-full bg-emerald-400 animate-pulse" />
                    <span className="text-xs font-semibold uppercase tracking-wider text-slate-500 dark:text-slate-400">
                      Live Discussion Room #42
                    </span>
                  </div>
                  <Badge variant="emerald">SOLVED</Badge>
                </div>

                <div>
                  <div className="flex items-center gap-2 mb-1.5">
                    <Badge variant="indigo">Java 21</Badge>
                    <Badge variant="amber">Hard</Badge>
                    <Badge variant="rose">Urgent</Badge>
                  </div>
                  <h3 className="font-bold text-slate-900 dark:text-white text-base">
                    Preventing N+1 Queries in Spring Data JPA Entity Graphs
                  </h3>
                </div>

                <div className="rounded-xl bg-slate-950 p-3.5 text-xs font-mono text-slate-200 border border-slate-800">
                  <div className="flex items-center gap-1.5 text-indigo-400 mb-1.5">
                    <Terminal className="h-3.5 w-3.5" />
                    <span>Solution.java</span>
                  </div>
                  <p className="text-emerald-300">@EntityGraph(attributePaths = &#123;&quot;author&quot;, &quot;tags&quot;&#125;)</p>
                  <p className="text-slate-300">Page&lt;Problem&gt; findAllWithDetails(Pageable pageable);</p>
                </div>

                <div className="space-y-2.5 pt-1">
                  <div className="flex items-start gap-2.5 text-xs">
                    <div className="h-7 w-7 rounded-full bg-gradient-to-br from-blue-500 to-indigo-600 flex items-center justify-center text-white font-bold shrink-0">
                      AK
                    </div>
                    <div className="rounded-xl bg-slate-100 dark:bg-navy-900/90 px-3 py-2 flex-1">
                      <span className="font-semibold text-indigo-500 dark:text-indigo-300">alex_dev</span>{' '}
                      <span className="text-slate-600 dark:text-slate-300">
                        Switched to @EntityGraph + batch fetch size 25 — query count dropped from 31 to 2!
                      </span>
                    </div>
                  </div>
                  <div className="flex items-center justify-between text-xs text-slate-500 dark:text-slate-400 pt-1">
                    <span className="inline-flex items-center gap-1 text-emerald-400 font-medium">
                      <Award className="h-3.5 w-3.5" /> +20 Reputation Awarded
                    </span>
                    <span>3 engineers online</span>
                  </div>
                </div>
              </div>
            </div>
          </div>
        </section>

        {/* Multi-Domain Ecosystem Section */}
        <section className="mx-auto max-w-7xl px-4 sm:px-6 lg:px-8 py-12 border-t border-slate-200/70 dark:border-slate-800/70">
          <div className="flex flex-col sm:flex-row sm:items-end justify-between gap-4 mb-8">
            <div>
              <Badge variant="cyan" className="mb-2">7 Supported Domains</Badge>
              <h2 className="text-2xl sm:text-3xl font-bold tracking-tight">
                One workspace for every discipline
              </h2>
            </div>
            <Link to="/explore" className="text-sm font-semibold text-indigo-500 hover:text-indigo-400">
              Browse all domains →
            </Link>
          </div>
          <div className="grid grid-cols-2 sm:grid-cols-4 lg:grid-cols-7 gap-3">
            {[
              { slug: 'tech', label: 'Tech', desc: 'Software & IT' },
              { slug: 'business', label: 'Business', desc: 'Ops & Strategy' },
              { slug: 'engineering', label: 'Engineering', desc: 'Hardware & IoT' },
              { slug: 'finance', label: 'Finance', desc: 'Models & Risk' },
              { slug: 'science', label: 'Science', desc: 'Research & Math' },
              { slug: 'design', label: 'Design', desc: 'UX & Product' },
              { slug: 'general', label: 'General', desc: 'DIY & Workflows' },
            ].map((d) => (
              <Link
                key={d.slug}
                to={`/explore?domain=${d.slug}`}
                className="glass-card p-4 text-center hover:border-indigo-500/40 hover:-translate-y-0.5 transition-all"
              >
                <p className="font-bold text-sm text-slate-900 dark:text-white">{d.label}</p>
                <p className="text-[11px] text-slate-500 dark:text-slate-400 mt-0.5">{d.desc}</p>
              </Link>
            ))}
          </div>
        </section>

        {/* Features Section */}
        <section id="features" className="mx-auto max-w-7xl px-4 sm:px-6 lg:px-8 py-16 border-t border-slate-200/70 dark:border-slate-800/70">
          <div className="text-center max-w-2xl mx-auto mb-12">
            <Badge variant="purple" className="mb-3">Platform Capabilities</Badge>
            <h2 className="text-3xl sm:text-4xl font-bold tracking-tight">
              Engineered for deep technical collaboration
            </h2>
            <p className="mt-3 text-slate-600 dark:text-slate-400">
              Every module is backed by a normalized PostgreSQL schema, Spring Security RBAC, and real-time WebSocket channels.
            </p>
          </div>

          <div className="grid sm:grid-cols-2 lg:grid-cols-3 gap-6">
            {features.map((f) => (
              <div key={f.title} className="glass-card p-6 hover:border-indigo-500/40 transition-all duration-200">
                <div className="mb-4 inline-flex h-12 w-12 items-center justify-center rounded-xl bg-slate-100 dark:bg-navy-900 border border-slate-200 dark:border-indigo-500/20">
                  {f.icon}
                </div>
                <h3 className="text-lg font-semibold text-slate-900 dark:text-white">{f.title}</h3>
                <p className="mt-2 text-sm text-slate-600 dark:text-slate-400 leading-relaxed">
                  {f.description}
                </p>
              </div>
            ))}
          </div>
        </section>

        {/* Workflow Section */}
        <section id="workflow" className="mx-auto max-w-7xl px-4 sm:px-6 lg:px-8 py-16">
          <div className="glass-card p-8 sm:p-10">
            <div className="grid md:grid-cols-3 gap-8">
              {steps.map((s) => (
                <div key={s.num} className="space-y-2">
                  <span className="text-xs font-mono font-bold text-indigo-500 dark:text-indigo-400">
                    STEP {s.num}
                  </span>
                  <h3 className="text-xl font-bold text-slate-900 dark:text-white">{s.title}</h3>
                  <p className="text-sm text-slate-600 dark:text-slate-400">{s.desc}</p>
                </div>
              ))}
            </div>
          </div>
        </section>
      </main>

      {/* Footer */}
      <footer className="relative z-10 border-t border-slate-200/70 dark:border-slate-800/70 py-8 mt-8">
        <div className="mx-auto max-w-7xl px-4 sm:px-6 lg:px-8 flex flex-col sm:flex-row items-center justify-between gap-4 text-xs sm:text-sm text-slate-500 dark:text-slate-400">
          <div className="flex items-center gap-2.5">
            <SolveonLogo size="sm" />
            <span>— Any Domain. Any Problem. Solved Together with AI &amp; Human Minds.</span>
          </div>
          <div className="flex items-center gap-5">
            <Link to="/explore" className="hover:text-indigo-400">Explore</Link>
            <Link to="/leaderboard" className="hover:text-indigo-400">Leaderboard</Link>
            <Link to="/login" className="hover:text-indigo-400">Login</Link>
            <Link to="/register" className="hover:text-indigo-400">Register</Link>
          </div>
        </div>
      </footer>
    </div>
  );
}
