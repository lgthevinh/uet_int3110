-- Error codes: P1001 organization full, P1002 position full, P1003 placement already set or changed,
-- P1004 report replaced.

-- Row maintenance

CREATE FUNCTION touch_row() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
    NEW.updated_at := now();
    RETURN NEW;
END $$;

DO $$
DECLARE
    t TEXT;
BEGIN
    FOR t IN SELECT table_name FROM information_schema.columns
             WHERE table_schema = current_schema() AND column_name = 'updated_at'
    LOOP
        EXECUTE format('CREATE TRIGGER touch_row BEFORE UPDATE ON %I FOR EACH ROW EXECUTE FUNCTION touch_row()', t);
    END LOOP;
END $$;

CREATE FUNCTION prevent_mutation() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
    RAISE EXCEPTION '% is append-only', TG_TABLE_NAME USING ERRCODE = 'check_violation';
END $$;

CREATE TRIGGER prevent_mutation BEFORE UPDATE OR DELETE ON audit_log
    FOR EACH ROW EXECUTE FUNCTION prevent_mutation();
CREATE TRIGGER prevent_mutation BEFORE UPDATE OR DELETE ON adjustment_history
    FOR EACH ROW EXECUTE FUNCTION prevent_mutation();

-- Applications and records

CREATE FUNCTION fn_ensure_record(p_application_id BIGINT) RETURNS BIGINT LANGUAGE plpgsql AS $$
DECLARE
    v_id BIGINT;
BEGIN
    INSERT INTO internship_record (record_code, round_id, student_id, application_id, status)
    SELECT 'REC-' || id, round_id, student_id, id, 'REGISTERED'
    FROM internship_application WHERE id = p_application_id
    ON CONFLICT (application_id) DO NOTHING;

    SELECT id INTO STRICT v_id FROM internship_record WHERE application_id = p_application_id;
    RETURN v_id;
END $$;

CREATE FUNCTION require_record() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM internship_record WHERE application_id = NEW.id) THEN
        RAISE EXCEPTION 'Application % has no internship record', NEW.id USING ERRCODE = 'check_violation';
    END IF;
    RETURN NULL;
END $$;
CREATE CONSTRAINT TRIGGER require_record AFTER INSERT ON internship_application
    DEFERRABLE INITIALLY DEFERRED FOR EACH ROW EXECUTE FUNCTION require_record();

CREATE FUNCTION validate_preference() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM internship_application a
        JOIN internship_position p ON p.round_id = a.round_id
        WHERE a.id = NEW.application_id AND a.registration_mode = 'PREFERENCE'
          AND p.id = NEW.position_id AND p.publish_status = 'PUBLISHED'
    ) THEN
        RAISE EXCEPTION 'Preference must target a published position of the same round'
            USING ERRCODE = 'check_violation';
    END IF;
    RETURN NEW;
END $$;
CREATE TRIGGER validate_preference BEFORE INSERT ON internship_preference
    FOR EACH ROW EXECUTE FUNCTION validate_preference();

-- Later of the regular deadline and an unrevoked exception; NULL when the operation is not open to the student.
CREATE FUNCTION fn_effective_deadline(p_round_id BIGINT, p_student_id BIGINT, p_operation VARCHAR)
    RETURNS TIMESTAMPTZ LANGUAGE plpgsql STABLE AS $$
DECLARE
    v_plan  internship_plan;
    v_base  TIMESTAMPTZ;
    v_extra TIMESTAMPTZ;
BEGIN
    SELECT * INTO v_plan FROM internship_plan WHERE round_id = p_round_id AND is_published;
    IF NOT FOUND THEN
        RETURN NULL;
    END IF;

    CASE p_operation
        WHEN 'REGISTRATION' THEN
            v_base := v_plan.registration_deadline;
        WHEN 'REPORT' THEN
            v_base := v_plan.report_deadline;
        WHEN 'APP_SUPPLEMENT' THEN
            PERFORM 1 FROM internship_application
            WHERE round_id = p_round_id AND student_id = p_student_id AND status = 'SUPPLEMENT_REQUIRED';
            IF NOT FOUND THEN
                RETURN NULL;
            END IF;
            v_base := v_plan.supplement_deadline;
        WHEN 'REPORT_SUPPLEMENT' THEN
            SELECT r.resubmit_by INTO v_base
            FROM final_internship_report r JOIN internship_record rec ON rec.id = r.record_id
            WHERE rec.round_id = p_round_id AND rec.student_id = p_student_id
              AND r.is_current AND r.status = 'SUPPLEMENT_REQUIRED';
            IF NOT FOUND THEN
                RETURN NULL;
            END IF;
    END CASE;

    SELECT valid_until INTO v_extra FROM deadline_exception
    WHERE round_id = p_round_id AND student_id = p_student_id AND operation = p_operation AND revoked_at IS NULL;
    RETURN greatest(v_base, v_extra);
