package kz.kbtu.roombook.room.web;

import kz.kbtu.roombook.TestUsers;
import kz.kbtu.roombook.common.DuplicateRoomException;
import kz.kbtu.roombook.config.SecurityConfig;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import kz.kbtu.roombook.common.NotFoundException;
import kz.kbtu.roombook.room.app.RoomCommand;
import kz.kbtu.roombook.room.app.RoomService;
import kz.kbtu.roombook.room.app.RoomView;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.hamcrest.Matchers.hasItem;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.http.MediaType.APPLICATION_PROBLEM_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(RoomController.class)
@Import({RoomApiMapperImpl.class, SecurityConfig.class, TestUsers.AdminByDefault.class})
class RoomControllerTest {

    @Autowired
    MockMvc mvc;
    @MockitoBean
    RoomService rooms;
    @MockitoBean
    JwtDecoder jwtDecoder;

    static RoomView room(long id) {
        return new RoomView(id, "Main", "501", 40);
    }

    @Test
    void postReturns201AndLocation() throws Exception {
        when(rooms.create(new RoomCommand("Main", "501", 40))).thenReturn(room(6));

        mvc.perform(post("/api/v1/rooms").contentType(APPLICATION_JSON)
                        .content("{\"building\":\"Main\",\"number\":\"501\",\"capacity\":40}"))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/v1/rooms/6"))
                .andExpect(jsonPath("$.id").value(6))
                .andExpect(jsonPath("$.building").value("Main"));
    }

    @Test
    void validationErrorHasProblemShape() throws Exception {
        mvc.perform(post("/api/v1/rooms").contentType(APPLICATION_JSON)
                        .content("{\"building\":\"\",\"number\":\"501\",\"capacity\":0}"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.errors[*].field", hasItem("capacity")))
                .andExpect(jsonPath("$.errors[*].field", hasItem("building")));
    }

    @Test
    void notFoundHasProblemShape() throws Exception {
        when(rooms.get(9L)).thenThrow(new NotFoundException("Room 9 not found"));

        mvc.perform(get("/api/v1/rooms/9"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Room 9 not found"));
    }

    @Test
    void duplicateIs409() throws Exception {
        when(rooms.create(any())).thenThrow(new DuplicateRoomException("Room Main-501 already exists"));

        mvc.perform(post("/api/v1/rooms").contentType(APPLICATION_JSON)
                        .content("{\"building\":\"Main\",\"number\":\"501\",\"capacity\":40}"))
                .andExpect(status().isConflict());
    }

    @Test
    void listIsPaged() throws Exception {
        when(rooms.list(any(), any(Pageable.class))).thenReturn(new PageImpl<>(List.of(room(1)), PageRequest.of(0, 20), 1));

        mvc.perform(get("/api/v1/rooms").param("building", "Main"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].number").value("501"))
                .andExpect(jsonPath("$.page.totalElements").value(1));
        verify(rooms).list(eq(new kz.kbtu.roombook.room.app.RoomFilter("Main", null)), any(Pageable.class));
    }

    @Test
    void deleteReturns204() throws Exception {
        mvc.perform(delete("/api/v1/rooms/1")).andExpect(status().isNoContent());
        verify(rooms).delete(1L);
    }

    @Test
    void wrongTypeIs400() throws Exception {
        mvc.perform(get("/api/v1/rooms/abc"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(APPLICATION_PROBLEM_JSON));
    }
}
