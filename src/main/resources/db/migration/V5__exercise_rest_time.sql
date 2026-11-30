create table exercise_rest_time (
    id           uuid primary key,
    app_user_id  uuid    not null references app_user (id) on delete cascade,
    exercise_id  uuid    not null references exercise (id) on delete cascade,
    rest_seconds integer not null check (rest_seconds between 0 and 900),
    unique (app_user_id, exercise_id)
);
