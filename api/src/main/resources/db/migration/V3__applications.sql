create table application (
    id                 bigint generated always as identity primary key,
    version            bigint      not null default 0,
    owner_id           bigint      not null references app_user (id),
    venue_id           bigint references venue (id),
    status             text        not null check (status in (
        'DRAFT', 'SUBMITTED', 'IN_REVIEW', 'CHANGES_REQUESTED',
        'APPROVED', 'REJECTED', 'ISSUED', 'WITHDRAWN')),
    event_name         text,
    event_type         text check (event_type in (
        'STREET_FAIR', 'RACE', 'FILM_SHOOT', 'PARADE', 'FESTIVAL', 'OTHER')),
    organizer_name     text,
    organizer_email    text,
    organizer_phone    text,
    setup_start        timestamptz,
    event_start        timestamptz,
    event_end          timestamptz,
    teardown_end       timestamptz,
    expected_attendance integer check (expected_attendance >= 0),
    road_closure       boolean     not null default false,
    alcohol            boolean     not null default false,
    food_vendors       boolean     not null default false,
    amplified_sound    boolean     not null default false,
    tents              boolean     not null default false,
    open_flame         boolean     not null default false,
    created_at         timestamptz not null,
    updated_at         timestamptz not null
);

create index application_owner_idx on application (owner_id);

create table history_entry (
    id             bigint generated always as identity primary key,
    application_id bigint      not null references application (id),
    occurred_at    timestamptz not null,
    actor_type     text        not null check (actor_type in ('PERSON', 'SYSTEM', 'AI')),
    actor_id       bigint references app_user (id),
    action         text        not null check (action in ('CREATED', 'SUBMITTED', 'WITHDRAWN')),
    from_status    text,
    to_status      text        not null
);

create index history_entry_application_idx on history_entry (application_id, occurred_at);
