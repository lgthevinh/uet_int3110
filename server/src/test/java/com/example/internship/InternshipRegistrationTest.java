package com.example.internship;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

class InternshipRegistrationTest extends ApiTest {

    private static final String APPLICATIONS = "/api/student/applications";

    private long roundId;
    private long backend;
    private long dataEngineer;

    @BeforeEach
    void findDemoRound() {
        roundId = roundId("TTCN-HK2-2026");
        backend = positionId("POS-001");
        dataEngineer = positionId("POS-003");
    }

    @Test
    void studentFindsARoundAndItsPublishedPositions() {
        Client student = newStudent();
        assertThat(student.get("/api/student/rounds").expect(200).body().size()).isEqualTo(2);
        String round = "/api/student/rounds/" + roundId;
        assertThat(student.get(round).expect(200).id("maxPreferences")).isEqualTo(3);
        assertThat(
            student
                .get(round + "/positions")
                .expect(200)
                .body()
                .size()
        ).isEqualTo(4);
        var found = student
            .get(round + "/positions?criteria=BETA")
            .expect(200)
            .body();
        assertThat(found.size()).isEqualTo(1);
        assertThat(found.get(0).get("remainingCapacity").asInt()).isEqualTo(2);
        student.get("/api/student/rounds/999").expect(404);
    }

    @Test
    void studentRegistersWithRankedPreferences() throws IOException {
        Client student = newStudent();
        long files = countFiles();
        assertThat(
            student.post(preview(), preferences(dataEngineer, backend)).expect(200).body().get("valid").asBoolean()
        ).isTrue();
        Response saved = student
            .upload(
                APPLICATIONS,
                "application",
                preferences(dataEngineer, backend),
                pdf("files", "cv.pdf"),
                pdf("files", "transcript.pdf")
            )
            .expect(201);

        assertThat(saved.text("status")).isEqualTo("SUBMITTED");
        assertThat(saved.text("applicationCode")).endsWith("-" + roundId);
        long applicationId = saved.id("applicationId");
        assertThat(
            jdbc.queryForList(
                """
                select position_id from internship_preference where application_id = ? order by priority_order""",
                Long.class,
                applicationId
            )
        ).containsExactly(dataEngineer, backend);
        assertThat(
            jdbc.queryForList(
                "select preference_code from internship_preference where application_id = ?",
                String.class,
                applicationId
            )
        ).containsExactlyInAnyOrder(saved.text("applicationCode") + "-1", saved.text("applicationCode") + "-2");
        assertThat(
            jdbc.queryForObject("select id from internship_record where application_id = ?", Long.class, applicationId)
        ).isEqualTo(saved.id("recordId"));
        assertThat(countFiles()).isEqualTo(files + 2);
        student.upload(APPLICATIONS, "application", preferences(backend)).expect(400);
    }

    @Test
    void studentSeesOnlyTheirOwnApplication() {
        Client student = newStudent();
        String application = "/api/student/rounds/" + roundId + "/application";
        assertThat(student.get(application).expect(200).body().isNull()).isTrue();
        Response saved = student
            .upload(APPLICATIONS, "application", preferences(dataEngineer, backend), pdf("files", "cv.pdf"))
            .expect(201);

        Response found = student.get(application).expect(200);
        assertThat(found.text("applicationCode")).isEqualTo(saved.text("applicationCode"));
        assertThat(found.text("status")).isEqualTo("SUBMITTED");
        assertThat(found.body().get("preferences").get(0).get("positionId").asLong()).isEqualTo(dataEngineer);
        assertThat(found.body().get("preferences").get(1).get("positionId").asLong()).isEqualTo(backend);
        assertThat(found.body().get("attachments").get(0).get("originalFilename").asString()).isEqualTo("cv.pdf");
        assertThat(found.body().get("selfFound").isNull()).isTrue();
        assertThat(newStudent().get(application).expect(200).body().isNull()).isTrue();
    }

    @Test
    void studentRegistersASelfFoundOrganization() {
        Client student = newStudent();
        student.upload(APPLICATIONS, "application", Map.of("roundId", roundId, "mode", "SELF_FOUND")).expect(400);
        long applicationId = student
            .upload(
                APPLICATIONS,
                "application",
                Map.of(
                    "roundId",
                    roundId,
                    "mode",
                    "SELF_FOUND",
                    "selfFound",
                    Map.of(
                        "orgName",
                        "Lab",
                        "position",
                        "Tester",
                        "address",
                        "Ha Noi",
                        "contact",
                        "lab@university.example"
                    )
                )
            )
            .expect(201)
            .id("applicationId");
        Response found = student.get("/api/student/rounds/" + roundId + "/application").expect(200);
        assertThat(found.body().get("selfFound").get("orgName").asString()).isEqualTo("Lab");
        assertThat(
            jdbc.queryForObject(
                "select verification from internship_application where id = ?",
                String.class,
                applicationId
            )
        ).isEqualTo("PENDING");
    }

