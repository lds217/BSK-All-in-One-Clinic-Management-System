-- Structure of the production database (tables only, no data). Address tables are left out.
CREATE TABLE Clinic
(
    name    varchar(50),
    address varchar(150),
    phone   varchar(11)
, prefix TEXT);

CREATE TABLE "OrderItem"
(
    prescription_id  INTEGER
        references MedicineOrder (prescription_id),
    order_item_id    INTEGER
        primary key autoincrement,
    med_id           INTEGER not null
        references Medicine,
    quantity_ordered INTEGER not null,
    dosage           TEXT,
    duration         TEXT,
    price_per_unit   DECIMAL(10, 2),
    total_price      DECIMAL(10, 2),
    checkup_id       integer
, notes TEXT);

CREATE TABLE "Customer"
(
    customer_id         INTEGER
        primary key autoincrement,
    customer_first_name TEXT   not null,
    customer_gender     TEXT     default 'KHÁC',
    customer_dob        BIGINT not null,
    customer_bloodtype  TEXT     default '',
    customer_number     TEXT   not null,
    customer_email      TEXT     default '',
    customer_address    TEXT     default '',
    insurance_info      TEXT,
    last_updated        DATETIME default CURRENT_TIMESTAMP,
    customer_last_name  TEXT   not null,
    cccd_ddcn           TEXT     default '',
    drive_url           TEXT     default '',
    drive_folder_id     TEXT     default ''
);

CREATE TABLE "CheckupTemplate"
(
    template_id     integer
        constraint CheckupTemplate_pk
            primary key autoincrement,
    template_gender TEXT    default 'Chung',
    template_name   TEXT    not null,
    template_title  TEXT    not null,
    photo_num       integer not null,
    print_type      TEXT,
    content         TEXT    not null,
    content1        TEXT,
    conclusion      TEXT,
    suggestion      TEXT,
    diagnosis       TEXT,
    visible         boolean default true,
    stt             integer default 0
);

CREATE TABLE "Checkup"
(
    checkup_date         BIGINT  default (CAST(strftime('%s', 'now') AS INTEGER) * 1000),
    checkup_id           INTEGER
        primary key autoincrement,
    customer_id          INTEGER not null
        references Customer (""),
    doctor_id            INTEGER not null
        references Doctor (""),
    checkup_Fee          decimal(10, 2),
    suggestion           TEXT    default '',
    diagnosis            TEXT    default '',
    prescription_id      TEXT,
    notes                TEXT    default '',
    status               TEXT    default '',
    checkup_type         TEXT    default '',
    conclusion           TEXT    default '',
    reCheckupDate        BIGINT  default '',
    customer_weight      DECIMAL default 0.0,
    customer_height      DECIMAL default 0,
    heart_beat           integer default 0,
    blood_pressure       TEXT    default '0/0',
    drive_url            TEXT    default '',
    drive_folder_id      TEXT    default '',
    doctor_ultrasound_id integer
        constraint Checkup_Doctor_doctor_id_fk
            references Doctor,
    queue_number         INTEGER
, remind_date BIGINT default '', shift boolean);

CREATE TABLE "MedicineOrder"
(
    datetime        date default current_date,
    prescription_id INTEGER
        primary key autoincrement,
    checkup_id      INTEGER
        references Checkup,
    customer_id     INTEGER not null
        references Customer,
    total_amount    DECIMAL(10, 2),
    payment_method  TEXT,
    status          TEXT default 'Pending',
    payment_status  TEXT default 'Unpaid',
    processed_by    INTEGER
        references User,
    notes           TEXT
);

CREATE TABLE "Service"
(
    service_id    INTEGER
        primary key autoincrement,
    service_name  TEXT,
    service_cost  DECIMAL(10, 2),
    prefered_note TEXT
, deleted Boolean default false);

CREATE TABLE "User"
(
    user_id      INTEGER
        primary key autoincrement,
    user_name    TEXT                               not null,
    last_name    TEXT,
    first_name   TEXT                               not null,
    password     text                               not null,
    last_updated DATETIME default current_timestamp not null,
    role_name    TEXT     default 'USER'            not null,
    deleted      BOOLEAN  default false,
    check (role_name IN ('ADMIN', 'USER'))
);

CREATE TABLE "Medicine"
(
    med_id            INTEGER
        primary key autoincrement,
    med_name          TEXT not null,
    med_company       TEXT,
    med_description   TEXT,
    med_unit          TEXT,
    med_selling_price decimal(10, 2),
    last_updated      DATETIME default CURRENT_TIMESTAMP,
    preferred_note    TEXT,
    supplement        boolean  default false,
    deleted           Boolean  default 0
, route TEXT);

CREATE TABLE "CheckupService"
(
    checkup_date date    default current_date,
    checkup_id   INTEGER
        references Checkup (""),
    service_id   INTEGER not null
        references Service (""),
    order_id     integer not null
        primary key autoincrement,
    quantity     INTEGER default 1,
    total_cost   DECIMAL(10, 2),
    status       TEXT,
    notes        TEXT    default ''
);

CREATE TABLE "DailyQueueCounter"
(
    date          DATE,
    current_count INTEGER default 0 not null,
    shift         boolean,
    primary key (date, shift)
);

CREATE TABLE "Doctor"
(
    doctor_id         INTEGER
        primary key autoincrement,
    doctor_last_name  TEXT not null,
    doctor_first_name TEXT not null,
    specialization    TEXT,
    contact_email     TEXT,
    contact_number    text,
    last_updated      DATETIME default CURRENT_TIMESTAMP,
    deleted           boolean  default false
);
