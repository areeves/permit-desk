-- One row per application: the check of its current certificate of insurance, which is also the job.
create table certificate_check (
    id             bigint generated always as identity primary key,
    application_id bigint      not null unique references application (id),
    -- UNREADABLE: the file has no text to read, such as a scan or a photo.
    status         text        not null check (status in ('PENDING', 'DONE', 'FAILED', 'UNREADABLE')),
    created_at     timestamptz not null,
    -- What the model read, as JSON. Flags are worked out from it when it is shown, so they follow
    -- later edits to the application.
    details        text,
    model          text,
    prompt_version text,
    latency_ms     bigint,
    input_tokens   integer,
    output_tokens  integer
);

create index certificate_check_pending_idx on certificate_check (id) where status = 'PENDING';
