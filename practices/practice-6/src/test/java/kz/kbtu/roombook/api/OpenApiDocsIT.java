package kz.kbtu.roombook.api;

import kz.kbtu.roombook.TestcontainersConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.hasKey;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
class OpenApiDocsIT {

    @Autowired
    MockMvc mvc;

    @Test
    void apiDocsDescribeEveryEndpointAndErrors() throws Exception {
        mvc.perform(get("/v3/api-docs/v1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.info.title").value("RoomBook API"))
                .andExpect(jsonPath("$.paths", hasKey("/api/v1/rooms")))
                .andExpect(jsonPath("$.paths", hasKey("/api/v1/rooms/{id}")))
                .andExpect(jsonPath("$.paths", hasKey("/api/v1/rooms/{id}/bookings")))
                .andExpect(jsonPath("$.paths", hasKey("/api/v1/rooms/{id}/blocked-slots")))
                .andExpect(jsonPath("$.paths", hasKey("/api/v1/bookings")))
                .andExpect(jsonPath("$.paths", hasKey("/api/v1/bookings/{id}")))
                .andExpect(jsonPath("$.paths['/api/v1/bookings'].post.responses", hasKey("409")))
                .andExpect(jsonPath("$.paths['/api/v1/bookings'].post.responses", hasKey("400")))
                .andExpect(jsonPath("$.paths['/api/v1/rooms/{id}'].get.responses", hasKey("404")))
                .andExpect(jsonPath("$.paths['/api/v1/bookings'].post.responses['409'].content['application/problem+json'].schema.$ref")
                        .value("#/components/schemas/ProblemDetail"))
                .andExpect(jsonPath("$.components.schemas", hasKey("ProblemDetail")));
    }

    @Test
    void swaggerUiIsServed() throws Exception {
        mvc.perform(get("/swagger-ui/index.html")).andExpect(status().isOk());
    }
}
