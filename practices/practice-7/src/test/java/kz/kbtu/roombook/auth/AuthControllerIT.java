package kz.kbtu.roombook.auth;

import kz.kbtu.roombook.TestcontainersConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.http.MediaType.APPLICATION_PROBLEM_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
class AuthControllerIT {

    @Autowired
    MockMvc mvc;
    @Autowired
    JwtDecoder decoder;
    @Autowired
    UserDetailsService users;
    @Autowired
    PasswordEncoder passwordEncoder;

    private static String credentials(String username, String password) {
        return "{\"username\":\"%s\",\"password\":\"%s\"}".formatted(username, password);
    }

    @Test
    void loginReturnsSignedJwtWithRolesAndShortExpiry() throws Exception {
        String body = mvc.perform(post("/api/auth/login").contentType(APPLICATION_JSON).content(credentials("admin@kbtu.kz", "admin123")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.expiresIn").value(900))
                .andReturn().getResponse().getContentAsString();
        String token = body.replaceAll(".*\"accessToken\":\"([^\"]+)\".*", "$1");

        var jwt = decoder.decode(token);

        assertThat(jwt.getSubject()).isEqualTo("admin@kbtu.kz");
        assertThat(jwt.getClaimAsStringList("roles")).containsExactly("ROLE_ADMIN");
        assertThat(jwt.getClaimAsString("iss")).isEqualTo("roombook");
        assertThat(Duration.between(jwt.getIssuedAt(), jwt.getExpiresAt())).isEqualTo(Duration.ofMinutes(15));
        assertThat(jwt.getHeaders()).containsEntry("alg", "RS256");
    }

    @Test
    void wrongPasswordAndUnknownUserGetTheSame401() throws Exception {
        String wrongPassword = mvc.perform(post("/api/auth/login").contentType(APPLICATION_JSON).content(credentials("admin@kbtu.kz", "nope")))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(APPLICATION_PROBLEM_JSON))
                .andReturn().getResponse().getContentAsString();
        String unknownUser = mvc.perform(post("/api/auth/login").contentType(APPLICATION_JSON).content(credentials("ghost@kbtu.kz", "nope")))
                .andExpect(status().isUnauthorized())
                .andReturn().getResponse().getContentAsString();

        assertThat(unknownUser).isEqualTo(wrongPassword);
        assertThat(wrongPassword).contains("Invalid username or password");
    }

    @Test
    void blankCredentialsAre400() throws Exception {
        mvc.perform(post("/api/auth/login").contentType(APPLICATION_JSON).content(credentials("", "")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void seededUsersHaveBcryptHashesAndRoles() {
        var admin = users.loadUserByUsername("admin@kbtu.kz");
        var student = users.loadUserByUsername("student@kbtu.kz");

        assertThat(admin.getAuthorities()).extracting(Object::toString).containsExactly("ROLE_ADMIN");
        assertThat(student.getAuthorities()).extracting(Object::toString).containsExactly("ROLE_STUDENT");
        assertThat(admin.getPassword()).startsWith("{bcrypt}$2a$10$");
        assertThat(passwordEncoder.matches("admin123", admin.getPassword())).isTrue();
        assertThatThrownBy(() -> users.loadUserByUsername("ghost@kbtu.kz")).isInstanceOf(UsernameNotFoundException.class);
    }
}
