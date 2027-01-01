INSERT INTO seats (seat_number, status, booked_by)
SELECT
    CHAR(65 + r.X) || s.X,
    'AVAILABLE',
    NULL
FROM SYSTEM_RANGE(0, 9) r
    CROSS JOIN SYSTEM_RANGE(1, 10) s;

/*
 -- with version column

 INSERT INTO seats (seat_number, status, booked_by, version)
 SELECT
     CHAR(65 + r.X) || s.X,
     'AVAILABLE',
     NULL,
     0
 FROM SYSTEM_RANGE(0, 9) r
     CROSS JOIN SYSTEM_RANGE(1, 10) s;
 */