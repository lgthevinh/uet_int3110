export interface ProblemDetail {
  status: number;
  detail: string;
}

export interface Account {
  accountId: number;
  username: string;
  role: 'STUDENT' | 'ACADEMIC_SUPERVISOR' | 'INTERNSHIP_COORDINATOR';
}

export interface RoundDetails {
  roundId: number;
  roundName: string;
  planContent: string;
  registrationDeadline: string | null;
  maxPreferences: number | null;
  allowSelfFound: boolean;
}

export interface PositionSummary {
  positionId: number;
  hostOrgId: number;
  title: string;
  hostOrgName: string;
  jobDescription: string | null;
  requirements: string | null;
  workLocation: string | null;
  contactDetail: string | null;
  remainingCapacity: number | null;
}

export interface SelfFoundData {
  orgName: string;
  position: string;
  address: string;
  contact: string;
}

export interface ApplicationSelection {
  roundId: number;
  mode: 'PREFERENCE' | 'SELF_FOUND';
  positionIds: number[];
  selfFound: SelfFoundData | null;
  note: string | null;
}

export interface ApplicationPreview {
  selection: ApplicationSelection;
  valid: boolean;
  issues: string[];
}

export interface SupplementData {
  note: string | null;
  changes: SelfFoundData | null;
}

export interface ApplicationResult {
  applicationId: number;
  applicationCode: string;
  recordId: number;
  status: 'SUBMITTED' | 'UNDER_REVIEW' | 'SUPPLEMENT_REQUIRED' | 'NEEDS_ARRANGEMENT' | 'PROCESSED';
  submittedAt: string;
}

export interface ApplicationDetails {
  applicationId: number;
  applicationCode: string;
  status: ApplicationResult['status'];
  submittedAt: string;
  registrationMode: ApplicationSelection['mode'];
  selfFound: SelfFoundData | null;
  note: string | null;
  preferences: PreferenceView[];
  attachments: AttachmentView[];
}

export interface PreferenceView {
  preferenceId: number;
  positionId: number;
  hostOrgName: string;
  title: string;
  priorityOrder: number;
  status: 'PENDING' | 'SENT_TO_COMPANY' | 'ACCEPTED' | 'REJECTED' | 'WITHDRAWN';
}

export interface AttachmentView {
  attachmentId: number;
  originalFilename: string;
  mimeType: string;
  fileSize: number;
}

export interface NotificationView {
  notificationId: number;
  title: string;
  content: string;
  publishedAt: string;
  read: boolean;
  applicationId: number | null;
}
