create table app_user (
    id            uuid primary key,
    username      varchar(255) not null unique,
    password_hash varchar(255) not null,
    role          varchar(255) not null check (role in ('USER', 'ADMIN'))
);

create table exercise (
    id           uuid primary key,
    name         varchar(255) not null unique,
    category     varchar(255),
    muscle_group varchar(255)
);

create table workout_session (
    id          uuid primary key,
    app_user_id uuid not null references app_user (id) on delete cascade,
    start_time  timestamp(6) not null,
    end_time    timestamp(6)
);

create table performed_exercise (
    id                 uuid primary key,
    workout_session_id uuid    not null references workout_session (id) on delete cascade,
    exercise_id        uuid    not null references exercise (id),
    order_in_session   integer not null
);

create table workout_set (
    id                    uuid primary key,
    performed_exercise_id uuid             not null references performed_exercise (id) on delete cascade,
    set_number            integer          not null,
    weight                double precision not null,
    reps                  integer          not null,
    rir                   integer
);

create index idx_workout_session_user on workout_session (app_user_id);
create index idx_performed_exercise_session on performed_exercise (workout_session_id);
create index idx_workout_set_performed_exercise on workout_set (performed_exercise_id);
