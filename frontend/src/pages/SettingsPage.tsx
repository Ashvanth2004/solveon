import React, { useEffect, useState } from 'react';
import { Bell, Bot, Lock, Palette, Save } from 'lucide-react';
import { useAuth } from '@/contexts/AuthContext';
import { useTheme } from '@/contexts/ThemeContext';
import { useToast } from '@/contexts/ToastContext';
import { problemApi, userApi } from '@/api/services';
import { getErrorMessage } from '@/api/client';
import { DomainDto } from '@/types';
import { Card } from '@/components/ui/Card';
import { Input, Select } from '@/components/ui/Input';
import { Button } from '@/components/ui/Button';

export function SettingsPage() {
  const { user, setUser } = useAuth();
  const { theme, setTheme } = useTheme();
  const toast = useToast();

  const [domains, setDomains] = useState<DomainDto[]>([]);
  const [primaryDomainSlug, setPrimaryDomainSlug] = useState(user?.primaryDomainSlug ?? 'tech');
  const [aiAutoTriage, setAiAutoTriage] = useState(user?.aiAutoTriage ?? true);
  const [notifySolutions, setNotifySolutions] = useState(user?.notifySolutions ?? true);
  const [notifyComments, setNotifyComments] = useState(user?.notifyComments ?? true);
  const [notifyMessages, setNotifyMessages] = useState(user?.notifyMessages ?? true);
  const [notifyUpvotes, setNotifyUpvotes] = useState(user?.notifyUpvotes ?? true);
  const [savingPrefs, setSavingPrefs] = useState(false);

  const [currentPassword, setCurrentPassword] = useState('');
  const [newPassword, setNewPassword] = useState('');
  const [savingPass, setSavingPass] = useState(false);

  useEffect(() => {
    problemApi.getDomains().then(setDomains).catch(() => {});
  }, []);

  const handleSavePrefs = async (e: React.FormEvent) => {
    e.preventDefault();
    setSavingPrefs(true);
    try {
      const updated = await userApi.updateSettings({
        themePreference: theme,
        notifySolutions,
        notifyComments,
        notifyMessages,
        notifyUpvotes,
        primaryDomainSlug,
        aiAutoTriage,
      });
      setUser(updated);
      toast.success('Preferences saved');
    } catch (err) {
      toast.error(getErrorMessage(err, 'Failed to save preferences'));
    } finally {
      setSavingPrefs(false);
    }
  };

  const handleChangePassword = async (e: React.FormEvent) => {
    e.preventDefault();
    if (newPassword.length < 8) {
      toast.warning('New password must be at least 8 characters');
      return;
    }
    setSavingPass(true);
    try {
      await userApi.changePassword({ currentPassword, newPassword });
      setCurrentPassword('');
      setNewPassword('');
      toast.success('Password updated successfully');
    } catch (err) {
      toast.error(getErrorMessage(err, 'Unable to change password'));
    } finally {
      setSavingPass(false);
    }
  };

  return (
    <div className="max-w-3xl mx-auto space-y-6 animate-fade-in">
      <div>
        <h1 className="text-2xl sm:text-3xl font-bold tracking-tight">Account &amp; AI Preferences</h1>
        <p className="mt-1 text-sm text-slate-500 dark:text-slate-400">
          Configure your primary domain, Solveon AI Co-Pilot defaults, notifications, and security.
        </p>
      </div>

      {/* Appearance, AI & Notification Settings */}
      <Card>
        <form onSubmit={handleSavePrefs} className="space-y-6">
          <div className="space-y-3">
            <h2 className="text-base font-bold flex items-center gap-2">
              <Palette className="h-4 w-4 text-indigo-400" />
              Appearance
            </h2>
            <div className="flex gap-3">
              <Button
                type="button"
                variant={theme === 'dark' ? 'primary' : 'outline'}
                size="sm"
                onClick={() => setTheme('dark')}
              >
                Dark Navy Mode
              </Button>
              <Button
                type="button"
                variant={theme === 'light' ? 'primary' : 'outline'}
                size="sm"
                onClick={() => setTheme('light')}
              >
                Light Mode
              </Button>
            </div>
          </div>

          <div className="space-y-3 border-t border-slate-200/70 dark:border-slate-700/50 pt-5">
            <h2 className="text-base font-bold flex items-center gap-2">
              <Bot className="h-4 w-4 text-purple-400" />
              Multi-Domain &amp; AI Co-Pilot
            </h2>
            <div className="grid sm:grid-cols-2 gap-4 items-end">
              <Select
                label="Primary Domain"
                value={primaryDomainSlug}
                onChange={(e) => setPrimaryDomainSlug(e.target.value)}
              >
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
              <label className="flex items-center gap-2.5 rounded-xl border border-slate-200 dark:border-slate-700/60 px-3.5 py-2.5 text-sm cursor-pointer">
                <input
                  type="checkbox"
                  checked={aiAutoTriage}
                  onChange={(e) => setAiAutoTriage(e.target.checked)}
                  className="h-4 w-4 rounded text-purple-600"
                />
                <span>Auto-run AI Co-Pilot triage on new problems</span>
              </label>
            </div>
          </div>

          <div className="space-y-3 border-t border-slate-200/70 dark:border-slate-700/50 pt-5">
            <h2 className="text-base font-bold flex items-center gap-2">
              <Bell className="h-4 w-4 text-indigo-400" />
              Notification Preferences
            </h2>
            <div className="grid sm:grid-cols-2 gap-3 text-sm">
              {[
                { label: 'New, AI-drafted & accepted solutions', checked: notifySolutions, set: setNotifySolutions },
                { label: 'Comments & replies', checked: notifyComments, set: setNotifyComments },
                { label: 'Live room messages & @solveon mentions', checked: notifyMessages, set: setNotifyMessages },
                { label: 'Solution upvotes', checked: notifyUpvotes, set: setNotifyUpvotes },
              ].map((item) => (
                <label
                  key={item.label}
                  className="flex items-center gap-2.5 rounded-xl border border-slate-200 dark:border-slate-700/60 px-3.5 py-2.5 cursor-pointer"
                >
                  <input
                    type="checkbox"
                    checked={item.checked}
                    onChange={(e) => item.set(e.target.checked)}
                    className="h-4 w-4 rounded text-indigo-600"
                  />
                  <span>{item.label}</span>
                </label>
              ))}
            </div>
          </div>

          <div className="flex justify-end">
            <Button type="submit" loading={savingPrefs} icon={<Save className="h-4 w-4" />}>
              Save Preferences
            </Button>
          </div>
        </form>
      </Card>

      {/* Password Security */}
      <Card>
        <form onSubmit={handleChangePassword} className="space-y-4">
          <h2 className="text-base font-bold flex items-center gap-2">
            <Lock className="h-4 w-4 text-purple-400" />
            Change Password
          </h2>
          <div className="grid sm:grid-cols-2 gap-4">
            <Input
              label="Current Password"
              type="password"
              value={currentPassword}
              onChange={(e) => setCurrentPassword(e.target.value)}
              required
            />
            <Input
              label="New Password (min 8 chars)"
              type="password"
              value={newPassword}
              onChange={(e) => setNewPassword(e.target.value)}
              required
            />
          </div>
          <div className="flex justify-end">
            <Button type="submit" variant="secondary" loading={savingPass}>
              Update Password
            </Button>
          </div>
        </form>
      </Card>
    </div>
  );
}
