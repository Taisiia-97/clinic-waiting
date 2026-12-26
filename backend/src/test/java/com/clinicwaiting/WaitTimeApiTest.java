package com.clinicwaiting;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.nullValue;
import static org.mockito.BDDMockito.given;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.forwardedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.sql.Timestamp;
import java.time.Clock;
import java.time.Instant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

/** Checks the acceptance tests that belong to the backend, with a real PostgreSQL database. */
@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
class WaitTimeApiTest {

    private static final String TEST_PASSWORD = "only-for-tests";

    // The clinic is in Warsaw: one hour ahead of UTC in January
    private static final Instant TUESDAY_10_00 = Instant.parse("2026-01-13T09:00:00Z");
    private static final Instant MONDAY_10_00 = Instant.parse("2026-01-12T09:00:00Z");

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17-alpine");

    @DynamicPropertySource
    static void staffPassword(DynamicPropertyRegistry registry) {
        String hash = new BCryptPasswordEncoder(4).encode(TEST_PASSWORD);
        registry.add("staff.password-hash", () -> hash);
    }

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcTemplate database;

    @MockitoBean
    Clock clock;

    @BeforeEach
    void openClinicWithNoData() {
        database.update("DELETE FROM wait_time");
        database.update("DELETE FROM doctor_type WHERE slug NOT IN ('dentist', 'cardiologist')");
        given(clock.instant()).willReturn(TUESDAY_10_00);
    }

    @Test
    @DisplayName("A patient sees today's time and its last update without login")
    void patientSeesTime() throws Exception {
        save("dentist", 30, TUESDAY_10_00);

        mvc.perform(get("/api/wait-times/dentist"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.type").value("dentist"))
                .andExpect(jsonPath("$.status").value("AVAILABLE"))
                .andExpect(jsonPath("$.waitMinutes").value(30))
                .andExpect(jsonPath("$.updatedAt").value("2026-01-13T09:00:00Z"));
    }

    @Test
    @DisplayName("The list starts with two types of doctors")
    void listShowsEveryType() throws Exception {
        mvc.perform(get("/api/wait-times"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].type",
                        contains("cardiologist", "dentist")));
    }

    @Test
    @DisplayName("A time saved yesterday is not shown today")
    void yesterdayIsNotShown() throws Exception {
        save("dentist", 30, MONDAY_10_00);

        expectNoTime("NO_DATA");
    }

    @Test
    @DisplayName("If a type of doctor has many times, patients see the newest one")
    void newestTimeIsShown() throws Exception {
        save("dentist", 30, TUESDAY_10_00);
        save("dentist", 60, MONDAY_10_00);

        expectTime(30);
        mvc.perform(get("/api/wait-times")).andExpect(jsonPath("$.length()").value(2));
    }

    @Test
    @DisplayName("No data today is not the same as zero")
    void noData() throws Exception {
        expectNoTime("NO_DATA");
    }

    @Test
    @DisplayName("Zero minutes is a real waiting time")
    void zeroWait() throws Exception {
        save("dentist", 0, TUESDAY_10_00);

        mvc.perform(get("/api/wait-times/dentist"))
                .andExpect(jsonPath("$.status").value("AVAILABLE"))
                .andExpect(jsonPath("$.waitMinutes").value(0));
    }

    @ParameterizedTest(name = "at {0}")
    @ValueSource(strings = {"2026-01-13T06:59:59Z", "2026-01-13T17:00:00Z", "2026-01-17T09:00:00Z"})
    @DisplayName("A closed clinic shows opening hours and no time")
    void closedClinic(String moment) throws Exception {
        save("dentist", 30, Instant.parse(moment));
        given(clock.instant()).willReturn(Instant.parse(moment));

        expectNoTime("CLOSED")
                .andExpect(jsonPath("$.openingHours").value("Monday to Friday, 08:00-18:00"));
        mvc.perform(get("/api/wait-times"))
                .andExpect(jsonPath("$[*].status", everyItem(is("CLOSED"))));
    }

    @ParameterizedTest(name = "at {0}")
    @ValueSource(strings = {"2026-01-13T07:00:00Z", "2026-01-13T16:59:59Z"})
    @DisplayName("The clinic is open from the first to the last minute")
    void openClinic(String moment) throws Exception {
        given(clock.instant()).willReturn(Instant.parse(moment));

        expectNoTime("NO_DATA");
    }

    @Test
    @DisplayName("An unknown type of doctor returns 404")
    void unknownType() throws Exception {
        mvc.perform(get("/api/wait-times/abc")).andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("A change without login returns 401 and the time stays the same")
    void changeWithoutLogin() throws Exception {
        save("dentist", 30, TUESDAY_10_00);
        String body = "{\"waitMinutes\": 5}";

        mvc.perform(put("/api/wait-times/dentist").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isUnauthorized());
        mvc.perform(put("/api/wait-times/dentist")
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isUnauthorized());

        expectTime(30);
    }

    @Test
    @DisplayName("After login, a worker changes a time and patients see it")
    void workerChangesTime() throws Exception {
        MockHttpSession session = logIn();

        change(session, "{\"waitMinutes\": 45}").andExpect(status().isOk());
        expectTime(45);

        change(session, "{\"waitMinutes\": 20}").andExpect(status().isOk());
        expectTime(20);
    }

    @ParameterizedTest(name = "{0}")
    @ValueSource(strings = {
            "{\"waitMinutes\": -1}", "{\"waitMinutes\": 601}", "{\"waitMinutes\": \"abc\"}",
            "{\"waitMinutes\": null}", "{}"})
    @DisplayName("A wrong value is rejected and the old time stays")
    void wrongValue(String body) throws Exception {
        save("dentist", 30, TUESDAY_10_00);

        change(logIn(), body).andExpect(status().isBadRequest());

        expectTime(30);
    }

    @Test
    @DisplayName("A worker adds a new type of doctor, and patients can choose it")
    void workerAddsDoctorType() throws Exception {
        MockHttpSession session = logIn();

        addType(session, "  Eye doctor   (ophthalmologist) ")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.type").value("eye-doctor-ophthalmologist"))
                .andExpect(jsonPath("$.name").value("Eye doctor (ophthalmologist)"))
                .andExpect(jsonPath("$.status").value("NO_DATA"));

        mvc.perform(get("/api/wait-times"))
                .andExpect(jsonPath("$[*].type",
                        contains("cardiologist", "dentist", "eye-doctor-ophthalmologist")));
        mvc.perform(put("/api/wait-times/eye-doctor-ophthalmologist").session(session).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"waitMinutes\": 15}"))
                .andExpect(status().isOk());
        mvc.perform(get("/api/wait-times/eye-doctor-ophthalmologist"))
                .andExpect(jsonPath("$.waitMinutes").value(15));
    }

    @ParameterizedTest(name = "{0}")
    @ValueSource(strings = {"Dentist", " dentist ", "DENTIST!"})
    @DisplayName("The same type of doctor can't be added twice")
    void sameDoctorType(String name) throws Exception {
        addType(logIn(), name).andExpect(status().isConflict());

        expectTwoTypes();
    }

    @ParameterizedTest(name = "\"{0}\"")
    @ValueSource(strings = {"", "   ", "123", "---",
            "A name that is much longer than sixty characters is not allowed"})
    @DisplayName("A type of doctor needs a real name")
    void wrongDoctorTypeName(String name) throws Exception {
        addType(logIn(), name).andExpect(status().isBadRequest());

        expectTwoTypes();
    }

    @Test
    @DisplayName("Nobody can add a type of doctor without login")
    void addDoctorTypeWithoutLogin() throws Exception {
        mvc.perform(post("/api/doctor-types").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"name\": \"Neurologist\"}"))
                .andExpect(status().isUnauthorized());

        expectTwoTypes();
    }