END $$;

-- Capacity and placements

CREATE FUNCTION fn_remaining_capacity(p_round_id BIGINT, p_host_org_id BIGINT, p_position_id BIGINT)
    RETURNS BIGINT LANGUAGE sql STABLE AS $$
    SELECT least(
        (SELECT q.capacity - (SELECT count(*) FROM confirmed_placement c
                              JOIN internship_record r ON r.id = c.record_id
                              WHERE c.is_active AND c.host_org_id = p_host_org_id AND r.round_id = p_round_id)
         FROM host_organization_quota q WHERE q.round_id = p_round_id AND q.host_org_id = p_host_org_id),
        (SELECT p.capacity - (SELECT count(*) FROM confirmed_placement c
                              WHERE c.is_active AND c.position_id = p.id)
         FROM internship_position p WHERE p.id = p_position_id)
    )
$$;

CREATE FUNCTION check_capacity_change() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
    IF TG_TABLE_NAME = 'host_organization_quota' THEN
        IF fn_remaining_capacity(NEW.round_id, NEW.host_org_id, NULL) < 0 THEN
            RAISE EXCEPTION 'Capacity is below the number of students placed at the organization'
                USING ERRCODE = 'P1001';
        END IF;
    ELSIF NEW.capacity < (SELECT count(*) FROM confirmed_placement WHERE is_active AND position_id = NEW.id) THEN
        RAISE EXCEPTION 'Capacity is below the number of students placed in the position' USING ERRCODE = 'P1002';
    END IF;
    RETURN NULL;
END $$;
CREATE TRIGGER check_capacity_change AFTER INSERT OR UPDATE ON host_organization_quota
    FOR EACH ROW EXECUTE FUNCTION check_capacity_change();
CREATE TRIGGER check_capacity_change AFTER UPDATE OF capacity ON internship_position
    FOR EACH ROW EXECUTE FUNCTION check_capacity_change();

-- Sets the position's capacity, or the organization's when no position is given; NULL removes the limit.
CREATE PROCEDURE sp_set_capacity(p_round_id BIGINT, p_host_org_id BIGINT, p_position_id BIGINT, p_capacity INTEGER)
    LANGUAGE plpgsql AS $$
BEGIN
    PERFORM 1 FROM internship_round WHERE id = p_round_id FOR NO KEY UPDATE;
    PERFORM 1 FROM host_organization_quota
    WHERE round_id = p_round_id AND host_org_id = p_host_org_id FOR UPDATE;

    IF p_position_id IS NOT NULL THEN
        UPDATE internship_position SET capacity = p_capacity
        WHERE id = p_position_id AND round_id = p_round_id AND host_org_id = p_host_org_id;
        IF NOT FOUND THEN
            RAISE EXCEPTION 'Position does not belong to the organization in this round'
                USING ERRCODE = 'check_violation';
        END IF;
    ELSIF p_capacity IS NULL THEN
        DELETE FROM host_organization_quota WHERE round_id = p_round_id AND host_org_id = p_host_org_id;
    ELSE
        INSERT INTO host_organization_quota (round_id, host_org_id, capacity)
        VALUES (p_round_id, p_host_org_id, p_capacity)
        ON CONFLICT (round_id, host_org_id) DO UPDATE SET capacity = excluded.capacity;
    END IF;
END $$;

-- Checks the basis of a new placement and the remaining capacity; an existing one can only be ended.
CREATE FUNCTION guard_placement() RETURNS trigger LANGUAGE plpgsql AS $$
DECLARE
    v_app internship_application;
