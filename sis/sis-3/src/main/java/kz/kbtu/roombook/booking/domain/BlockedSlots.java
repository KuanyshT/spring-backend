package kz.kbtu.roombook.booking.domain;

import java.util.List;

public record BlockedSlots(List<BlockedTime> slots, boolean fromFallback) {

    public static BlockedSlots unavailable() {
        return new BlockedSlots(List.of(), true);
    }
}
