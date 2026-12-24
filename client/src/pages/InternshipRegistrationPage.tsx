import { useEffect, useState } from 'react';
import type { ApplicationDetails, NotificationView, ProblemDetail, RoundDetails } from '../api/types';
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
  const [supplementing, setSupplementing] = useState(false);
  // Null when the student has not registered, undefined while loading.
  const [application, setApplication] = useState<ApplicationDetails | null>();
  const [error, displayError] = useState<ProblemDetail>();

  const boundary = new InternshipRegistrationBoundary(displayError);
  const loadApplication = () => boundary.loadApplication(round.roundId, setApplication);

  useEffect(() => {
    loadApplication();
    boundary.listNotifications(round.roundId, setNotifications);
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
      {application && (
        <section className="status" role="status">
          <h2>Your application</h2>
          <dl>
            <div>
              <dt>Status</dt>
              <dd>{STATUS_NAMES[application.status]}</dd>
            </div>
            <div>
              <dt>Code</dt>
              <dd>{application.applicationCode}</dd>
            </div>
            <div>
              <dt>Submitted</dt>
              <dd>{formatTime(application.submittedAt)}</dd>
            </div>
          </dl>
          {application.selfFound ? (
            <p>
              <strong>{application.selfFound.position}</strong>
              <br />
              {application.selfFound.orgName}
              <br />
              {application.selfFound.address}
              <br />
              {application.selfFound.contact}
            </p>
          ) : (
            <ol className="ranking">
              {application.preferences.map((preference) => (
                <li key={preference.preferenceId}>
                  <span>
                    <strong>{preference.title}</strong>
                    <br />
                    {preference.hostOrgName}
                  </span>
                </li>
              ))}
            </ol>
          )}
          {application.note && (
            <div>
              <h3>Note</h3>
              <p>{application.note}</p>
            </div>
          )}
          {application.attachments.length > 0 && (
            <div>
              <h3>Files</h3>
              <ul>
                {application.attachments.map((attachment) => (
                  <li key={attachment.attachmentId}>{attachment.originalFilename}</li>
                ))}
              </ul>
            </div>
          )}
        </section>
      )}

      {notifications.length > 0 && (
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
                {application?.status === 'SUPPLEMENT_REQUIRED' &&
                  notification.applicationId === application.applicationId &&
                  !supplementing && <button onClick={() => setSupplementing(true)}>Send supplement</button>}
              </li>
            ))}
          </ul>
        </section>
      )}

      {application && supplementing && (
        <SupplementForm
          applicationId={application.applicationId}
          onSubmitted={() => {
            loadApplication();
            setSupplementing(false);
          }}
          onCancel={() => setSupplementing(false)}
        />
      )}
      {application === null && <ApplicationForm round={round} open={isOpen(round)} onSubmitted={loadApplication} />}
    </>
  );
}

function formatTime(instant: string) {
  return TIME.format(new Date(instant));
}

function isOpen(round: RoundDetails) {
  return round.registrationDeadline !== null && new Date(round.registrationDeadline) > new Date();
}
