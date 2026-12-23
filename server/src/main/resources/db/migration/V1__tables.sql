-- Users

CREATE TABLE account (
    id            BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    username      VARCHAR(64)  NOT NULL UNIQUE,
    password_hash VARCHAR(72)  NOT NULL,
    email         VARCHAR(128) NOT NULL UNIQUE,
    role          VARCHAR(32)  NOT NULL CHECK (role IN ('STUDENT', 'ACADEMIC_SUPERVISOR', 'INTERNSHIP_COORDINATOR')),
    status        VARCHAR(24)  NOT NULL CHECK (status IN ('ACTIVE', 'LOCKED', 'INACTIVE')),
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at    TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE TABLE student (
    id           BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    account_id   BIGINT       NOT NULL UNIQUE REFERENCES account,
    student_code VARCHAR(20)  NOT NULL UNIQUE,
    full_name    VARCHAR(120) NOT NULL,
    cohort       VARCHAR(24),
    major        VARCHAR(100),
    phone        VARCHAR(20),
    created_at   TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at   TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE TABLE academic_supervisor (
    id              BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    account_id      BIGINT       NOT NULL UNIQUE REFERENCES account,
    supervisor_code VARCHAR(24)  NOT NULL UNIQUE,
    full_name       VARCHAR(120) NOT NULL,
    department      VARCHAR(120),
    academic_title  VARCHAR(64),
    phone           VARCHAR(20),
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at      TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE TABLE internship_coordinator (
    id               BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    account_id       BIGINT       NOT NULL UNIQUE REFERENCES account,
    coordinator_code VARCHAR(24)  NOT NULL UNIQUE,
    full_name        VARCHAR(120) NOT NULL,
    office_unit      VARCHAR(120),
    phone            VARCHAR(20),
    created_at       TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at       TIMESTAMPTZ  NOT NULL DEFAULT now()
);

-- Rounds, plans, host organizations and positions

CREATE TABLE internship_round (
    id               BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    round_code       VARCHAR(32)  NOT NULL UNIQUE,
    round_name       VARCHAR(160) NOT NULL,
    course_code      VARCHAR(20)  NOT NULL,
    academic_year    VARCHAR(20)  NOT NULL,
    semester         VARCHAR(32)  NOT NULL,
    start_date       DATE         NOT NULL,
    end_date         DATE         NOT NULL,
    max_preferences  INTEGER CHECK (max_preferences >= 1),
    target_cohorts   VARCHAR(200),
    allow_self_found BOOLEAN      NOT NULL,
    result_published BOOLEAN      NOT NULL DEFAULT FALSE,
    status           VARCHAR(24)  NOT NULL
        CHECK (status IN ('DRAFT', 'PUBLISHED', 'REGISTRATION_OPEN', 'IN_PROGRESS', 'GRADING', 'CLOSED')),
    created_by       BIGINT REFERENCES internship_coordinator,
    created_at       TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at       TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CHECK (end_date >= start_date)
);

CREATE TABLE internship_plan (
    id                    BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    round_id              BIGINT       NOT NULL REFERENCES internship_round ON DELETE CASCADE,
    plan_code             VARCHAR(32)  NOT NULL UNIQUE,
    title                 VARCHAR(200) NOT NULL,
    content               TEXT         NOT NULL,
    min_duration_weeks    INTEGER CHECK (min_duration_weeks > 0),
    registration_open_at  TIMESTAMPTZ  NOT NULL,
    registration_deadline TIMESTAMPTZ  NOT NULL,
    supplement_deadline   TIMESTAMPTZ,
    report_deadline       TIMESTAMPTZ  NOT NULL,
    grading_deadline      TIMESTAMPTZ  NOT NULL,
    is_published          BOOLEAN      NOT NULL DEFAULT FALSE,
    published_at          TIMESTAMPTZ,
    created_at            TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at            TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CHECK (registration_open_at <= registration_deadline
        AND registration_deadline <= report_deadline
        AND report_deadline <= grading_deadline),
    CHECK (supplement_deadline >= registration_deadline),
    CHECK (NOT is_published OR published_at IS NOT NULL)
);
CREATE UNIQUE INDEX one_plan ON internship_plan (round_id) WHERE is_published;

CREATE TABLE host_organization (
    id           BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    org_code     VARCHAR(32)  NOT NULL UNIQUE,
    org_name     VARCHAR(200) NOT NULL,
    org_type     VARCHAR(24)  NOT NULL CHECK (org_type IN ('COMPANY', 'UNIVERSITY_UNIT', 'FACULTY_PARTNER')),
    address      VARCHAR(300),
    contact_info VARCHAR(255),
    is_verified  BOOLEAN      NOT NULL,
    created_at   TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at   TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE TABLE company (
    host_org_id BIGINT PRIMARY KEY REFERENCES host_organization ON DELETE CASCADE,
    tax_code    VARCHAR(32) UNIQUE
);

CREATE TABLE host_organization_quota (
    round_id    BIGINT  NOT NULL REFERENCES internship_round ON DELETE CASCADE,
    host_org_id BIGINT  NOT NULL REFERENCES host_organization,
    capacity    INTEGER NOT NULL CHECK (capacity >= 0),
    PRIMARY KEY (round_id, host_org_id)
);

CREATE TABLE internship_position (
    id              BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    round_id        BIGINT       NOT NULL REFERENCES internship_round,
    host_org_id     BIGINT       NOT NULL REFERENCES host_organization,
    position_code   VARCHAR(32)  NOT NULL UNIQUE,
    title           VARCHAR(160) NOT NULL,
    domain_field    VARCHAR(100),
    work_location   VARCHAR(160),
    job_description TEXT         NOT NULL,
    requirements    TEXT,
    contact_detail  VARCHAR(255),
    capacity        INTEGER CHECK (capacity >= 0),
    publish_status  VARCHAR(24)  NOT NULL CHECK (publish_status IN ('UNPUBLISHED', 'PUBLISHED', 'CLOSED')),
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at      TIMESTAMPTZ  NOT NULL DEFAULT now()
);
CREATE INDEX ON internship_position (round_id, host_org_id);

CREATE TABLE deadline_exception (
    id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    round_id    BIGINT      NOT NULL REFERENCES internship_round,
    student_id  BIGINT      NOT NULL REFERENCES student,
    operation   VARCHAR(24) NOT NULL
        CHECK (operation IN ('REGISTRATION', 'APP_SUPPLEMENT', 'REPORT', 'REPORT_SUPPLEMENT')),
    valid_until TIMESTAMPTZ NOT NULL,
    approved_by BIGINT      NOT NULL REFERENCES internship_coordinator,
    approved_at TIMESTAMPTZ NOT NULL,
    basis       TEXT        NOT NULL,
    revoked_at  TIMESTAMPTZ
);
CREATE UNIQUE INDEX one_deadline_exception ON deadline_exception (round_id, student_id, operation)
    WHERE revoked_at IS NULL;

-- Registration

CREATE TABLE internship_application (
    id                  BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    application_code    VARCHAR(32) NOT NULL UNIQUE,
    round_id            BIGINT      NOT NULL REFERENCES internship_round,
    student_id          BIGINT      NOT NULL REFERENCES student,
    registration_mode   VARCHAR(24) NOT NULL CHECK (registration_mode IN ('PREFERENCE', 'SELF_FOUND')),
    self_found_org_name VARCHAR(200),
    self_found_position VARCHAR(160),
    self_found_address  VARCHAR(300),
    self_found_contact  VARCHAR(255),
    submitted_at        TIMESTAMPTZ NOT NULL,
    status              VARCHAR(32) NOT NULL
        CHECK (status IN ('SUBMITTED', 'UNDER_REVIEW', 'SUPPLEMENT_REQUIRED', 'NEEDS_ARRANGEMENT', 'PROCESSED')),
    supplement_note     TEXT,
    note                TEXT,
    reviewed_by         BIGINT REFERENCES internship_coordinator,
    reviewed_at         TIMESTAMPTZ,
    verified_org_id     BIGINT REFERENCES host_organization,
    verification        VARCHAR(16) CHECK (verification IN ('PENDING', 'VERIFIED', 'REJECTED')),
    supplemented_at     TIMESTAMPTZ,
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (round_id, student_id),
    UNIQUE (id, round_id),
    UNIQUE (id, round_id, student_id),
    CHECK (registration_mode <> 'SELF_FOUND' OR (self_found_org_name IS NOT NULL AND verification IS NOT NULL)),
    CHECK (verification IS DISTINCT FROM 'VERIFIED'
        OR (verified_org_id IS NOT NULL AND reviewed_by IS NOT NULL AND reviewed_at IS NOT NULL))
);

CREATE TABLE application_attachment (
    id                BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    application_id    BIGINT       NOT NULL REFERENCES internship_application ON DELETE CASCADE,
    storage_key       VARCHAR(255) NOT NULL UNIQUE,
    original_filename VARCHAR(255) NOT NULL,
    mime_type         VARCHAR(100) NOT NULL,
    file_size         BIGINT       NOT NULL CHECK (file_size > 0),
    uploaded_at       TIMESTAMPTZ  NOT NULL
);
CREATE INDEX ON application_attachment (application_id);

CREATE TABLE internship_preference (
    id              BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    preference_code VARCHAR(32) NOT NULL UNIQUE,
    application_id  BIGINT      NOT NULL REFERENCES internship_application ON DELETE CASCADE,
    position_id     BIGINT      NOT NULL REFERENCES internship_position,
    priority_order  INTEGER     NOT NULL CHECK (priority_order >= 1),
    status          VARCHAR(24) NOT NULL
        CHECK (status IN ('PENDING', 'SENT_TO_COMPANY', 'ACCEPTED', 'REJECTED', 'WITHDRAWN')),
    decision_note   TEXT,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (application_id, position_id),
    UNIQUE (application_id, priority_order)
);

-- Notifications

CREATE TABLE internship_notification (
    id                BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    round_id          BIGINT       NOT NULL REFERENCES internship_round,
    application_id    BIGINT,
    batch_key         VARCHAR(80)  NOT NULL,
    notification_code VARCHAR(32)  NOT NULL UNIQUE,
    title             VARCHAR(200) NOT NULL,
    content           TEXT         NOT NULL,
    notification_type VARCHAR(32)  NOT NULL
        CHECK (notification_type IN ('ANNOUNCEMENT', 'APPLICATION_UPDATE', 'SUPPLEMENT_REQUEST', 'PLACEMENT',
                                     'ASSIGNMENT', 'REPORT', 'RESULT')),
    target_scope      VARCHAR(32)  NOT NULL CHECK (target_scope IN ('ROUND_ALL', 'ROLE', 'INDIVIDUAL')),
    created_by        BIGINT       NOT NULL REFERENCES account,
    published_at      TIMESTAMPTZ  NOT NULL,
    UNIQUE (id, batch_key),
    FOREIGN KEY (application_id, round_id) REFERENCES internship_application (id, round_id),
    CHECK (application_id IS NOT NULL
        OR notification_type NOT IN ('APPLICATION_UPDATE', 'SUPPLEMENT_REQUEST', 'PLACEMENT'))
);

CREATE TABLE notification_recipient (
    notification_id BIGINT PRIMARY KEY,
    account_id      BIGINT      NOT NULL REFERENCES account,
    batch_key       VARCHAR(80) NOT NULL,
    is_read         BOOLEAN     NOT NULL DEFAULT FALSE,
    read_at         TIMESTAMPTZ,
    UNIQUE (batch_key, account_id),
    FOREIGN KEY (notification_id, batch_key) REFERENCES internship_notification (id, batch_key)
);
CREATE INDEX ON notification_recipient (account_id);

-- Every notification must have its recipient by commit time.
ALTER TABLE internship_notification
    ADD FOREIGN KEY (id) REFERENCES notification_recipient (notification_id) DEFERRABLE INITIALLY DEFERRED;

-- Records, placements, assignments and reports

CREATE TABLE internship_record (
    id             BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    record_code    VARCHAR(32) NOT NULL UNIQUE,
    round_id       BIGINT      NOT NULL REFERENCES internship_round,
    student_id     BIGINT      NOT NULL REFERENCES student,
    application_id BIGINT      NOT NULL UNIQUE,
    status         VARCHAR(32) NOT NULL
        CHECK (status IN ('REGISTERED', 'PLACEMENT_CONFIRMED', 'IN_PROGRESS', 'REPORT_SUBMITTED', 'ASSESSED',
                          'COMPLETED')),
    created_at     TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at     TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (round_id, student_id),
    FOREIGN KEY (application_id, round_id, student_id)
        REFERENCES internship_application (id, round_id, student_id)
);

CREATE TABLE confirmed_placement (
    id                BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    confirmation_code VARCHAR(32) NOT NULL UNIQUE,
    record_id         BIGINT      NOT NULL REFERENCES internship_record,
    host_org_id       BIGINT      NOT NULL REFERENCES host_organization,
    position_id       BIGINT REFERENCES internship_position,
    preference_id     BIGINT REFERENCES internship_preference,
    placement_source  VARCHAR(24) NOT NULL
        CHECK (placement_source IN ('PREFERENCE', 'SELF_FOUND', 'FACULTY_ARRANGED')),
    is_active         BOOLEAN     NOT NULL DEFAULT TRUE,
    confirmed_at      TIMESTAMPTZ NOT NULL,
    confirmed_by      BIGINT      NOT NULL REFERENCES account,
    note              TEXT        NOT NULL,
    deactivated_at    TIMESTAMPTZ,
    CHECK (is_active = (deactivated_at IS NULL))
);
CREATE UNIQUE INDEX one_placement ON confirmed_placement (record_id) WHERE is_active;
CREATE INDEX ON confirmed_placement (host_org_id, position_id) WHERE is_active;

CREATE TABLE supervisor_assignment (
    id              BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    assignment_code VARCHAR(32) NOT NULL UNIQUE,
    record_id       BIGINT      NOT NULL REFERENCES internship_record,
    supervisor_id   BIGINT      NOT NULL REFERENCES academic_supervisor,
    assigned_by     BIGINT      NOT NULL REFERENCES internship_coordinator,
    assigned_at     TIMESTAMPTZ NOT NULL,
    status          VARCHAR(24) NOT NULL CHECK (status IN ('ACTIVE', 'REPLACED', 'CANCELLED')),
    is_active       BOOLEAN     NOT NULL,
    reason          TEXT,
    ended_at        TIMESTAMPTZ,
    UNIQUE (id, record_id),
    CHECK (is_active = (status = 'ACTIVE') AND is_active = (ended_at IS NULL))
);
CREATE UNIQUE INDEX one_assignment ON supervisor_assignment (record_id) WHERE is_active;
CREATE INDEX ON supervisor_assignment (supervisor_id) WHERE is_active;

CREATE TABLE final_internship_report (
    id                      BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    report_code             VARCHAR(32)  NOT NULL UNIQUE,
    record_id               BIGINT       NOT NULL REFERENCES internship_record,
    assignment_id           BIGINT       NOT NULL,
    version_no              INTEGER      NOT NULL CHECK (version_no >= 1),
    is_current              BOOLEAN      NOT NULL,
    storage_key             VARCHAR(255) NOT NULL UNIQUE,
    original_filename       VARCHAR(255) NOT NULL,
    mime_type               VARCHAR(100) NOT NULL,
    file_size               BIGINT       NOT NULL CHECK (file_size > 0),
    submitted_at            TIMESTAMPTZ  NOT NULL,
    status                  VARCHAR(32)  NOT NULL
        CHECK (status IN ('SUBMITTED', 'UNDER_REVIEW', 'SUPPLEMENT_REQUIRED', 'APPROVED')),
    supplement_request_note TEXT,
    resubmit_by             TIMESTAMPTZ,
    updated_at              TIMESTAMPTZ  NOT NULL DEFAULT now(),
    UNIQUE (record_id, version_no),
    UNIQUE (id, record_id),
    FOREIGN KEY (assignment_id, record_id) REFERENCES supervisor_assignment (id, record_id),
    CHECK (status <> 'SUPPLEMENT_REQUIRED' OR (supplement_request_note IS NOT NULL AND resubmit_by IS NOT NULL))
);
CREATE UNIQUE INDEX one_report ON final_internship_report (record_id) WHERE is_current;

-- Assessments, results and history

CREATE TABLE internship_assessment (
    id              BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    assessment_code VARCHAR(32) NOT NULL UNIQUE,
    record_id       BIGINT      NOT NULL UNIQUE REFERENCES internship_record,
    report_id       BIGINT      NOT NULL,
    supervisor_id   BIGINT      NOT NULL REFERENCES academic_supervisor,
    comment         TEXT,
    score           NUMERIC(4, 2) CHECK (score BETWEEN 0 AND 10),
    status          VARCHAR(24) NOT NULL CHECK (status IN ('DRAFT', 'FINALIZED')),
    assessed_at     TIMESTAMPTZ NOT NULL,
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (id, record_id),
    FOREIGN KEY (report_id, record_id) REFERENCES final_internship_report (id, record_id),
    CHECK (status = 'DRAFT' OR (comment IS NOT NULL AND score IS NOT NULL))
);

CREATE TABLE internship_result (
    id                      BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    result_code             VARCHAR(32) NOT NULL UNIQUE,
    record_id               BIGINT      NOT NULL UNIQUE REFERENCES internship_record,
    assessment_id           BIGINT      NOT NULL UNIQUE,
    final_score             NUMERIC(4, 2) CHECK (final_score BETWEEN 0 AND 10),
    status                  VARCHAR(32) NOT NULL CHECK (status IN ('DRAFT', 'FINALIZED', 'SUBMITTED_TO_FACULTY')),
    finalized_at            TIMESTAMPTZ,
    submitted_to_faculty_at TIMESTAMPTZ,
    submitted_by            BIGINT REFERENCES academic_supervisor,
    published_at            TIMESTAMPTZ,
    published_by            BIGINT REFERENCES internship_coordinator,
    updated_at              TIMESTAMPTZ NOT NULL DEFAULT now(),
    FOREIGN KEY (assessment_id, record_id) REFERENCES internship_assessment (id, record_id),
    CHECK (status = 'DRAFT' OR (final_score IS NOT NULL AND finalized_at IS NOT NULL)),
    CHECK (status <> 'SUBMITTED_TO_FACULTY'
        OR (submitted_to_faculty_at IS NOT NULL AND submitted_by IS NOT NULL)),
    CHECK ((published_at IS NULL) = (published_by IS NULL)),
    CHECK (published_at IS NULL OR status <> 'DRAFT')
);

CREATE TABLE adjustment_history (
    id              BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    adjustment_code VARCHAR(32) NOT NULL UNIQUE,
    result_id       BIGINT      NOT NULL REFERENCES internship_result,
    adjusted_by     BIGINT      NOT NULL REFERENCES account,
    adjusted_at     TIMESTAMPTZ NOT NULL,
    basis           TEXT        NOT NULL,
    change_detail   TEXT        NOT NULL
);

CREATE TABLE audit_log (
    id               BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    entity_type      VARCHAR(64) NOT NULL,
    entity_id        BIGINT      NOT NULL,
    action           VARCHAR(32) NOT NULL
        CHECK (action IN ('CREATE', 'UPDATE', 'CONFIRM', 'ADJUST', 'PUBLISH', 'SUBMIT')),
    actor_account_id BIGINT      NOT NULL REFERENCES account,
    basis            TEXT,
    old_value_json   JSONB,
    new_value_json   JSONB,
    outcome          VARCHAR(24) NOT NULL CHECK (outcome IN ('SUCCESS', 'REJECTED')),
    created_at       TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX ON audit_log (entity_type, entity_id);

-- Results a student may see: allowed by the round and published individually.
CREATE VIEW student_visible_result AS
SELECT rec.student_id, rec.round_id, rnd.round_name, a.comment, r.final_score, r.status, r.published_at
FROM internship_result r
JOIN internship_record rec ON rec.id = r.record_id
JOIN internship_round rnd ON rnd.id = rec.round_id
JOIN internship_assessment a ON a.id = r.assessment_id
WHERE rnd.result_published
  AND r.status <> 'DRAFT'
  AND r.published_at IS NOT NULL
  AND r.published_by IS NOT NULL;
