create table department (
    id   bigint generated always as identity primary key,
    code text not null unique,
    name text not null
);

create table venue (
    id      bigint generated always as identity primary key,
    name    text    not null unique,
    is_park boolean not null default false
);

insert into department (code, name) values
    ('POLICE', 'Police'),
    ('FIRE', 'Fire'),
    ('PARKS', 'Parks'),
    ('TRANSPORTATION', 'Transportation'),
    ('HEALTH', 'Health');

insert into venue (name, is_park) values
    ('Tower Green', true),
    ('Lakeside Park', true),
    ('Market Street', false),
    ('Civic Plaza', false);
