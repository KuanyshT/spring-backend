package kz.kbtu.roombook.booking.web;

import kz.kbtu.roombook.TestUsers;
import kz.kbtu.roombook.booking.app.BookRoomCommand;
import kz.kbtu.roombook.config.SecurityConfig;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import kz.kbtu.roombook.booking.app.BookRoomService;
import kz.kbtu.roombook.booking.app.BookingQueryService;
import kz.kbtu.roombook.booking.domain.BlockedSlots;
import kz.kbtu.roombook.booking.domain.BlockedTime;
import kz.kbtu.roombook.booking.domain.Booking;
import kz.kbtu.roombook.booking.domain.BookingStatus;
import kz.kbtu.roombook.booking.domain.RoomRef;
import kz.kbtu.roombook.booking.domain.TimeSlot;
import kz.kbtu.roombook.common.BookingConflictException;
import kz.kbtu.roombook.common.NotFoundException;
import kz.kbtu.roombook.common.TimetableConflictException;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.http.MediaType.APPLICATION_PROBLEM_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = {BookingController.class, RoomBookingsController.class})
@Import({BookingApiMapperImpl.class, SecurityConfig.class, TestUsers.StudentByDefault.class})
class BookingControllerTest {

    static final LocalDate DAY = LocalDate.now().plusDays(7);
    static final RoomRef ROOM = new RoomRef(1L, "Main", "501", 40);

    @Autowired
    MockMvc mvc;
    @MockitoBean
    BookRoomService bookRoom;
    @MockitoBean
    BookingQueryService queries;
    @MockitoBean
    JwtDecoder jwtDecoder;

    static Booking booking(long id, BookingStatus status) {
        return new Booking(id, ROOM, "student@kbtu.kz", "Study group",
                new TimeSlot(DAY.atTime(10, 0), DAY.atTime(12, 0)), 5, status, Instant.parse("2026-11-23T04:00:00Z"));
    }

    static String body(int fromHour, int toHour) {
        return """
                {"roomId":1,"purpose":"Study group",
                 "start":"%sT%02d:00:00","end":"%sT%02d:00:00","attendees":5}"""
                .formatted(DAY, fromHour, DAY, toHour);
    }

    @Test
    void postReturns201AndMapsRequestToCommand() throws Exception {
        when(bookRoom.book(any())).thenReturn(booking(51, BookingStatus.CONFIRMED));

        mvc.perform(post("/api/v1/bookings").contentType(APPLICATION_JSON).content(body(10, 12)))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/v1/bookings/51"))
                .andExpect(jsonPath("$.id").value(51))
                .andExpect(jsonPath("$.roomId").value(1))
                .andExpect(jsonPath("$.roomLabel").value("Main-501"))
                .andExpect(jsonPath("$.start").value(DAY + "T10:00:00"))
                .andExpect(jsonPath("$.status").value("CONFIRMED"));

        var captor = ArgumentCaptor.forClass(BookRoomCommand.class);
        verify(bookRoom).book(captor.capture());
        assertThat(captor.getValue().roomId()).isEqualTo(1L);
        assertThat(captor.getValue().organizer()).isEqualTo(TestUsers.STUDENT);
        assertThat(captor.getValue().slot()).isEqualTo(new TimeSlot(DAY.atTime(10, 0), DAY.atTime(12, 0)));
    }

    @Test
    void validationErrorHasProblemShapeAndSkipsService() throws Exception {
        mvc.perform(post("/api/v1/bookings").contentType(APPLICATION_JSON).content(body(12, 10)))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.type").value("https://roombook.kbtu.kz/errors/validation"))
                .andExpect(jsonPath("$.title").value("Invalid request"))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.errors[*].field", hasItem("createBookingRequest")));
        verify(bookRoom, never()).book(any());
    }

    @Test
    void conflictCarriesConflictingBookingId() throws Exception {
        when(bookRoom.book(any())).thenThrow(new BookingConflictException(7L));

        mvc.perform(post("/api/v1/bookings").contentType(APPLICATION_JSON).content(body(10, 12)))
                .andExpect(status().isConflict())
                .andExpect(content().contentTypeCompatibleWith(APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.conflictingBookingId").value(7));
    }

    @Test
    void notFoundHasProblemShape() throws Exception {
        when(queries.get(9L)).thenThrow(new NotFoundException("Booking 9 not found"));

        mvc.perform(get("/api/v1/bookings/9"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.type").value("https://roombook.kbtu.kz/errors/not-found"))
                .andExpect(jsonPath("$.instance").value("/api/v1/bookings/9"));
    }

    @Test
    void listIsPaged() throws Exception {
        when(queries.list(any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(booking(1, BookingStatus.CONFIRMED)), PageRequest.of(0, 20), 1));

        mvc.perform(get("/api/v1/bookings"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(1))
                .andExpect(jsonPath("$.page.totalElements").value(1));
    }

    @Test
    void patchChangesStatus() throws Exception {
        when(bookRoom.changeStatus(1L, BookingStatus.CANCELLED)).thenReturn(booking(1, BookingStatus.CANCELLED));

        mvc.perform(patch("/api/v1/bookings/1").contentType(APPLICATION_JSON).content("{\"status\":\"CANCELLED\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));
    }

    @Test
    void blockedSlotsShowsSource() throws Exception {
        var pair = new BlockedTime(new TimeSlot(DAY.atTime(9, 0), DAY.atTime(9, 50)), "Algorithms");
        when(queries.blockedSlots(1L, DAY)).thenReturn(new BlockedSlots(List.of(pair), false));

        mvc.perform(get("/api/v1/rooms/1/blocked-slots").param("date", DAY.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.date").value(DAY.toString()))
                .andExpect(jsonPath("$.source").value("timetable"))
                .andExpect(jsonPath("$.slots[0].reason").value("Algorithms"))
                .andExpect(jsonPath("$.slots[0].start").value(DAY + "T09:00:00"));
    }

    @Test
    void blockedSlotsFallbackIsMarked() throws Exception {
        when(queries.blockedSlots(1L, DAY)).thenReturn(new BlockedSlots(List.of(), true));

        mvc.perform(get("/api/v1/rooms/1/blocked-slots").param("date", DAY.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.source").value("fallback"))
                .andExpect(jsonPath("$.slots.length()").value(0));
    }

    @Test
    void timetableConflictIs409() throws Exception {
        when(bookRoom.book(any())).thenThrow(new TimetableConflictException("Algorithms"));

        mvc.perform(post("/api/v1/bookings").contentType(APPLICATION_JSON).content(body(10, 12)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.type").value("https://roombook.kbtu.kz/errors/timetable-conflict"));
    }

    @Test
    void roomBookingsList() throws Exception {
        when(queries.forRoom(1L)).thenReturn(List.of(booking(1, BookingStatus.CONFIRMED)));

        mvc.perform(get("/api/v1/rooms/1/bookings"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].roomLabel").value("Main-501"));
    }
}
