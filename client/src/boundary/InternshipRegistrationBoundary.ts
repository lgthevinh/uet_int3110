import { multipart, send } from '../api/RestClient';
import type {
  ApplicationDetails,
  ApplicationPreview,
  ApplicationResult,
  ApplicationSelection,
  NotificationView,
  PositionSummary,
  ProblemDetail,
  RoundDetails,
  SupplementData,
} from '../api/types';

type Display<T> = (data: T) => void;

/** Boundary of the internship registration use case. */
export class InternshipRegistrationBoundary {
  constructor(private displayError: Display<ProblemDetail>) {}

  listRounds(displayResult: Display<RoundDetails[]>) {
    return send<RoundDetails[]>('GET', '/student/rounds').then(displayResult, this.displayError);
  }

  searchPositions(roundId: number, criteria: string, displayResult: Display<PositionSummary[]>) {
    const query = encodeURIComponent(criteria);
    return send<PositionSummary[]>('GET', `/student/rounds/${roundId}/positions?criteria=${query}`).then(
      displayResult,
      this.displayError,
    );
  }

  prepareApplication(selection: ApplicationSelection, displayResult: Display<ApplicationPreview>) {
    return send<ApplicationPreview>(
      'POST',
      `/student/rounds/${selection.roundId}/applications/preview`,
      selection,
    ).then(displayResult, this.displayError);
  }

  submitApplication(application: ApplicationSelection, files: File[], displayResult: Display<ApplicationResult>) {
    return send<ApplicationResult>('POST', '/student/applications', multipart('application', application, files)).then(
      displayResult,
      this.displayError,
    );
  }

  loadApplication(roundId: number, displayResult: Display<ApplicationDetails | null>) {
    return send<ApplicationDetails | null>('GET', `/student/rounds/${roundId}/application`).then(
      displayResult,
      this.displayError,
    );
  }

  submitSupplement(
    applicationId: number,
    data: SupplementData,
    files: File[],
    displayResult: Display<ApplicationResult>,
  ) {
    return send<ApplicationResult>(
      'POST',
      `/student/applications/${applicationId}/supplement`,
      multipart('data', data, files),
    ).then(displayResult, this.displayError);
  }

  listNotifications(roundId: number, displayResult: Display<NotificationView[]>) {
    return send<NotificationView[]>('GET', `/student/rounds/${roundId}/notifications`).then(
      displayResult,
      this.displayError,
    );
  }
}
