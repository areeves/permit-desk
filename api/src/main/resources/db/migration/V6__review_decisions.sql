alter table history_entry drop constraint history_entry_action_check;
alter table history_entry add constraint history_entry_action_check
    check (action in (
        'CREATED', 'SUBMITTED', 'ROUTED', 'WITHDRAWN',
        'REVIEW_APPROVED', 'REVIEW_REJECTED', 'CHANGES_REQUESTED', 'RESUBMITTED'));
alter table history_entry add column comment text;

alter table review add column comment text;

-- Goes up on each resubmission, so a decision made on an older copy can be refused.
alter table application add column revision integer not null default 1;

-- What an application said when changes were last requested.
create table reviewed_details (
    application_id      bigint  primary key references application (id),
    venue_id            bigint references venue (id),
    venue_park          boolean not null,
    setup_start         timestamptz,
    event_start         timestamptz,
    event_end           timestamptz,
    teardown_end        timestamptz,
    expected_attendance integer,
    road_closure        boolean not null,
    alcohol             boolean not null,
    food_vendors        boolean not null,
    tents               boolean not null,
    open_flame          boolean not null
);
