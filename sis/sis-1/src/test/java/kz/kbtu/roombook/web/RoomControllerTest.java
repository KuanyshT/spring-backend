package kz.kbtu.roombook.web;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.hamcrest.Matchers.endsWith;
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
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class RoomControllerTest {

    @Autowired
    MockMvc mvc;

    static String room(String building, String number, int capacity) {
        return """
                {"building":"%s","number":"%s","capacity":%d}""".formatted(building, number, capacity);
    }

    long createRoom(String building, String number) throws Exception {
        MvcResult res = mvc.perform(post("/api/v1/rooms").contentType(APPLICATION_JSON).content(room(building, number, 30)))
                .andExpect(status().isCreated()).andReturn();
        String location = res.getResponse().getHeader("Location");
        return Long.parseLong(location.substring(location.lastIndexOf('/') + 1));
    }

    @Test
    void createRoomReturns201WithLocation() throws Exception {
        mvc.perform(post("/api/v1/rooms").contentType(APPLICATION_JSON).content(room("Main", "777", 25)))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", endsWith("/api/v1/rooms/" + 4)))
                .andExpect(jsonPath("$.id").value(4))
                .andExpect(jsonPath("$.capacity").value(25));
    }

    @Test
    void listRoomsFiltersByBuilding() throws Exception {
        mvc.perform(get("/api/v1/rooms").param("building", "Main").param("minCapacity", "50"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].number").value("502"));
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
        mvc.perform(post("/api/v1/bookings").contentType(APPLICATION_JSON).content(BookingControllerTest.booking(1, 10, 12)))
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
