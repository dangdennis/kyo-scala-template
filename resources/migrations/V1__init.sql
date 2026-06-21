create extension if not exists pgcrypto;

-- Example domain table. Rename / reshape this for your app (e.g. `bills`,
-- `dockets`). Repos + the `Item` model in src/myapp/core/domain.scala mirror
-- these columns.
create table if not exists items (
  id uuid primary key default gen_random_uuid(),
  title text not null,
  body text,
  status text not null default 'draft',
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

create index if not exists items_created_at_idx on items (created_at desc);
