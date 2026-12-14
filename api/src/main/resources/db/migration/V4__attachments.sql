create table attachment (
    id                bigint generated always as identity primary key,
    application_id    bigint      not null references application (id),
    kind              text        not null check (kind in (
        'INSURANCE_CERTIFICATE', 'SITE_PLAN', 'ROUTE_MAP')),
    original_filename text        not null,
    content_type      text        not null,
    size_bytes        bigint      not null check (size_bytes > 0),
    storage_key       text        not null unique,
    uploaded_at       timestamptz not null,
    uploaded_by       bigint      not null references app_user (id),
    unique (application_id, kind)
);
