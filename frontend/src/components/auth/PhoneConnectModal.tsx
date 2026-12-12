import React, { useEffect, useState } from 'react';
import { CheckCircle2, Copy, Download, ExternalLink, FileSpreadsheet, Phone, RefreshCw } from 'lucide-react';
import { GoogleSheetStatusDto, phoneAuthApi } from '@/api/services';
import { getErrorMessage } from '@/api/client';
import { useAuth } from '@/contexts/AuthContext';
import { useToast } from '@/contexts/ToastContext';
import { Modal } from '@/components/ui/Modal';
import { Input } from '@/components/ui/Input';
import { Button } from '@/components/ui/Button';
import { Badge } from '@/components/ui/Badge';

const APPS_SCRIPT_SNIPPET = `function doPost(e) {
  var sheet = SpreadsheetApp.getActiveSpreadsheet().getActiveSheet();
  if (sheet.getLastRow() === 0) {
    sheet.appendRow(["PhoneNumber", "DisplayName", "Username", "Timestamp", "Source"]);
  }
  var data = JSON.parse(e.postData.contents);
  sheet.appendRow([data.phoneNumber, data.displayName, data.username, data.timestamp, data.source]);
  return ContentService.createTextOutput(JSON.stringify({ ok: true })).setMimeType(ContentService.MimeType.JSON);
}`;

