import React, { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { useForm } from 'react-hook-form';
import { z } from 'zod';
import { zodResolver } from '@hookform/resolvers/zod';
import { Save } from 'lucide-react';
import { useAuth } from '@/contexts/AuthContext';
import { useToast } from '@/contexts/ToastContext';
import { userApi } from '@/api/services';
import { getErrorMessage } from '@/api/client';
import { Card } from '@/components/ui/Card';
import { Input, TextArea } from '@/components/ui/Input';
import { Button } from '@/components/ui/Button';

const editProfileSchema = z.object({
  fullName: z.string().max(120).optional(),
  bio: z.string().max(2000).optional(),
  avatarUrl: z.string().max(500).optional(),
  skillsCsv: z.string().max(500).optional(),
});

type EditProfileValues = z.infer<typeof editProfileSchema>;

export function EditProfilePage() {
  const { user, setUser } = useAuth();
  const toast = useToast();
  const navigate = useNavigate();

  const {
    register,
    handleSubmit,
    formState: { errors, isSubmitting },
  } = useForm<EditProfileValues>({
    resolver: zodResolver(editProfileSchema),
    defaultValues: {
      fullName: user?.fullName || '',
      bio: user?.bio || '',
      avatarUrl: user?.avatarUrl || '',
      skillsCsv: user?.skills?.join(', ') || '',
    },
  });

  const onSubmit = async (values: EditProfileValues) => {
    try {
      const skills = (values.skillsCsv || '')
        .split(',')
        .map((s) => s.trim())
        .filter(Boolean);
      const updated = await userApi.updateProfile({
        fullName: values.fullName,
        bio: values.bio,
        avatarUrl: values.avatarUrl,
        skills,
      });
      setUser(updated);
      toast.success('Profile updated');
      navigate(`/profile/${updated.username}`);
    } catch (err) {
      toast.error(getErrorMessage(err, 'Failed to update profile'));
    }
  };

  return (
    <div className="max-w-2xl mx-auto space-y-6 animate-fade-in">
      <div>
        <h1 className="text-2xl sm:text-3xl font-bold tracking-tight">Edit Profile</h1>
        <p className="mt-1 text-sm text-slate-500 dark:text-slate-400">
          Showcase your technical strengths and expertise to the community.
        </p>
      </div>

      <Card>
        <form onSubmit={handleSubmit(onSubmit)} className="space-y-4">
          <Input
            label="Full Name"
            placeholder="Alex Rivera"
            error={errors.fullName?.message}
            {...register('fullName')}
          />
          <Input
            label="Avatar Image URL (optional)"
            placeholder="https://..."
            error={errors.avatarUrl?.message}
            {...register('avatarUrl')}
          />
          <Input
            label="Skills (comma separated)"
            placeholder="Java, Spring Boot, React, PostgreSQL"
            error={errors.skillsCsv?.message}
            {...register('skillsCsv')}
          />
          <TextArea
            label="Biography"
            rows={4}
            placeholder="Tell the community what you build and enjoy solving..."
            error={errors.bio?.message}
            {...register('bio')}
          />

          <div className="flex justify-end gap-3 pt-2">
            <Button type="button" variant="outline" onClick={() => navigate(-1)}>
              Cancel
            </Button>
            <Button type="submit" loading={isSubmitting} icon={<Save className="h-4 w-4" />}>
              Save Profile
            </Button>
          </div>
        </form>
      </Card>
    </div>
  );
}