    @Test
    void invalidRegistrationsAreRejectedWithoutLeavingFiles() throws IOException {
        Client student = newStudent();
        long files = countFiles();
        rejects(student, preferences());
        rejects(student, preferences(backend, backend));
        rejects(student, preferences(backend, dataEngineer, positionId("POS-002"), positionId("POS-004")));
        rejects(student, preferences(positionId("POS-005")));
        rejects(student, preferences(positionId("POS-006")));
        rejects(
            student,
            Map.of(
                "roundId",
                roundId("TTCN-HK1-2026"),
                "mode",
                "PREFERENCE",
                "positionIds",
                List.of(positionId("POS-006"))
            )
        );
        rejects(signIn("22020003"), preferences(backend));

        student
            .upload(
                APPLICATIONS,
                "application",
                preferences(backend),
                new MockMultipartFile("files", "cv.exe", "application/octet-stream", new byte[] { 1 })
            )
            .expect(400);
        assertThat(countFiles()).isEqualTo(files);
    }

    @Test
    void simultaneousRegistrationsCreateOneApplication() throws Exception {
        Client student = newStudent();
        var barrier = new CyclicBarrier(2);
        Callable<Integer> register = () -> {
            barrier.await(10, TimeUnit.SECONDS);
            return student.upload(APPLICATIONS, "application", preferences(backend)).status();
        };
        List<Integer> statuses = new ArrayList<>();
        try (var executor = Executors.newFixedThreadPool(2)) {
            for (var future : executor.invokeAll(List.of(register, register))) {
                statuses.add(future.get());
            }
        }
        // The loser is stopped by the rule check or, when both pass it, by the unique constraint.
        assertThat(statuses)
            .containsOnlyOnce(201)
            .allMatch(status -> List.of(201, 400, 409).contains(status));
    }

    @Test
    void studentSuppliesARequestedSupplement() {
        Client student = newStudent();
        Response saved = student.upload(APPLICATIONS, "application", preferences(backend)).expect(201);
        long applicationId = saved.id("applicationId");
        String supplement = APPLICATIONS + "/" + applicationId + "/supplement";
        student.upload(supplement, "data", Map.of("note", "Early")).expect(400);

        jdbc.update("update internship_application set status = 'SUPPLEMENT_REQUIRED' where id = ?", applicationId);
        newStudent().upload(supplement, "data", Map.of("note", "Not mine")).expect(403);
        student.upload(supplement, "data", Map.of()).expect(400);
        Response supplemented = student
            .upload(supplement, "data", Map.of("note", "Attached"), pdf("files", "transcript.pdf"))
            .expect(200);
        assertThat(supplemented.text("status")).isEqualTo("UNDER_REVIEW");
        assertThat(supplemented.id("recordId")).isEqualTo(saved.id("recordId"));
        student.upload(supplement, "data", Map.of("note", "Again")).expect(400);
    }

    @Test
    void studentSeesOnlyTheirOwnNotifications() {
        String notifications = "/api/student/rounds/" + roundId + "/notifications";
        var received = signIn("24020002").get(notifications).expect(200).body();
        assertThat(received.size()).isEqualTo(1);
        assertThat(received.get(0).get("applicationId").isNull()).isFalse();
        assertThat(newStudent().get(notifications).expect(200).body().size()).isZero();
    }

    @Test
    void otherRolesCannotRegister() {
        signIn("coordinator1").post(preview(), preferences(backend)).expect(403);
        signIn("supervisor1")
            .get("/api/student/rounds/" + roundId)
            .expect(403);
    }

    private String preview() {
        return "/api/student/rounds/" + roundId + "/applications/preview";
    }

    private void rejects(Client student, Map<String, Object> selection) {
        String path = "/api/student/rounds/" + selection.get("roundId") + "/applications/preview";
        assertThat(student.post(path, selection).expect(200).body().get("valid").asBoolean()).isFalse();
        student.upload(APPLICATIONS, "application", selection, pdf("files", "cv.pdf")).expect(400);
    }

    private Map<String, Object> preferences(Long... positionIds) {
        return Map.of("roundId", roundId, "mode", "PREFERENCE", "positionIds", List.of(positionIds));
    }
}
