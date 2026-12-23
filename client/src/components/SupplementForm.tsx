import { useState, type FormEvent } from 'react';
import { FilePicker } from './FilePicker';
import { multipart, send } from '../api/RestClient';
import { EMPTY_SELF_FOUND, SelfFoundFields } from './SelfFoundFields';
import type { ApplicationResult, ProblemDetail, SupplementData } from '../api/types';

interface Props {
  applicationId: number;
  onSubmitted: (result: ApplicationResult) => void;
  onCancel: () => void;
}

export function SupplementForm({ applicationId, onSubmitted, onCancel }: Props) {
  const [note, setNote] = useState('');
  const [files, setFiles] = useState<File[]>([]);
  const [changing, setChanging] = useState(false);
  const [selfFound, setSelfFound] = useState(EMPTY_SELF_FOUND);
  const [error, displayError] = useState<ProblemDetail>();
  const [busy, setBusy] = useState(false);

  async function submit(event: FormEvent) {
    event.preventDefault();
    const data: SupplementData = { note: note.trim() || null, changes: changing ? selfFound : null };
    setBusy(true);
    try {
      onSubmitted(
        await send<ApplicationResult>(
          'POST',
          `/student/applications/${applicationId}/supplement`,
          multipart('data', data, files),
        ),
      );
    } catch (problem) {
      displayError(problem as ProblemDetail);
      setBusy(false);
    }
  }

  return (
    <form className="application narrow" onSubmit={submit}>
      <h2>Supplement</h2>
      <label>
        Note
        <textarea rows={3} value={note} onChange={(e) => setNote(e.target.value)} />
      </label>
      <FilePicker files={files} onChange={setFiles} />
      <label className="check">
        <input type="checkbox" checked={changing} onChange={(e) => setChanging(e.target.checked)} />
        Change organization
      </label>
      {changing && <SelfFoundFields value={selfFound} onChange={setSelfFound} />}
      {error && (
        <p className="error" role="alert">
          {error.detail}
        </p>
      )}
      <div className="actions">
        <button className="primary" disabled={busy}>
          Send
        </button>
        <button type="button" onClick={onCancel} disabled={busy}>
          Cancel
        </button>
      </div>
    </form>
  );
}