export function PhoneConnectModal({ open, onClose }: { open: boolean; onClose: () => void }) {
  const { phoneNumber, loginWithPhone } = useAuth();
  const toast = useToast();

  const [phoneInput, setPhoneInput] = useState(phoneNumber || '');
  const [nameInput, setNameInput] = useState('');
  const [webhookUrl, setWebhookUrl] = useState('');
  const [spreadsheetUrl, setSpreadsheetUrl] = useState('');
  const [status, setStatus] = useState<GoogleSheetStatusDto | null>(null);
  const [savingPhone, setSavingPhone] = useState(false);
  const [savingSheet, setSavingSheet] = useState(false);
  const [copiedScript, setCopiedScript] = useState(false);

  const loadStatus = () => {
    phoneAuthApi
      .getStatus()
      .then((s) => {
        setStatus(s);
        setWebhookUrl(s.webhookUrl || '');
        setSpreadsheetUrl(s.spreadsheetUrl || '');
      })
      .catch(() => {});
  };

  useEffect(() => {
    if (open) {
      loadStatus();
    }
  }, [open]);

  const handlePhoneSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!phoneInput.trim()) return;
    setSavingPhone(true);
    try {
      const res = await loginWithPhone(phoneInput.trim(), nameInput.trim() || undefined);
      toast.success(`Phone ${res.phoneNumber} connected! ${res.sheetSyncStatus}`);
      loadStatus();
    } catch (err) {
      toast.error(getErrorMessage(err, 'Invalid phone number'));
    } finally {
      setSavingPhone(false);
    }
  };

  const handleSaveSheetConfig = async (e: React.FormEvent) => {
    e.preventDefault();
    setSavingSheet(true);
    try {
      const updated = await phoneAuthApi.updateConfig(webhookUrl, spreadsheetUrl);
      setStatus(updated);
      toast.success('Google Sheet connection saved & pending numbers synced!');
    } catch (err) {
      toast.error(getErrorMessage(err, 'Failed to save Google Sheet config'));
    } finally {
      setSavingSheet(false);
    }
  };

  const copyScript = async () => {
    try {
      await navigator.clipboard.writeText(APPS_SCRIPT_SNIPPET);
      setCopiedScript(true);
      setTimeout(() => setCopiedScript(false), 1800);
    } catch {
      // ignore
    }
  };

  return (
    <Modal open={open} onClose={onClose} title="Phone Login & Google Sheet Sync" maxWidth="lg">
      <div className="space-y-5 max-h-[75vh] overflow-y-auto pr-1">
        {/* Quick Phone Entry */}
        <form onSubmit={handlePhoneSubmit} className="glass-panel p-4 space-y-3">
          <div className="flex items-center justify-between">
            <h4 className="text-sm font-bold flex items-center gap-2">
              <Phone className="h-4 w-4 text-emerald-400" />
              Enter Phone Number (No Password Needed)
            </h4>
            {phoneNumber && <Badge variant="emerald">Active: {phoneNumber}</Badge>}
          </div>
          <div className="grid sm:grid-cols-2 gap-3">
            <Input
              placeholder="+91 98765 43210 or +1 555 0199"
              value={phoneInput}
              onChange={(e) => setPhoneInput(e.target.value)}
              required
            />
            <Input
              placeholder="Your Name (optional)"
              value={nameInput}
              onChange={(e) => setNameInput(e.target.value)}
            />
          </div>
          <div className="flex justify-end">
            <Button type="submit" size="sm" loading={savingPhone}>
              Connect Phone &amp; Sync
            </Button>
          </div>
        </form>

        {/* Google Sheet Connector */}
        <form onSubmit={handleSaveSheetConfig} className="glass-panel p-4 space-y-3">
          <div className="flex flex-wrap items-center justify-between gap-2">
            <h4 className="text-sm font-bold flex items-center gap-2">
              <FileSpreadsheet className="h-4 w-4 text-emerald-400" />
              Google Sheet Connection
            </h4>
            <Badge variant={status?.configured ? 'emerald' : 'amber'}>
              {status?.configured ? 'Connected to Google Sheet' : 'Local DB + CSV Ready'}
            </Badge>
          </div>

          <Input
            label="Google Apps Script Web App URL (pushes new phone entries automatically)"
            placeholder="https://script.google.com/macros/s/.../exec"
            value={webhookUrl}
            onChange={(e) => setWebhookUrl(e.target.value)}
          />
          <Input
            label="Your Google Sheet URL (optional quick link)"
            placeholder="https://docs.google.com/spreadsheets/d/..."
            value={spreadsheetUrl}
            onChange={(e) => setSpreadsheetUrl(e.target.value)}
          />

          <div className="flex flex-wrap items-center justify-between gap-2 pt-1">
            <div className="flex items-center gap-2">
              <a
                href={phoneAuthApi.exportCsvUrl}
                className="inline-flex items-center gap-1.5 rounded-lg border border-slate-300 dark:border-white/10 px-3 py-1.5 text-xs font-medium hover:bg-white/5"
              >
                <Download className="h-3.5 w-3.5" /> Export CSV for Sheets
              </a>
              {spreadsheetUrl && (
                <a
                  href={spreadsheetUrl}
                  target="_blank"
                  rel="noreferrer"
                  className="inline-flex items-center gap-1 text-xs text-indigo-400 hover:underline"
                >
                  Open Sheet <ExternalLink className="h-3 w-3" />
                </a>
              )}
            </div>
            <Button type="submit" size="sm" loading={savingSheet} icon={<RefreshCw className="h-3.5 w-3.5" />}>
              Save &amp; Sync Rows
            </Button>
          </div>

          <details className="text-xs text-slate-400 pt-1">
            <summary className="cursor-pointer font-semibold text-indigo-400">
              How to connect any Google Sheet in your Google account (30 seconds)
            </summary>
            <ol className="mt-2 space-y-1 list-decimal list-inside">
              <li>Open Google Sheets in your Google account → <strong>Extensions → Apps Script</strong>.</li>
              <li>Paste the script below, click <strong>Deploy → New deployment → Web app</strong> (Anyone can access), and paste the `/exec` URL above.</li>
            </ol>
            <div className="mt-2 relative rounded-lg bg-black/60 p-2.5 font-mono text-[10px] text-slate-200 overflow-x-auto">
              <button
                type="button"
                onClick={copyScript}
                className="absolute top-2 right-2 inline-flex items-center gap-1 rounded bg-white/10 px-2 py-0.5 text-[10px]"
              >
                {copiedScript ? <CheckCircle2 className="h-3 w-3 text-emerald-400" /> : <Copy className="h-3 w-3" />}
                {copiedScript ? 'Copied' : 'Copy'}
              </button>
              <pre>{APPS_SCRIPT_SNIPPET}</pre>
            </div>
          </details>
        </form>

        {/* Recent Phone Entries */}
        {status && status.recentNumbers.length > 0 && (
          <div className="space-y-2">
            <h4 className="text-xs font-semibold uppercase tracking-wider text-slate-400">
              Connected Phone Numbers ({status.recentNumbers.length})
            </h4>
            <div className="divide-y divide-slate-200/60 dark:divide-white/[0.06] rounded-xl border border-slate-200 dark:border-white/[0.08] px-3">
              {status.recentNumbers.map((entry) => (
                <div key={entry.id} className="py-2 flex items-center justify-between text-xs">
                  <div>
                    <span className="font-mono font-semibold text-slate-900 dark:text-white">
                      {entry.phoneNumber}
                    </span>
                    {entry.displayName && (
                      <span className="ml-2 text-slate-400">({entry.displayName})</span>
                    )}
                  </div>
                  <Badge variant={entry.syncedToSheet ? 'emerald' : 'default'}>
                    {entry.syncedToSheet ? 'Synced to Sheet' : 'Saved Locally'}
                  </Badge>
                </div>
              ))}
            </div>
          </div>
        )}
      </div>
    </Modal>
  );
}
