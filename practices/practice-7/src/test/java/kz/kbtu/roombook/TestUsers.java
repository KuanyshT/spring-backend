package kz.kbtu.roombook;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.MockMvcBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

public final class TestUsers {

    public static final String STUDENT = "student@kbtu.kz";
    public static final String ADMIN = "admin@kbtu.kz";

    private TestUsers() {
    }

    private static MockMvcBuilderCustomizer as(String subject, String role) {
        return builder -> builder.defaultRequest(get("/").with(jwt()
                .jwt(j -> j.subject(subject))
                .authorities(new SimpleGrantedAuthority(role))));
    }

    @TestConfiguration(proxyBeanMethods = false)
    public static class AdminByDefault {

        @Bean
        MockMvcBuilderCustomizer adminByDefault() {
            return as(ADMIN, "ROLE_ADMIN");
        }
    }

    @TestConfiguration(proxyBeanMethods = false)
    public static class StudentByDefault {

        @Bean
        MockMvcBuilderCustomizer studentByDefault() {
            return as(STUDENT, "ROLE_STUDENT");
        }
    }
}
