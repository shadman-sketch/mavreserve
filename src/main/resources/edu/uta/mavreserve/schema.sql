-- MavReserve: the 12 tables from the database diagram (third normal form).
-- Dialect: Apache Derby (embedded, standard SQL). The app runs this file once,
-- the first time it starts, then loads the demo data.

CREATE TABLE organizations (
    org_id  INT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name    VARCHAR(120) NOT NULL UNIQUE,
    status  VARCHAR(20)  NOT NULL DEFAULT 'active'
);

CREATE TABLE users (
    user_id        INT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    org_id         INT REFERENCES organizations(org_id),
    email          VARCHAR(120) NOT NULL UNIQUE,
    password_hash  VARCHAR(200) NOT NULL,
    full_name      VARCHAR(120) NOT NULL,
    phone          VARCHAR(30),
    role           VARCHAR(20)  NOT NULL CHECK (role IN ('student','officer','coordinator','admin')),
    status         VARCHAR(20)  NOT NULL DEFAULT 'active'
);

CREATE TABLE rooms (
    room_id         INT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name            VARCHAR(120) NOT NULL UNIQUE,
    building        VARCHAR(120) NOT NULL DEFAULT 'University Center',
    capacity        INT NOT NULL CHECK (capacity > 0),
    lead_time_days  INT NOT NULL DEFAULT 1,
    active          BOOLEAN NOT NULL DEFAULT TRUE
);

CREATE TABLE equipment (
    equipment_id  INT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name          VARCHAR(120) NOT NULL UNIQUE,
    category      VARCHAR(40)  NOT NULL
);

-- Join table: rooms M-N equipment, composite primary key.
CREATE TABLE room_equipment (
    room_id       INT NOT NULL REFERENCES rooms(room_id),
    equipment_id  INT NOT NULL REFERENCES equipment(equipment_id),
    PRIMARY KEY (room_id, equipment_id)
);

CREATE TABLE room_closures (
    closure_id  INT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    room_id     INT NOT NULL REFERENCES rooms(room_id),
    start_date  DATE NOT NULL,
    end_date    DATE NOT NULL,
    reason      VARCHAR(200)
);

CREATE TABLE reservations (
    reservation_id  INT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    requester_id    INT NOT NULL REFERENCES users(user_id),
    room_id         INT NOT NULL REFERENCES rooms(room_id),
    event_title     VARCHAR(120) NOT NULL,
    event_type      VARCHAR(40)  NOT NULL,
    attendance      INT NOT NULL CHECK (attendance > 0),
    start_time      TIMESTAMP NOT NULL,
    end_time        TIMESTAMP NOT NULL,
    status          VARCHAR(20) NOT NULL DEFAULT 'pending'
                    CHECK (status IN ('pending','approved','denied','cancelled')),
    created_at      TIMESTAMP NOT NULL,
    decided_at      TIMESTAMP,          -- needed for the turnaround report
    decision_note   VARCHAR(500),       -- needed for the written denial reason
    CHECK (end_time > start_time)
);
CREATE INDEX idx_res_room_time ON reservations(room_id, start_time, end_time);

CREATE TABLE setup_requests (
    setup_id         INT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    reservation_id   INT NOT NULL UNIQUE REFERENCES reservations(reservation_id),
    layout           VARCHAR(40),
    furniture        VARCHAR(200),
    av_equipment     VARCHAR(200),
    catering_vendor  VARCHAR(120),
    permit_doc_url   VARCHAR(300),
    crew_estimate    INT
);

CREATE TABLE work_orders (
    work_order_id     INT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    reservation_id    INT NOT NULL UNIQUE REFERENCES reservations(reservation_id),
    crew_assigned     VARCHAR(120),
    av_tech           VARCHAR(120),
    building_manager  VARCHAR(120),
    generated_at      TIMESTAMP NOT NULL
);

CREATE TABLE notifications (
    notification_id  INT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id          INT NOT NULL REFERENCES users(user_id),
    type             VARCHAR(40)  NOT NULL,
    channel          VARCHAR(20)  NOT NULL DEFAULT 'in_app',
    message          VARCHAR(500) NOT NULL,
    sent_at          TIMESTAMP NOT NULL
);

-- Created so the schema matches the diagram; the event feed is future work.
CREATE TABLE events (
    event_id        INT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    reservation_id  INT NOT NULL UNIQUE REFERENCES reservations(reservation_id),
    published_at    TIMESTAMP,
    capacity        INT
);

CREATE TABLE rsvps (
    rsvp_id        INT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    event_id       INT NOT NULL REFERENCES events(event_id),
    user_id        INT NOT NULL REFERENCES users(user_id),
    checked_in     BOOLEAN NOT NULL DEFAULT FALSE,
    check_in_time  TIMESTAMP,
    UNIQUE (event_id, user_id)
);
