import React from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { useForm } from 'react-hook-form';
import { z } from 'zod';
import { zodResolver } from '@hookform/resolvers/zod';
import { UserPlus } from 'lucide-react';
import { SolveonLogo } from '@/components/ui/SolveonLogo';
import { useAuth } from '@/contexts/AuthContext';
import { useToast } from '@/contexts/ToastContext';
import { getErrorMessage } from '@/api/client';
import { Input } from '@/components/ui/Input';
import { Button } from '@/components/ui/Button';

const registerSchema = z
  .object({
    username: z
      .string()
      .min(3, 'Username must be at least 3 characters')
      .max(30, 'Username must be under 30 characters')
      .regex(/^[a-zA-Z0-9_.-]+$/, 'Only letters, numbers, _, ., and - are allowed'),
    email: z.string().email('Please enter a valid email address'),
    fullName: z.string().max(120, 'Name must be under 120 characters').optional(),
    skills: z.string().max(500).optional(),
    password: z.string().min(8, 'Password must be at least 8 characters'),
    confirmPassword: z.string().min(1, 'Please confirm your password'),
  })
  .refine((data) => data.password === data.confirmPassword, {
    message: 'Passwords do not match',
    path: ['confirmPassword'],
  });

type RegisterFormValues = z.infer<typeof registerSchema>;

export function RegisterPage() {
  const { register: registerUser } = useAuth();
  const toast = useToast();
  const navigate = useNavigate();

  const {
    register,
    handleSubmit,
    formState: { errors, isSubmitting },
  } = useForm<RegisterFormValues>({
    resolver: zodResolver(registerSchema),
  });

  const onSubmit = async (values: RegisterFormValues) => {
    try {
      await registerUser({
        username: values.username,
        email: values.email,
        password: values.password,
        fullName: values.fullName,
        skills: values.skills,
      });
      toast.success('Account created! Welcome to Solveon.');
      navigate('/dashboard', { replace: true });
    } catch (err) {
      toast.error(getErrorMessage(err, 'Registration failed'));
    }
  };

  return (
    <div className="min-h-screen flex items-center justify-center bg-slate-50 dark:bg-navy-950 px-4 py-12 relative overflow-hidden">
      <div className="pointer-events-none fixed inset-0">
        <div className="absolute -top-32 right-1/4 h-96 w-96 rounded-full bg-indigo-600/20 blur-[120px]" />
        <div className="absolute bottom-0 left-1/4 h-96 w-96 rounded-full bg-blue-600/20 blur-[120px]" />
      </div>

      <div className="relative z-10 w-full max-w-lg space-y-6">
        <div className="text-center">
          <Link to="/" className="inline-flex items-center justify-center">
            <SolveonLogo size="lg" uppercase animated />
          </Link>
          <h1 className="mt-5 text-2xl font-bold text-slate-900 dark:text-white">Create your Solveon account</h1>
          <p className="mt-1.5 text-sm text-slate-500 dark:text-slate-400">
            Join builders solving technical challenges together in real time.
          </p>
        </div>

        <div className="glass-card p-6 sm:p-8 space-y-5">
          <form onSubmit={handleSubmit(onSubmit)} className="space-y-4" noValidate>
            <div className="grid sm:grid-cols-2 gap-4">
              <Input
                label="Username"
                placeholder="jane_coder"
                autoComplete="username"
                error={errors.username?.message}
                {...register('username')}
              />
              <Input
                label="Full Name"
                placeholder="Jane Doe"
                error={errors.fullName?.message}
                {...register('fullName')}
              />
            </div>

            <Input
              label="Email Address"
              type="email"
              placeholder="jane@example.com"
              autoComplete="email"
              error={errors.email?.message}
              {...register('email')}
            />

            <Input
              label="Skills (comma separated)"
              placeholder="Java, Spring Boot, React, PostgreSQL"
              hint="Helps match you with relevant community problems"
              error={errors.skills?.message}
              {...register('skills')}
            />

            <div className="grid sm:grid-cols-2 gap-4">
              <Input
                label="Password"
                type="password"
                placeholder="Min. 8 characters"
                autoComplete="new-password"
                error={errors.password?.message}
                {...register('password')}
              />
              <Input
                label="Confirm Password"
                type="password"
                placeholder="Repeat password"
                autoComplete="new-password"
                error={errors.confirmPassword?.message}
                {...register('confirmPassword')}
              />
            </div>

            <Button type="submit" className="w-full" size="lg" loading={isSubmitting} icon={<UserPlus className="h-4 w-4" />}>
              Create Free Account
            </Button>
          </form>

          <p className="text-center text-sm text-slate-500 dark:text-slate-400">
            Already have an account?{' '}
            <Link to="/login" className="font-semibold text-indigo-500 hover:text-indigo-400">
              Sign in
            </Link>
          </p>
        </div>
      </div>
    </div>
  );
}
