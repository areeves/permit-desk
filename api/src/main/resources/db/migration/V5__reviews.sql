alter table history_entry drop constraint history_entry_action_check;
alter table history_entry add constraint history_entry_action_check
    check (action in ('CREATED', 'SUBMITTED', 'ROUTED', 'WITHDRAWN'));

create table review (
    id             bigint generated always as identity primary key,
    application_id bigint      not null references application (id),
    department_id  bigint      not null references department (id),
    status         text        not null check (status in (
        'PENDING', 'APPROVED', 'REJECTED', 'CHANGES_REQUESTED')),
    created_at     timestamptz not null,
    unique (application_id, department_id)
);