BEGIN
    IF TG_OP = 'UPDATE' THEN
        IF NOT OLD.is_active OR NEW.is_active
            OR (to_jsonb(NEW) - 'is_active' - 'deactivated_at') <> (to_jsonb(OLD) - 'is_active' - 'deactivated_at') THEN
            RAISE EXCEPTION 'A placement can only be ended' USING ERRCODE = 'check_violation';
        END IF;
        RETURN NEW;
    END IF;

    SELECT a.* INTO v_app FROM internship_application a
    JOIN internship_record r ON r.application_id = a.id WHERE r.id = NEW.record_id;

    IF (NEW.placement_source = 'FACULTY_ARRANGED') = EXISTS (
        SELECT 1 FROM student WHERE account_id = NEW.confirmed_by)
        OR NEW.placement_source <> 'FACULTY_ARRANGED' AND NOT EXISTS (
        SELECT 1 FROM student WHERE id = v_app.student_id AND account_id = NEW.confirmed_by) THEN
        RAISE EXCEPTION 'The account cannot confirm this placement' USING ERRCODE = 'check_violation';
    END IF;
    IF NEW.position_id IS NOT NULL AND NOT EXISTS (
        SELECT 1 FROM internship_position
        WHERE id = NEW.position_id AND host_org_id = NEW.host_org_id AND round_id = v_app.round_id) THEN
        RAISE EXCEPTION 'Position does not belong to the organization in this round' USING ERRCODE = 'check_violation';
    END IF;
    IF NEW.preference_id IS NOT NULL AND NOT EXISTS (
        SELECT 1 FROM internship_preference
        WHERE id = NEW.preference_id AND application_id = v_app.id AND position_id = NEW.position_id) THEN
        RAISE EXCEPTION 'Preference does not match the application and position' USING ERRCODE = 'check_violation';
    END IF;
    IF NEW.placement_source = 'PREFERENCE' AND NOT EXISTS (
        SELECT 1 FROM internship_preference WHERE id = NEW.preference_id AND status = 'ACCEPTED') THEN
        RAISE EXCEPTION 'Preference has not been accepted' USING ERRCODE = 'check_violation';
    END IF;
    IF NEW.placement_source = 'SELF_FOUND'
        AND (v_app.verification, v_app.verified_org_id) IS DISTINCT FROM ('VERIFIED', NEW.host_org_id) THEN
        RAISE EXCEPTION 'Organization is not the verified one' USING ERRCODE = 'check_violation';
    END IF;

    IF fn_remaining_capacity(v_app.round_id, NEW.host_org_id, NULL) <= 0 THEN
        RAISE EXCEPTION 'The host organization has no places left' USING ERRCODE = 'P1001';
    END IF;
    IF fn_remaining_capacity(v_app.round_id, NULL, NEW.position_id) <= 0 THEN
        RAISE EXCEPTION 'The position has no places left' USING ERRCODE = 'P1002';
    END IF;
    RETURN NEW;
END $$;
CREATE TRIGGER guard_placement BEFORE INSERT OR UPDATE ON confirmed_placement
    FOR EACH ROW EXECUTE FUNCTION guard_placement();

-- Locks in a fixed order (round, organizations, positions, application, record), then writes the placement.
CREATE PROCEDURE apply_placement(p_code VARCHAR, p_record_id BIGINT, p_host_org_id BIGINT, p_position_id BIGINT,
                                 p_preference_id BIGINT, p_source VARCHAR, p_confirmed_by BIGINT, p_note TEXT,
                                 p_expected_old_id BIGINT)
    LANGUAGE plpgsql AS $$
DECLARE
    v_record internship_record;
    v_old    confirmed_placement;
    v_new    confirmed_placement;
