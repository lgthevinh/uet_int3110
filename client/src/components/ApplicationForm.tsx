import { useEffect, useState, type FormEvent } from 'react';
import { FilePicker } from './FilePicker';
import { multipart, send } from '../api/RestClient';
import { EMPTY_SELF_FOUND, SelfFoundFields } from './SelfFoundFields';
import type {
  ApplicationPreview,
  ApplicationResult,
  ApplicationSelection,
  PositionSummary,
  ProblemDetail,
  RoundDetails,
} from '../api/types';

interface Props {
  round: RoundDetails;
  open: boolean;
  onSubmitted: (result: ApplicationResult) => void;
}

export function ApplicationForm({ round, open, onSubmitted }: Props) {
  const [mode, setMode] = useState<ApplicationSelection['mode']>('PREFERENCE');
  const [positions, setPositions] = useState<PositionSummary[]>();
  const [criteria, setCriteria] = useState('');
  const [chosen, setChosen] = useState<PositionSummary[]>([]);
  const [selfFound, setSelfFound] = useState(EMPTY_SELF_FOUND);
  const [note, setNote] = useState('');
  const [files, setFiles] = useState<File[]>([]);
  const [preview, setPreview] = useState<ApplicationPreview>();
  const [error, displayError] = useState<ProblemDetail>();
  const [busy, setBusy] = useState(false);

  const searchPositions = () =>
    send<PositionSummary[]>(
      'GET',
      `/student/rounds/${round.roundId}/positions?criteria=${encodeURIComponent(criteria.trim())}`,
    ).then(setPositions, displayError);

  useEffect(() => {
    searchPositions();
  }, []);

  const full = round.maxPreferences !== null && chosen.length >= round.maxPreferences;

  function moveUp(index: number) {
    setChosen(chosen.with(index - 1, chosen[index]).with(index, chosen[index - 1]));
  }

  async function run(action: () => Promise<void>) {
    setBusy(true);
    displayError(undefined);
    try {
      await action();
    } catch (problem) {
      displayError(problem as ProblemDetail);
    }
    setBusy(false);
  }

  function review(event: FormEvent) {
    event.preventDefault();
    const selection: ApplicationSelection = {
      roundId: round.roundId,
      mode,
      positionIds: mode === 'PREFERENCE' ? chosen.map((position) => position.positionId) : [],
      selfFound: mode === 'SELF_FOUND' ? selfFound : null,
      note: note.trim() || null,
    };
    run(async () =>
      setPreview(
        await send<ApplicationPreview>('POST', `/student/rounds/${round.roundId}/applications/preview`, selection),
      ),
    );
  }

  function submit() {
    run(async () =>
      onSubmitted(
        await send<ApplicationResult>(
          'POST',
          '/student/applications',
          multipart('application', preview!.selection, files),
        ),
      ),
    );
  }

  const problems = (
    <>
      {error && (
        <p className="error" role="alert">
          {error.detail}
        </p>
      )}
      {preview && !preview.valid && (
        <p className="error" role="alert">
          {preview.issues.join('. ')}
        </p>
      )}
    </>
  );

  if (preview?.valid) {
    return (
      <section className="narrow">
        <h2>Review</h2>
        {mode === 'PREFERENCE' ? (
          <ol className="ranking">
            {chosen.map((position) => (
              <li key={position.positionId}>
                <span>
                  <strong>{position.title}</strong>
                  <br />
                  {position.hostOrgName}
                </span>
              </li>
            ))}
          </ol>
        ) : (
          <p>
            <strong>{selfFound.position}</strong>
            <br />
            {selfFound.orgName}
            <br />
            {selfFound.address}
            <br />
            {selfFound.contact}
          </p>
        )}
        {preview.selection.note && <p>{preview.selection.note}</p>}
        {files.length > 0 && <p>{files.map((file) => file.name).join(', ')}</p>}
        {problems}
        <div className="actions">
          <button className="primary" onClick={submit} disabled={busy}>
            Submit
          </button>
          <button
            onClick={() => {
              setPreview(undefined);
              displayError(undefined);
            }}
            disabled={busy}
          >
            Back
          </button>
        </div>
      </section>
    );
  }

  return (
    <div className="columns">
      <section>
        <h2>Positions</h2>
        <form
          className="search"
          role="search"
          onSubmit={(e) => {
            e.preventDefault();
            searchPositions();
          }}
        >
          <input
            type="search"
            aria-label="Search positions"
            placeholder="Title, field or organization"
            value={criteria}
            onChange={(e) => setCriteria(e.target.value)}
          />
          <button>Search</button>
        </form>
        {positions?.length === 0 && <p>No positions found</p>}
        <ul className="list">
          {positions?.map((position) => (
            <li key={position.positionId}>
              <div>
                <h3>{position.title}</h3>
                <p>
                  <strong>{position.hostOrgName}</strong>, {position.workLocation}
                </p>
                <p>{position.jobDescription}</p>
                {position.requirements && <p>{position.requirements}</p>}
                <p className="hint">
                  {position.remainingCapacity !== null && `${position.remainingCapacity} places left, `}
                  {position.contactDetail}
                </p>
              </div>
              {open &&
                mode === 'PREFERENCE' &&
                (chosen.some((item) => item.positionId === position.positionId) ? (
                  <span className="chosen">Chosen</span>
                ) : (
                  <button
                    onClick={() => setChosen([...chosen, position])}
                    disabled={full}
                    aria-label={`Choose ${position.title}, ${position.hostOrgName}`}
                  >
                    Choose
                  </button>
                ))}
            </li>
          ))}
        </ul>
      </section>

      {open ? (
        <form className="application" onSubmit={review}>
          <h2>Your application</h2>
          {round.allowSelfFound && (
            <fieldset className="modes" aria-label="Registration mode">
              <label>
                <input
                  type="radio"
                  name="mode"
                  checked={mode === 'PREFERENCE'}
                  onChange={() => setMode('PREFERENCE')}
                />
                Preferences
              </label>
              <label>
                <input
                  type="radio"
                  name="mode"
                  checked={mode === 'SELF_FOUND'}
                  onChange={() => setMode('SELF_FOUND')}
                />
                Self-found
              </label>
            </fieldset>
          )}
          {mode === 'SELF_FOUND' ? (
            <SelfFoundFields value={selfFound} onChange={setSelfFound} />
          ) : chosen.length === 0 ? (
            <p className="empty">No positions chosen</p>
          ) : (
            <ol className="ranking">
              {chosen.map((position, index) => (
                <li key={position.positionId}>
                  <span>
                    <strong>{position.title}</strong>
                    <br />
                    {position.hostOrgName}
                  </span>
                  <button
                    type="button"
                    onClick={() => moveUp(index)}
                    disabled={index === 0}
                    aria-label={`Move ${position.title} up`}
                  >
                    Up
                  </button>
                  <button
                    type="button"
                    onClick={() => setChosen(chosen.toSpliced(index, 1))}
                    aria-label={`Remove ${position.title}`}
                  >
                    Remove
                  </button>
                </li>
              ))}
            </ol>
          )}
          <label>
            Note
            <textarea rows={3} value={note} onChange={(e) => setNote(e.target.value)} />
          </label>
          <FilePicker files={files} onChange={setFiles} />
          {problems}
          <button className="primary" disabled={busy || (mode === 'PREFERENCE' && chosen.length === 0)}>
            Review
          </button>
        </form>
      ) : (
        <section className="application">
          <h2>Registration closed</h2>
        </section>
      )}
    </div>
  );
}
