package kz.kbtu.roombook.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import kz.kbtu.roombook.booking.web.dto.CreateBookingRequest;

public class TimeRangeValidator implements ConstraintValidator<ValidTimeRange, CreateBookingRequest> {

    @Override
    public boolean isValid(CreateBookingRequest r, ConstraintValidatorContext ctx) {
        return r.start() == null || r.end() == null || r.end().isAfter(r.start());
    }
}