BEGIN
    SELECT * INTO STRICT v_record FROM internship_record WHERE id = p_record_id;
    PERFORM 1 FROM internship_round WHERE id = v_record.round_id FOR NO KEY UPDATE;
    SELECT * INTO v_old FROM confirmed_placement WHERE record_id = p_record_id AND is_active;

    PERFORM 1 FROM host_organization_quota
    WHERE round_id = v_record.round_id AND host_org_id IN (p_host_org_id, v_old.host_org_id)
    ORDER BY host_org_id FOR UPDATE;
    PERFORM 1 FROM internship_position WHERE id IN (p_position_id, v_old.position_id)
    ORDER BY id FOR NO KEY UPDATE;
    PERFORM 1 FROM internship_application WHERE id = v_record.application_id FOR NO KEY UPDATE;
    PERFORM 1 FROM internship_record WHERE id = p_record_id FOR NO KEY UPDATE;

    IF v_old.id IS DISTINCT FROM p_expected_old_id THEN
        RAISE EXCEPTION 'The current placement has changed' USING ERRCODE = 'P1003';
    END IF;

    IF v_old.id IS NOT NULL THEN
        UPDATE confirmed_placement SET is_active = FALSE, deactivated_at = now() WHERE id = v_old.id;
    END IF;
    INSERT INTO confirmed_placement (confirmation_code, record_id, host_org_id, position_id, preference_id,
                                     placement_source, confirmed_at, confirmed_by, note)
    VALUES (p_code, p_record_id, p_host_org_id, p_position_id, p_preference_id, p_source, now(), p_confirmed_by,
            p_note)
    RETURNING * INTO v_new;

    UPDATE internship_record SET status = 'PLACEMENT_CONFIRMED' WHERE id = p_record_id AND status = 'REGISTERED';
    UPDATE internship_application SET status = 'PROCESSED'
    WHERE id = v_record.application_id AND status = 'NEEDS_ARRANGEMENT';

    INSERT INTO audit_log (entity_type, entity_id, action, actor_account_id, basis, old_value_json, new_value_json,
                           outcome)
    VALUES ('ConfirmedPlacement', v_new.id, CASE WHEN v_old.id IS NULL THEN 'CONFIRM' ELSE 'ADJUST' END,
            p_confirmed_by, p_note, CASE WHEN v_old.id IS NOT NULL THEN to_jsonb(v_old) END, to_jsonb(v_new),
            'SUCCESS');
END $$;

CREATE PROCEDURE sp_confirm_placement(p_code VARCHAR, p_record_id BIGINT, p_host_org_id BIGINT, p_position_id BIGINT,
                                      p_preference_id BIGINT, p_source VARCHAR, p_confirmed_by BIGINT, p_note TEXT)
    LANGUAGE plpgsql AS $$
BEGIN
    CALL apply_placement(p_code, p_record_id, p_host_org_id, p_position_id, p_preference_id, p_source,
                         p_confirmed_by, p_note, NULL);
END $$;

CREATE PROCEDURE sp_adjust_placement(p_code VARCHAR, p_record_id BIGINT, p_host_org_id BIGINT, p_position_id BIGINT,
                                     p_preference_id BIGINT, p_source VARCHAR, p_confirmed_by BIGINT, p_note TEXT,
                                     p_expected_old_id BIGINT)
    LANGUAGE plpgsql AS $$
BEGIN
    IF p_expected_old_id IS NULL OR coalesce(trim(p_note), '') = '' THEN
        RAISE EXCEPTION 'The old placement and a reason are required' USING ERRCODE = 'check_violation';
    END IF;
    CALL apply_placement(p_code, p_record_id, p_host_org_id, p_position_id, p_preference_id, p_source,
                         p_confirmed_by, p_note, p_expected_old_id);
END $$;

-- Reports

CREATE FUNCTION validate_report() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM supervisor_assignment
                   WHERE id = NEW.assignment_id AND record_id = NEW.record_id AND is_active) THEN
        RAISE EXCEPTION 'Report must reference the active assignment' USING ERRCODE = 'check_violation';
    END IF;
    RETURN NEW;
END $$;
CREATE TRIGGER validate_report BEFORE INSERT ON final_internship_report
    FOR EACH ROW EXECUTE FUNCTION validate_report();

CREATE FUNCTION check_review_transition() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
    IF NEW.status <> OLD.status AND (OLD.status, NEW.status) NOT IN (
        ('SUBMITTED', 'UNDER_REVIEW'), ('UNDER_REVIEW', 'SUPPLEMENT_REQUIRED'), ('UNDER_REVIEW', 'APPROVED')) THEN
        RAISE EXCEPTION 'Report cannot change from % to %', OLD.status, NEW.status USING ERRCODE = 'check_violation';
    END IF;
    RETURN NEW;
END $$;
CREATE TRIGGER check_review_transition BEFORE UPDATE OF status ON final_internship_report
    FOR EACH ROW EXECUTE FUNCTION check_review_transition();

CREATE PROCEDURE sp_review_report(p_report_id BIGINT, p_supervisor_id BIGINT, p_decision VARCHAR, p_note TEXT,
                                  p_due TIMESTAMPTZ)
    LANGUAGE plpgsql AS $$
DECLARE
    v_record_id BIGINT;
