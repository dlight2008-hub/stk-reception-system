CREATE TABLE event_activity (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    code VARCHAR(64) NOT NULL UNIQUE,
    name VARCHAR(128) NOT NULL,
    status VARCHAR(32) NOT NULL,
    start_date DATE NOT NULL,
    end_date DATE NOT NULL,
    description VARCHAR(500),
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
);

CREATE TABLE room (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    event_id BIGINT NOT NULL,
    room_no VARCHAR(32) NOT NULL,
    room_name VARCHAR(128) NOT NULL,
    capacity INT NOT NULL,
    category VARCHAR(32) NOT NULL,
    gender_policy VARCHAR(32) NOT NULL,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_room_event FOREIGN KEY (event_id) REFERENCES event_activity(id),
    CONSTRAINT uk_room_event_no UNIQUE (event_id, room_no)
);

CREATE TABLE bed (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    room_id BIGINT NOT NULL,
    bed_no VARCHAR(32) NOT NULL,
    sort_order INT NOT NULL,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_bed_room FOREIGN KEY (room_id) REFERENCES room(id),
    CONSTRAINT uk_bed_room_no UNIQUE (room_id, bed_no)
);

CREATE TABLE participant (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    event_id BIGINT NOT NULL,
    name VARCHAR(64) NOT NULL,
    gender VARCHAR(16) NOT NULL,
    category VARCHAR(32) NOT NULL,
    attend_start_date DATE NOT NULL,
    attend_end_date DATE NOT NULL,
    stay_nights INT NOT NULL,
    phone VARCHAR(32),
    notes VARCHAR(255),
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_participant_event FOREIGN KEY (event_id) REFERENCES event_activity(id)
);

CREATE TABLE stay_assignment (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    event_id BIGINT NOT NULL,
    participant_id BIGINT NOT NULL,
    room_id BIGINT NOT NULL,
    bed_id BIGINT NOT NULL,
    check_in_date DATE NOT NULL,
    check_out_date DATE NOT NULL,
    status VARCHAR(32) NOT NULL,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_assignment_event FOREIGN KEY (event_id) REFERENCES event_activity(id),
    CONSTRAINT fk_assignment_participant FOREIGN KEY (participant_id) REFERENCES participant(id),
    CONSTRAINT fk_assignment_room FOREIGN KEY (room_id) REFERENCES room(id),
    CONSTRAINT fk_assignment_bed FOREIGN KEY (bed_id) REFERENCES bed(id)
);

CREATE TABLE material_definition (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    event_id BIGINT NOT NULL,
    target_type VARCHAR(32) NOT NULL,
    target_code VARCHAR(64) NOT NULL,
    material_name VARCHAR(128) NOT NULL,
    unit_qty DECIMAL(10,2) NOT NULL,
    unit VARCHAR(32) NOT NULL,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_material_def_event FOREIGN KEY (event_id) REFERENCES event_activity(id)
);

CREATE TABLE material_stat_snapshot (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    event_id BIGINT NOT NULL,
    material_name VARCHAR(128) NOT NULL,
    total_qty DECIMAL(12,2) NOT NULL,
    unit VARCHAR(32) NOT NULL,
    stat_scope VARCHAR(32) NOT NULL,
    stat_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_material_stat_event FOREIGN KEY (event_id) REFERENCES event_activity(id)
);
