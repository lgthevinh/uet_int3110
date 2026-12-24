import { useEffect, useState, type FormEvent } from 'react';
import { FilePicker } from './FilePicker';
import { InternshipRegistrationBoundary } from '../boundary/InternshipRegistrationBoundary';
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
  const boundary = new InternshipRegistrationBoundary(displayError);

  const searchPositions = () => boundary.searchPositions(round.roundId, criteria.trim(), setPositions);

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
    await action();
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
    run(() => boundary.prepareApplication(selection, setPreview));
  }

  function submit() {
    run(() => boundary.submitApplication(preview!.selection, files, onSubmitted));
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
        <h2>Xem lại hồ sơ</h2>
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
            Nộp hồ sơ
          </button>
          <button
            onClick={() => {
              setPreview(undefined);
              displayError(undefined);
            }}
            disabled={busy}
          >
            Quay lại
          </button>
        </div>
      </section>
    );
  }

  return (
    <div className="columns">
      <section>
        <h2>Vị trí thực tập</h2>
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
            aria-label="Tìm vị trí thực tập"
            placeholder="Tên vị trí, lĩnh vực hoặc đơn vị"
            value={criteria}
            onChange={(e) => setCriteria(e.target.value)}
          />
          <button>Tìm</button>
        </form>
        {positions?.length === 0 && <p>Không tìm thấy vị trí</p>}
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
                  {position.remainingCapacity !== null && `Còn ${position.remainingCapacity} chỗ, `}
                  {position.contactDetail}
                </p>
              </div>
              {open &&
                mode === 'PREFERENCE' &&
                (chosen.some((item) => item.positionId === position.positionId) ? (
                  <span className="chosen">Đã chọn</span>
                ) : (
                  <button
                    onClick={() => setChosen([...chosen, position])}
                    disabled={full}
                    aria-label={`Chọn ${position.title}, ${position.hostOrgName}`}
                  >
                    Chọn
                  </button>
                ))}
            </li>
          ))}
        </ul>
      </section>

      {open ? (
        <form className="application" onSubmit={review}>
          <h2>Hồ sơ đăng ký</h2>
          {round.allowSelfFound && (
            <fieldset className="modes" aria-label="Hình thức đăng ký">
              <label>
                <input
                  type="radio"
                  name="mode"
                  checked={mode === 'PREFERENCE'}
                  onChange={() => setMode('PREFERENCE')}
                />
                Chọn nguyện vọng
              </label>
              <label>
                <input
                  type="radio"
                  name="mode"
                  checked={mode === 'SELF_FOUND'}
                  onChange={() => setMode('SELF_FOUND')}
                />
                Tự liên hệ
              </label>
            </fieldset>
          )}
          {mode === 'SELF_FOUND' ? (
            <SelfFoundFields value={selfFound} onChange={setSelfFound} />
          ) : chosen.length === 0 ? (
            <p className="empty">Chưa chọn vị trí nào</p>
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
                    aria-label={`Đưa ${position.title} lên`}
                  >
                    Lên
                  </button>
                  <button
                    type="button"
                    onClick={() => setChosen(chosen.toSpliced(index, 1))}
                    aria-label={`Xóa ${position.title}`}
                  >
                    Xóa
                  </button>
                </li>
              ))}
            </ol>
          )}
          <label>
            Ghi chú
            <textarea rows={3} value={note} onChange={(e) => setNote(e.target.value)} />
          </label>
          <FilePicker
            label={mode === 'SELF_FOUND' ? 'Minh chứng từ đơn vị' : 'Tài liệu kèm theo (không bắt buộc)'}
            files={files}
            onChange={setFiles}
          />
          {problems}
          <button className="primary" disabled={busy || (mode === 'SELF_FOUND' ? files : chosen).length === 0}>
            Xem lại
          </button>
        </form>
      ) : (
        <section className="application">
          <h2>Đã hết hạn đăng ký</h2>
        </section>
      )}
    </div>
  );
}
