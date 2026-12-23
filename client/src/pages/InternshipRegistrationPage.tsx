import { useEffect, useState } from 'react';
import type { ApplicationResult, NotificationView, ProblemDetail, RoundDetails } from '../api/types';
import { InternshipRegistrationBoundary } from '../boundary/InternshipRegistrationBoundary';
import { ApplicationForm } from '../components/ApplicationForm';
import { SupplementForm } from '../components/SupplementForm';

const TIME = new Intl.DateTimeFormat('en-GB', { dateStyle: 'medium', timeStyle: 'short' });

const STATUS_NAMES = {
  SUBMITTED: 'Submitted',
  UNDER_REVIEW: 'Under review',
  SUPPLEMENT_REQUIRED: 'Supplement required',
  NEEDS_ARRANGEMENT: 'Needs arrangement',
  PROCESSED: 'Processed',
};

export function InternshipRegistrationPage() {
  const [rounds, setRounds] = useState<RoundDetails[]>();
  const [round, setRound] = useState<RoundDetails>();
  const [error, displayError] = useState<ProblemDetail>();

  useEffect(() => {
    new InternshipRegistrationBoundary(displayError).listRounds((found) => {
      setRounds(found);
      setRound(found.find(isOpen) ?? found[0]);
    });
  }, []);

  return (
    <>
      {error && (
        <p className="error" role="alert">
          {error.detail}
        </p>
      )}
      {rounds?.length === 0 && <p>No internship rounds</p>}
      {round && (
        <>
          <nav className="rounds" aria-label="Internship rounds">
            {rounds?.map((item) => (
              <button key={item.roundId} aria-pressed={item === round} onClick={() => setRound(item)}>
                {item.roundName}
              </button>
            ))}
          </nav>
          <RoundView key={round.roundId} round={round} />
        </>
      )}
    </>
  );
}

function RoundView({ round }: { round: RoundDetails }) {
  const [notifications, setNotifications] = useState<NotificationView[]>([]);
  const [supplementFor, setSupplementFor] = useState<number>();
  const [result, displayResult] = useState<ApplicationResult>();
  const [error, displayError] = useState<ProblemDetail>();

  useEffect(() => {
    new InternshipRegistrationBoundary(displayError).listNotifications(round.roundId, setNotifications);
  }, [round]);

  return (
    <>
      <section className="round">
        <p>{round.planContent}</p>
        <dl>
          {round.registrationDeadline && (
            <div>
              <dt>Deadline</dt>
              <dd>{formatTime(round.registrationDeadline)}</dd>
            </div>
          )}
          <div>
            <dt>Preferences</dt>
            <dd>{round.maxPreferences === null ? 'No limit' : `Up to ${round.maxPreferences}`}</dd>
          </div>
        </dl>
      </section>

      {error && (
        <p className="error" role="alert">
          {error.detail}
        </p>
      )}
      {result && (
        <section className="success" role="status">
          <h2>Application received</h2>
          <p>
            {result.applicationCode}: <strong>{STATUS_NAMES[result.status]}</strong>
          </p>
        </section>
      )}

      {notifications.length > 0 && !result && (
        <section>
          <h2>Notifications</h2>
          <ul className="list">
            {notifications.map((notification) => (
              <li key={notification.notificationId}>
                <div>
                  <h3>{notification.title}</h3>
                  <p>{notification.content}</p>
                  <p className="hint">{formatTime(notification.publishedAt)}</p>
                </div>
                {notification.applicationId !== null && supplementFor === undefined && (
                  <button onClick={() => setSupplementFor(notification.applicationId!)}>Send supplement</button>
                )}
              </li>
            ))}
          </ul>
        </section>
      )}

      {!result &&
        (supplementFor !== undefined ? (
          <SupplementForm
            applicationId={supplementFor}
            onSubmitted={displayResult}
            onCancel={() => setSupplementFor(undefined)}
          />
        ) : (
          <ApplicationForm round={round} open={isOpen(round)} onSubmitted={displayResult} />
        ))}
    </>
  );
}

function formatTime(instant: string) {
  return TIME.format(new Date(instant));
}

function isOpen(round: RoundDetails) {
  return round.registrationDeadline !== null && new Date(round.registrationDeadline) > new Date();
}
