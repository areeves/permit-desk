-- One row per application: the latest request for suggestions, which is also the job.
create table draft_suggestion (
    id             bigint generated always as identity primary key,
    application_id bigint      not null unique references application (id),
    status         text        not null check (status in ('PENDING', 'DONE', 'FAILED')),
    -- Cleared once the job finishes.
    description    text,
    time_zone      text        not null,
    created_at     timestamptz not null,
    suggestion     text,
    -- Comma-separated form fields that hold a suggestion nobody has checked yet.
    unchecked      text        not null default '',
    model          text,
    prompt_version text,
    latency_ms     bigint,
    input_tokens   integer,
    output_tokens  integer
);

create index draft_suggestion_pending_idx on draft_suggestion (id) where status = 'PENDING';
