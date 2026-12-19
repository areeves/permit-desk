-- Earlier requests are kept, so an application can have many rows in each table. Each table is still
-- the job queue, and the newest row for an application is its current one. A row goes only when its
-- application does, which is what the cascade is for.

-- Draft suggestions. The description is kept now, as the text the model read.
alter table draft_suggestion drop constraint draft_suggestion_application_id_key;
alter table draft_suggestion drop constraint draft_suggestion_application_id_fkey;
alter table draft_suggestion
    add constraint draft_suggestion_application_id_fkey
    foreign key (application_id) references application (id) on delete cascade;
-- What the application held for each suggested field when a person checked it, as JSON. A field
-- that is not here was not checked, either because it matched what the application already held
-- or because it is still waiting.
alter table draft_suggestion add column accepted text not null default '{}';
create index draft_suggestion_application_idx on draft_suggestion (application_id, id);

-- Certificate checks. A check is retired when a newer certificate arrives or the certificate is
-- removed. Only one check per application is current.
alter table certificate_check drop constraint certificate_check_application_id_key;
alter table certificate_check drop constraint certificate_check_application_id_fkey;
alter table certificate_check
    add constraint certificate_check_application_id_fkey
    foreign key (application_id) references application (id) on delete cascade;
alter table certificate_check add column retired_at timestamptz;
-- The text read from the PDF, as the model saw it. Empty when the file had no text.
alter table certificate_check add column source_text text;
drop index certificate_check_pending_idx;
create index certificate_check_pending_idx
    on certificate_check (id) where status = 'PENDING' and retired_at is null;
create unique index certificate_check_current_idx
    on certificate_check (application_id) where retired_at is null;
create index certificate_check_application_idx on certificate_check (application_id, id);