BEGIN
    SELECT record_id INTO STRICT v_record_id FROM final_internship_report WHERE id = p_report_id;
    PERFORM 1 FROM internship_record WHERE id = v_record_id FOR NO KEY UPDATE;

    IF p_decision NOT IN ('APPROVED', 'SUPPLEMENT_REQUIRED') THEN
        RAISE EXCEPTION 'Unsupported review decision %', p_decision USING ERRCODE = 'check_violation';
    END IF;
    IF NOT EXISTS (SELECT 1 FROM supervisor_assignment
                   WHERE record_id = v_record_id AND supervisor_id = p_supervisor_id AND is_active) THEN
        RAISE EXCEPTION 'Supervisor is not assigned to this record' USING ERRCODE = 'check_violation';
    END IF;

    UPDATE final_internship_report
    SET status = p_decision, supplement_request_note = p_note, resubmit_by = p_due
    WHERE id = p_report_id AND is_current;
    IF NOT FOUND THEN
        RAISE EXCEPTION 'The report has been replaced by a newer version' USING ERRCODE = 'P1004';
    END IF;
END $$;

-- Assessments and results

-- Keeps an assessment on the current report and logs a draft that moves to a new version.
CREATE FUNCTION check_review_binding() RETURNS trigger LANGUAGE plpgsql AS $$
DECLARE
    v_status VARCHAR;
BEGIN
    SELECT status INTO v_status FROM final_internship_report
    WHERE id = NEW.report_id AND record_id = NEW.record_id AND is_current;
    IF NOT FOUND THEN
        RAISE EXCEPTION 'Assessment must reference the current report' USING ERRCODE = 'check_violation';
    END IF;
    IF NEW.status = 'FINALIZED' AND v_status <> 'APPROVED' THEN
        RAISE EXCEPTION 'The report has not been approved' USING ERRCODE = 'check_violation';
    END IF;

    IF TG_OP = 'UPDATE' AND NEW.report_id <> OLD.report_id THEN
        IF OLD.status <> 'DRAFT' THEN
            RAISE EXCEPTION 'A finalized assessment cannot move to another report' USING ERRCODE = 'check_violation';
        END IF;
        INSERT INTO audit_log (entity_type, entity_id, action, actor_account_id, basis, old_value_json,
                               new_value_json, outcome)
        SELECT 'InternshipAssessment', OLD.id, 'UPDATE', s.account_id, 'Moved to a new report version',
               to_jsonb(OLD), to_jsonb(NEW), 'SUCCESS'
        FROM academic_supervisor s WHERE s.id = NEW.supervisor_id;
    END IF;
    RETURN NEW;
END $$;
CREATE TRIGGER check_review_binding BEFORE INSERT OR UPDATE ON internship_assessment
    FOR EACH ROW EXECUTE FUNCTION check_review_binding();

CREATE FUNCTION assert_result_matches(p_assessment_id BIGINT) RETURNS void LANGUAGE plpgsql AS $$
BEGIN
    IF EXISTS (
        SELECT 1 FROM internship_result r JOIN internship_assessment a ON a.id = r.assessment_id
        WHERE a.id = p_assessment_id AND r.status <> 'DRAFT'
          AND (a.status <> 'FINALIZED' OR a.score IS DISTINCT FROM r.final_score)
    ) THEN
        RAISE EXCEPTION 'Result does not match its finalized assessment' USING ERRCODE = 'check_violation';
    END IF;
END $$;

CREATE FUNCTION validate_result() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
    PERFORM assert_result_matches(NEW.assessment_id);
    RETURN NULL;
END $$;
CREATE CONSTRAINT TRIGGER validate_result AFTER INSERT OR UPDATE ON internship_result
    DEFERRABLE INITIALLY DEFERRED FOR EACH ROW EXECUTE FUNCTION validate_result();

CREATE FUNCTION guard_assessment_change() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
    PERFORM assert_result_matches(NEW.id);
    RETURN NULL;
END $$;
CREATE CONSTRAINT TRIGGER guard_assessment_change AFTER UPDATE ON internship_assessment
    DEFERRABLE INITIALLY DEFERRED FOR EACH ROW EXECUTE FUNCTION guard_assessment_change();

CREATE FUNCTION fn_consolidate_round_results(p_round_id BIGINT) RETURNS SETOF internship_result
    LANGUAGE sql STABLE AS $$
    SELECT r.* FROM internship_result r
    JOIN internship_record rec ON rec.id = r.record_id
    WHERE rec.round_id = p_round_id AND r.status = 'SUBMITTED_TO_FACULTY'
$$;
