package kz.kbtu.roombook.security;

import kz.kbtu.roombook.TestcontainersConfiguration;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import static org.hamcrest.Matchers.startsWith;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.http.MediaType.APPLICATION_PROBLEM_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
class SecurityFlowIT {

    @Autowired
    MockMvc mvc;
    @Autowired
    JdbcClient jdbc;
    @Autowired
    JwtEncoder encoder;

    @AfterEach
    void cleanUp() {
        jdbc.sql("DELETE FROM bookings").update();
        jdbc.sql("DELETE FROM rooms WHERE id > 5").update();
    }

    String login(String username, String password) throws Exception {
        String body = mvc.perform(post("/api/auth/login").contentType(APPLICATION_JSON)
                        .content("{\"username\":\"%s\",\"password\":\"%s\"}".formatted(username, password)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return "Bearer " + body.replaceAll(".*\"accessToken\":\"([^\"]+)\".*", "$1");
    }

    long createRoom(String auth, String number) throws Exception {
        String location = mvc.perform(post("/api/v1/rooms").header("Authorization", auth).contentType(APPLICATION_JSON)
                        .content("{\"building\":\"Sec\",\"number\":\"%s\",\"capacity\":10}".formatted(number)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getHeader("Location");
        return Long.parseLong(location.substring(location.lastIndexOf('/') + 1));
    }

    @Test
    void deleteRoomWithoutTokenReturns401() throws Exception {
        mvc.perform(delete("/api/v1/rooms/1"))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(APPLICATION_PROBLEM_JSON));
    }

    @Test
    void deleteRoomAsStudentReturns403() throws Exception {
        var student = login("student@kbtu.kz", "student123");
        long id = createRoom(student, "403");

        mvc.perform(delete("/api/v1/rooms/" + id).header("Authorization", student))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));
    }

    @Test
    void deleteRoomAsAdminReturns204() throws Exception {
        var admin = login("admin@kbtu.kz", "admin123");
        long id = createRoom(admin, "204");

        mvc.perform(delete("/api/v1/rooms/" + id).header("Authorization", admin))
                .andExpect(status().isNoContent());
    }

    @Test
    void getRoomsIsPublic() throws Exception {
        mvc.perform(get("/api/v1/rooms")).andExpect(status().isOk());
        mvc.perform(get("/v3/api-docs/v1")).andExpect(status().isOk());
    }

    @Test
    void createBookingWithoutTokenReturns401() throws Exception {
        mvc.perform(post("/api/v1/bookings").contentType(APPLICATION_JSON).content(booking()))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void createBookingUsesTokenSubjectAsOrganizer() throws Exception {
        var student = login("student@kbtu.kz", "student123");

        mvc.perform(post("/api/v1/bookings").header("Authorization", student).contentType(APPLICATION_JSON)
                        .content(booking().replace("\"purpose\"", "\"organizer\":\"someone@else.kz\",\"purpose\"")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.organizer").value("student@kbtu.kz"));
    }

    long book(String auth, int hour) throws Exception {
        String location = mvc.perform(post("/api/v1/bookings").header("Authorization", auth).contentType(APPLICATION_JSON)
                        .content(booking().replace("T08:00:00", "T%02d:00:00".formatted(hour)).replace("T09:00:00", "T%02d:00:00".formatted(hour + 1))))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getHeader("Location");
        return Long.parseLong(location.substring(location.lastIndexOf('/') + 1));
    }

    @Test
    void studentCannotCancelOrDeleteSomeoneElsesBooking() throws Exception {
        var admin = login("admin@kbtu.kz", "admin123");
        var student = login("student@kbtu.kz", "student123");
        long id = book(admin, 10);

        mvc.perform(patch("/api/v1/bookings/" + id).header("Authorization", student).contentType(APPLICATION_JSON)
                        .content("{\"status\":\"CANCELLED\"}"))
                .andExpect(status().isForbidden())
                .andExpect(content().contentTypeCompatibleWith(APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(403));
        mvc.perform(delete("/api/v1/bookings/" + id).header("Authorization", student))
                .andExpect(status().isForbidden());
    }

    @Test
    void ownerCanCancelOwnBooking() throws Exception {
        var student = login("student@kbtu.kz", "student123");
        long id = book(student, 11);

        mvc.perform(patch("/api/v1/bookings/" + id).header("Authorization", student).contentType(APPLICATION_JSON)
                        .content("{\"status\":\"CANCELLED\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));
    }

    @Test
    void adminCanDeleteAnyBooking() throws Exception {
        var student = login("student@kbtu.kz", "student123");
        var admin = login("admin@kbtu.kz", "admin123");
        long id = book(student, 12);

        mvc.perform(delete("/api/v1/bookings/" + id).header("Authorization", admin))
                .andExpect(status().isNoContent());
    }

    @Test
    void missingBookingIs404NotForbidden() throws Exception {
        var student = login("student@kbtu.kz", "student123");

        mvc.perform(delete("/api/v1/bookings/999999").header("Authorization", student))
                .andExpect(status().isNotFound());
    }

    @Test
    void malformedTokenReturns401() throws Exception {
        mvc.perform(delete("/api/v1/rooms/1").header("Authorization", "Bearer not-a-jwt"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string("WWW-Authenticate", startsWith("Bearer")))
                .andExpect(content().contentTypeCompatibleWith(APPLICATION_PROBLEM_JSON));
    }

    @Test
    void expiredTokenReturns401() throws Exception {
        var past = Instant.now().minusSeconds(3600);
        var claims = JwtClaimsSet.builder().issuer("roombook").subject("admin@kbtu.kz")
                .issuedAt(past).expiresAt(past.plusSeconds(900)).claim("roles", List.of("ROLE_ADMIN")).build();
        var token = encoder.encode(JwtEncoderParameters.from(claims)).getTokenValue();

        mvc.perform(delete("/api/v1/rooms/1").header("Authorization", "Bearer " + token))
                .andExpect(status().isUnauthorized());
    }

    private static String booking() {
        var day = LocalDate.now().plusDays(30);
        return """
                {"roomId":3,"purpose":"Security IT","start":"%sT08:00:00","end":"%sT09:00:00","attendees":2}"""
                .formatted(day, day);
    }
}
