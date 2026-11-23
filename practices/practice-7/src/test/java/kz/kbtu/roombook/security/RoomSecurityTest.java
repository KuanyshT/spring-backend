package kz.kbtu.roombook.security;

import kz.kbtu.roombook.config.SecurityConfig;
import kz.kbtu.roombook.room.app.RoomService;
import kz.kbtu.roombook.room.app.RoomView;
import kz.kbtu.roombook.room.web.RoomApiMapperImpl;
import kz.kbtu.roombook.room.web.RoomController;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.http.MediaType.APPLICATION_PROBLEM_JSON;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(RoomController.class)
@Import({SecurityConfig.class, RoomApiMapperImpl.class})
class RoomSecurityTest {

    @Autowired
    MockMvc mvc;
    @MockitoBean
    RoomService rooms;
    @MockitoBean
    JwtDecoder jwtDecoder;

    @Test
    void anonymousDeleteIs401WithProblemBody() throws Exception {
        mvc.perform(delete("/api/v1/rooms/7"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string("WWW-Authenticate", "Bearer"))
                .andExpect(content().contentTypeCompatibleWith(APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.instance").value("/api/v1/rooms/7"));
    }

    @Test
    void studentDeleteIs403WithProblemBody() throws Exception {
        mvc.perform(delete("/api/v1/rooms/7").with(jwt().authorities(new SimpleGrantedAuthority("ROLE_STUDENT"))))
                .andExpect(status().isForbidden())
                .andExpect(content().contentTypeCompatibleWith(APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(403));
    }

    @Test
    void adminDeleteIs204() throws Exception {
        mvc.perform(delete("/api/v1/rooms/7").with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN"))))
                .andExpect(status().isNoContent());
    }

    @Test
    void anonymousReadIsAllowed() throws Exception {
        mvc.perform(get("/api/v1/rooms/7")).andExpect(status().isOk());
    }

    @Test
    void anonymousCreateIs401() throws Exception {
        mvc.perform(post("/api/v1/rooms").contentType(APPLICATION_JSON)
                        .content("{\"building\":\"Main\",\"number\":\"1\",\"capacity\":5}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void studentCreateIsAllowed() throws Exception {
        when(rooms.create(any())).thenReturn(new RoomView(9, "Main", "1", 5));

        mvc.perform(post("/api/v1/rooms").contentType(APPLICATION_JSON)
                        .content("{\"building\":\"Main\",\"number\":\"1\",\"capacity\":5}")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_STUDENT"))))
                .andExpect(status().isCreated());
    }
}
