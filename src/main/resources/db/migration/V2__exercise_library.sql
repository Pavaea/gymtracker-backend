alter table exercise
    drop column category,
    drop column muscle_group,
    add column equipment        varchar(255) check (equipment in ('BARBELL', 'DUMBBELL', 'MACHINE', 'CABLE', 'BODYWEIGHT', 'EZ_BAR', 'KETTLEBELL', 'BAND', 'OTHER')),
    add column movement_pattern varchar(255) check (movement_pattern in ('SQUAT', 'HINGE', 'LUNGE', 'HORIZONTAL_PUSH', 'VERTICAL_PUSH', 'HORIZONTAL_PULL', 'VERTICAL_PULL', 'ISOLATION', 'CORE'));

create table exercise_primary_muscle (
    exercise_id uuid         not null references exercise (id) on delete cascade,
    muscle      varchar(255) not null,
    primary key (exercise_id, muscle)
);

create table exercise_secondary_muscle (
    exercise_id uuid         not null references exercise (id) on delete cascade,
    muscle      varchar(255) not null,
    primary key (exercise_id, muscle)
);
