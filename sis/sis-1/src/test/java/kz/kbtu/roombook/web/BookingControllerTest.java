package kz.kbtu.roombook.web;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;

import static org.hamcrest.Matchers.endsWith;
import static org.hamcrest.Matchers.hasItem;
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
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class BookingControllerTest {

    static final LocalDate DAY = LocalDate.now().plusDays(7);

    @Autowired
    MockMvc mvc;

    static String booking(long roomId, int fromHour, int toHour) {
        return """
                {"roomId":%d,"organizer":"student@kbtu.kz","purpose":"Study group",
                 "start":"%sT%02d:00:00","end":"%sT%02d:00:00","attendees":5}"""
                .formatted(roomId, DAY, fromHour, DAY, toHour);
    }

    @Test
    void createBookingReturns201() throws Exception {
        mvc.perform(post("/api/v1/bookings").contentType(APPLICATION_JSON).content(booking(1, 10, 12)))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", endsWith("/api/v1/bookings/1")))
                .andExpect(jsonPath("$.status").value("CONFIRMED"))
                .andExpect(jsonPath("$.roomLabel").value("Main-501"));
    }

    @Test
    void getBookingAndListForRoom() throws Exception {
        mvc.perform(post("/api/v1/bookings").contentType(APPLICATION_JSON).content(booking(1, 10, 12)));
        mvc.perform(get("/api/v1/bookings/1")).andExpect(status().isOk()).andExpect(jsonPath("$.id").value(1));
        mvc.perform(get("/api/v1/bookings")).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1));
        mvc.perform(get("/api/v1/rooms/1/bookings")).andExpect(status().isOk()).andExpect(jsonPath("$[0].roomId").value(1));
        mvc.perform(get("/api/v1/rooms/2/bookings")).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void overlappingBookingReturns409WithConflictingId() throws Exception {
        mvc.perform(post("/api/v1/bookings").contentType(APPLICATION_JSON).content(booking(1, 10, 12)))
                .andExpect(status().isCreated());
        mvc.perform(post("/api/v1/bookings").contentType(APPLICATION_JSON).content(booking(1, 11, 13)))
                .andExpect(status().isConflict())
                .andExpect(content().contentTypeCompatibleWith(APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.conflictingBookingId").value(1));
    }

    @Test
    void createBookingWithInvertedSlotReturns400() throws Exception {
        mvc.perform(post("/api/v1/bookings").contentType(APPLICATION_JSON).content(booking(1, 12, 10)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[*].field", hasItem("createBookingRequest")));
    }

    @Test
    void createBookingInThePastReturns400() throws Exception {
        String past = booking(1, 10, 12).replace(DAY.toString(), "2020-01-01");
        mvc.perform(post("/api/v1/bookings").contentType(APPLICATION_JSON).content(past))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[*].field", hasItem("start")));
    }

    @Test
    void bookingForMissingRoomReturns404() throws Exception {
        mvc.perform(post("/api/v1/bookings").contentType(APPLICATION_JSON).content(booking(999, 10, 12)))
                .andExpect(status().isNotFound());
    }

    @Test
    void tooManyAttendeesReturns400() throws Exception {
        String big = booking(3, 10, 12).replace("\"attendees\":5", "\"attendees\":100");
        mvc.perform(post("/api/v1/bookings").contentType(APPLICATION_JSON).content(big))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.type").value("https://roombook.kbtu.kz/errors/business-rule"));
    }

    @Test
    void cancelBookingReturns200WithCancelledStatus() throws Exception {
        mvc.perform(post("/api/v1/bookings").contentType(APPLICATION_JSON).content(booking(1, 10, 12)));
        mvc.perform(patch("/api/v1/bookings/1").contentType(APPLICATION_JSON).content("{\"status\":\"CANCELLED\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));
    }

    @Test
    void invalidStatusValueReturns400() throws Exception {
        mvc.perform(post("/api/v1/bookings").contentType(APPLICATION_JSON).content(booking(1, 10, 12)));
        mvc.perform(patch("/api/v1/bookings/1").contentType(APPLICATION_JSON).content("{\"status\":\"APPROVED\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void deleteBookingReturns204() throws Exception {
        mvc.perform(post("/api/v1/bookings").contentType(APPLICATION_JSON).content(booking(1, 10, 12)));
        mvc.perform(delete("/api/v1/bookings/1")).andExpect(status().isNoContent());
        mvc.perform(delete("/api/v1/bookings/1")).andExpect(status().isNotFound());
    }
}
