create table app_user (
    id            bigint generated always as identity primary key,
    email         text not null unique,
    display_name  text not null,
    password_hash text not null,
    role          text not null check (role in ('APPLICANT', 'COORDINATOR', 'REVIEWER', 'ADMIN')),
    department_id bigint references department (id),
    constraint reviewer_has_department
        check ((role = 'REVIEWER') = (department_id is not null))
);
