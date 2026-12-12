import React from 'react';
import { Link, useLocation, useNavigate } from 'react-router-dom';
import { useForm } from 'react-hook-form';
import { z } from 'zod';
import { zodResolver } from '@hookform/resolvers/zod';
import { ArrowRight, LogIn } from 'lucide-react';
import { SolveonLogo } from '@/components/ui/SolveonLogo';
import { useAuth } from '@/contexts/AuthContext';
import { useToast } from '@/contexts/ToastContext';
import { getErrorMessage } from '@/api/client';
import { Input } from '@/components/ui/Input';
import { Button } from '@/components/ui/Button';

const loginSchema = z.object({
  identifier: z.string().min(1, 'Username or email is required'),
  password: z.string().min(1, 'Password is required'),
});

type LoginFormValues = z.infer<typeof loginSchema>;

export function LoginPage() {
  const { login } = useAuth();
  const toast = useToast();
  const navigate = useNavigate();
  const location = useLocation();
  const from = (location.state as { from?: { pathname: string } })?.from?.pathname || '/dashboard';

  const {
    register,
    handleSubmit,
    setValue,
    formState: { errors, isSubmitting },
  } = useForm<LoginFormValues>({
    resolver: zodResolver(loginSchema),
  });

  const onSubmit = async (values: LoginFormValues) => {
    try {
      await login(values.identifier, values.password);
      toast.success('Welcome back to Solveon!');
      navigate(from, { replace: true });
    } catch (err) {
      toast.error(getErrorMessage(err, 'Invalid credentials'));
    }
  };

  const fillDemoUser = (username: string, password: string) => {
    setValue('identifier', username);
    setValue('password', password);
  };

  return (
    <div className="min-h-screen flex items-center justify-center bg-slate-50 dark:bg-navy-950 px-4 py-12 relative overflow-hidden">
      <div className="pointer-events-none fixed inset-0">
        <div className="absolute -top-32 left-1/4 h-96 w-96 rounded-full bg-blue-600/20 blur-[120px]" />
        <div className="absolute bottom-0 right-1/4 h-96 w-96 rounded-full bg-purple-600/20 blur-[120px]" />
      </div>

      <div className="relative z-10 w-full max-w-md space-y-6">
        <div className="text-center">
          <Link to="/" className="inline-flex items-center justify-center">
            <SolveonLogo size="lg" uppercase animated />
          </Link>
          <h1 className="mt-5 text-2xl font-bold text-slate-900 dark:text-white">Sign in to your workspace</h1>
          <p className="mt-1.5 text-sm text-slate-500 dark:text-slate-400">
            Connect Minds. Solve Problems. Grow Together.
          </p>
        </div>

        <div className="glass-card p-6 sm:p-8 space-y-5">
          <form onSubmit={handleSubmit(onSubmit)} className="space-y-4" noValidate>
            <Input
              label="Username or Email"
              placeholder="alex_dev or alex@solveon.dev"
              autoComplete="username"
              error={errors.identifier?.message}
              {...register('identifier')}
            />
            <Input
              label="Password"
              type="password"
              placeholder="••••••••"
              autoComplete="current-password"
              error={errors.password?.message}
              {...register('password')}
            />
            <Button type="submit" className="w-full" size="lg" loading={isSubmitting} icon={<LogIn className="h-4 w-4" />}>
              Sign In
            </Button>
          </form>

          {/* Local dev sample accounts */}
          <div className="rounded-xl border border-indigo-500/20 bg-indigo-500/5 p-3.5 space-y-2">
            <p className="text-xs font-semibold text-indigo-500 dark:text-indigo-300">
              Sample Development Accounts
            </p>
            <div className="flex flex-wrap gap-2">
              <button
                type="button"
                onClick={() => fillDemoUser('alex_dev', 'Solveon123!')}
                className="text-xs rounded-lg border border-indigo-500/30 px-2.5 py-1 hover:bg-indigo-500/10 text-slate-700 dark:text-slate-300 transition-colors"
              >
                Use Member (alex_dev)
              </button>
              <button
                type="button"
                onClick={() => fillDemoUser('admin', 'Admin123!')}
                className="text-xs rounded-lg border border-purple-500/30 px-2.5 py-1 hover:bg-purple-500/10 text-slate-700 dark:text-slate-300 transition-colors"
              >
                Use Admin (admin)
              </button>
            </div>
          </div>

          <p className="text-center text-sm text-slate-500 dark:text-slate-400">
            New to Solveon?{' '}
            <Link to="/register" className="font-semibold text-indigo-500 hover:text-indigo-400 inline-flex items-center gap-1">
              Create free account <ArrowRight className="h-3.5 w-3.5" />
            </Link>
          </p>
        </div>
      </div>
    </div>
  );
}
