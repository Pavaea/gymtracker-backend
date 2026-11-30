alter table app_user
    add column demo boolean not null default false,
    add column created_at timestamp(6);
