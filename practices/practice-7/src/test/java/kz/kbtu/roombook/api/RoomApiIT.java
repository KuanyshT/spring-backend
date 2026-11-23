package kz.kbtu.roombook.api;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import kz.kbtu.roombook.TestUsers;
import kz.kbtu.roombook.TestcontainersConfiguration;
import org.springframework.context.annotation.Import;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.hamcrest.Matchers.hasItem;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.http.MediaType.APPLICATION_PROBLEM_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import({TestcontainersConfiguration.class, TestUsers.AdminByDefault.class})
@Transactional
class RoomApiIT {

    @Autowired
    MockMvc mvc;

    static String room(String building, String number, int capacity) {
        return """
                {"building":"%s","number":"%s","capacity":%d}""".formatted(building, number, capacity);
    }

    long createRoom(String building, String number) throws Exception {
        MvcResult res = mvc.perform(post("/api/v1/rooms").contentType(APPLICATION_JSON).content(room(building, number, 30)))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", org.hamcrest.Matchers.startsWith("/api/v1/rooms/")))
                .andReturn();
        String location = res.getResponse().getHeader("Location");
        return Long.parseLong(location.substring(location.lastIndexOf('/') + 1));
    }

    @Test
    void createRoomReturns201WithLocation() throws Exception {
        long id = createRoom("Main", "777");
        mvc.perform(get("/api/v1/rooms/" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.number").value("777"));
    }

    @Test
    void listRoomsFiltersByBuildingAndCapacity() throws Exception {
        mvc.perform(get("/api/v1/rooms").param("building", "main").param("minCapacity", "50"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].number").value("502"));
    }

    @Test
    void listRoomsFiltersByBuildingOnly() throws Exception {
        mvc.perform(get("/api/v1/rooms").param("building", "Tole bi"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page.totalElements").value(2));
    }

    @Test
    void listRoomsIsPagedAndSorted() throws Exception {
        mvc.perform(get("/api/v1/rooms").param("size", "2").param("sort", "capacity,desc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(2))
                .andExpect(jsonPath("$.content[0].capacity").value(60))
                .andExpect(jsonPath("$.content[1].capacity").value(40))
                .andExpect(jsonPath("$.page.totalElements").value(5))
                .andExpect(jsonPath("$.page.totalPages").value(3));
    }

    @Test
    void unknownSortPropertyReturns400() throws Exception {
        mvc.perform(get("/api/v1/rooms").param("sort", "password"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(APPLICATION_PROBLEM_JSON));
    }

    @Test
    void listRoomsCapsPageSize() throws Exception {
        mvc.perform(get("/api/v1/rooms").param("size", "1000"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page.size").value(5));
    }

    @Test
    void getMissingRoomReturns404ProblemDetail() throws Exception {
        mvc.perform(get("/api/v1/rooms/999"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.type").value("https://roombook.kbtu.kz/errors/not-found"))
                .andExpect(jsonPath("$.instance").value("/api/v1/rooms/999"));
    }

    @Test
    void createRoomWithBlankBuildingReturns400() throws Exception {
        mvc.perform(post("/api/v1/rooms").contentType(APPLICATION_JSON).content(room("", "1", 0)))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.type").value("https://roombook.kbtu.kz/errors/validation"))
                .andExpect(jsonPath("$.errors[*].field", hasItem("building")))
                .andExpect(jsonPath("$.errors[*].field", hasItem("capacity")));
    }

    @Test
    void duplicateRoomReturns409() throws Exception {
        mvc.perform(post("/api/v1/rooms").contentType(APPLICATION_JSON).content(room("Main", "501", 10)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));
    }

    @Test
    void updateRoomReturns200() throws Exception {
        long id = createRoom("Main", "900");
        mvc.perform(put("/api/v1/rooms/" + id).contentType(APPLICATION_JSON).content(room("Main", "900", 99)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.capacity").value(99));
    }

    @Test
    void deleteRoomReturns204() throws Exception {
        long id = createRoom("Main", "901");
        mvc.perform(delete("/api/v1/rooms/" + id)).andExpect(status().isNoContent());
        mvc.perform(get("/api/v1/rooms/" + id)).andExpect(status().isNotFound());
    }

    @Test
    void deleteRoomWithBookingsReturns409() throws Exception {
        mvc.perform(post("/api/v1/bookings").contentType(APPLICATION_JSON).content(BookingApiIT.booking(1, 10, 12)))
                .andExpect(status().isCreated());
        mvc.perform(delete("/api/v1/rooms/1"))
                .andExpect(status().isConflict())
                .andExpect(content().contentTypeCompatibleWith(APPLICATION_PROBLEM_JSON));
    }

    @Test
    void nonNumericIdReturns400() throws Exception {
        mvc.perform(get("/api/v1/rooms/abc"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(APPLICATION_PROBLEM_JSON));
    }

    @Test
    void negativeIdReturns400() throws Exception {
        mvc.perform(get("/api/v1/rooms/-1"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(APPLICATION_PROBLEM_JSON));
    }

    @Test
    void malformedJsonReturns400() throws Exception {
        mvc.perform(post("/api/v1/rooms").contentType(APPLICATION_JSON).content("{\"building\":"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(APPLICATION_PROBLEM_JSON));
    }
}
