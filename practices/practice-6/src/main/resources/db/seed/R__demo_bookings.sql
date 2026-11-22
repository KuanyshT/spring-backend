INSERT INTO bookings (id, room_id, organizer, purpose, starts_at, ends_at, attendees, status, created_at)
SELECT nextval('bookings_seq'), r.id, d.organizer, d.purpose,
       current_date + d.day_offset + d.starts, current_date + d.day_offset + d.ends,
       d.attendees, 'CONFIRMED', now()
FROM (VALUES
          ('Main', '501', 'student@kbtu.kz', 'Algorithms study group', 1, TIME '10:00', TIME '12:00', 8),
          ('Main', '502', 'club@kbtu.kz',    'Robotics club meeting',  2, TIME '15:00', TIME '17:00', 25),
          ('Tole bi', '105', 'ta@kbtu.kz',   'Spring office hours',    3, TIME '09:00', TIME '10:00', 4)
     ) AS d (building, number, organizer, purpose, day_offset, starts, ends, attendees)
JOIN rooms r ON r.building = d.building AND r.number = d.number
WHERE NOT EXISTS (SELECT 1 FROM bookings b WHERE b.purpose = d.purpose);