    @Test
    @DisplayName("The session check knows if a worker is logged in")
    void sessionCheck() throws Exception {
        mvc.perform(get("/api/session")).andExpect(status().isUnauthorized());

        mvc.perform(get("/api/session").session(logIn())).andExpect(status().isNoContent());
    }

    @Test
    @DisplayName("Page addresses open Angular, but unknown API addresses stay closed")
    void pageAddresses() throws Exception {
        for (String page : new String[] {"/doctor/dentist", "/staff", "/staff/login", "/abc"}) {
            mvc.perform(get(page)).andExpect(status().isOk()).andExpect(forwardedUrl("/index.html"));
        }
        mvc.perform(get("/api/abc")).andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Swagger is off unless the app runs in development")
    void swaggerIsOff() throws Exception {
        mvc.perform(get("/v3/api-docs")).andExpect(status().isNotFound());
        mvc.perform(get("/swagger-ui/index.html")).andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("A wrong password returns 401")
    void wrongPassword() throws Exception {
        mvc.perform(formLogin("/api/login").user("worker").password("wrong"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("After logout, the worker can't change a time")
    void logout() throws Exception {
        MockHttpSession session = logIn();

        mvc.perform(post("/api/logout").session(session).with(csrf())).andExpect(status().isNoContent());

        change(session, "{\"waitMinutes\": 5}").andExpect(status().isUnauthorized());
    }

    private void save(String slug, int minutes, Instant updatedAt) {
        database.update("""
                INSERT INTO wait_time (id, doctor_type_id, wait_minutes, updated_at)
                SELECT gen_random_uuid(), id, ?, ? FROM doctor_type WHERE slug = ?""",
                minutes, Timestamp.from(updatedAt), slug);
    }

    private MockHttpSession logIn() throws Exception {
        return (MockHttpSession) mvc.perform(formLogin("/api/login").user("worker").password(TEST_PASSWORD))
                .andExpect(status().isNoContent())
                .andReturn().getRequest().getSession(false);
    }

    private ResultActions change(MockHttpSession session, String body) throws Exception {
        return mvc.perform(put("/api/wait-times/dentist").session(session).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private ResultActions addType(MockHttpSession session, String name) throws Exception {
        return mvc.perform(post("/api/doctor-types").session(session).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content("{\"name\": \"%s\"}".formatted(name)));
    }

    private void expectTwoTypes() throws Exception {
        mvc.perform(get("/api/wait-times"))
                .andExpect(jsonPath("$[*].type", contains("cardiologist", "dentist")));
    }

    private void expectTime(int minutes) throws Exception {
        mvc.perform(get("/api/wait-times/dentist")).andExpect(jsonPath("$.waitMinutes").value(minutes));
    }

    private ResultActions expectNoTime(String status) throws Exception {
        return mvc.perform(get("/api/wait-times/dentist"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value(status))
                .andExpect(jsonPath("$.waitMinutes").value(nullValue()))
                .andExpect(jsonPath("$.updatedAt").value(nullValue()));
    }
}
