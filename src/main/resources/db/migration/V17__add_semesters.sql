CREATE TABLE semesters
(
    id         UUID PRIMARY KEY,
    name       VARCHAR(50) UNIQUE                                 NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP NOT NULL
);

INSERT INTO semesters (id, name)
VALUES ('019ff6f0-0000-7000-8000-0000000000e1', 'Semester 1'),
       ('019ff6f0-0000-7000-8000-0000000000e2', 'Semester 2'),
       ('019ff6f0-0000-7000-8000-0000000000e3', 'Semester 3'),
       ('019ff6f0-0000-7000-8000-0000000000e4', 'Semester 4'),
       ('019ff6f0-0000-7000-8000-0000000000e5', 'Semester 5'),
       ('019ff6f0-0000-7000-8000-0000000000e6', 'Semester 6'),
       ('019ff6f0-0000-7000-8000-0000000000e7', 'Semester 7');

ALTER TABLE academic_groups
    ADD COLUMN semester_id UUID REFERENCES semesters (id) ON DELETE RESTRICT;

-- Groups that existed before semesters were introduced are assigned to the first semester.
UPDATE academic_groups
SET semester_id = '019ff6f0-0000-7000-8000-0000000000e1';

ALTER TABLE academic_groups
    ALTER COLUMN semester_id SET NOT NULL;

CREATE INDEX idx_academic_groups_semester ON academic_groups (semester_id);
