-- ============================================================================
-- Cuentas Claras — Esquema Supabase PostgreSQL + RLS + Índices para Delta Sync
-- Ejecuta este script una sola vez en el SQL Editor de tu proyecto Supabase.
-- ============================================================================

-- 1. Tabla de deudas (modo personal sin login, UUID generado en cliente, soft-delete y LWW updated_at)
create table if not exists public.debts (
    id uuid primary key,
    user_id uuid null references auth.users(id) on delete cascade,
    direction text not null default 'YO_DEBO' check (direction in ('YO_DEBO', 'ME_DEBEN')),
    category text not null check (category in ('PERSONA', 'INSTITUCION')),
    creditor_name text not null,
    title text not null default '',
    institution_type text null check (
        institution_type is null or
        institution_type in ('PRESTAMO_PERSONAL', 'TARJETA_CREDITO', 'MSI', 'CREDITO_AUTOMOTRIZ', 'OTRO')
    ),
    total_amount double precision not null check (total_amount > 0),
    interest_rate double precision null,
    total_installments integer null check (total_installments is null or total_installments > 0),
    cut_off_day integer null check (cut_off_day is null or cut_off_day between 1 and 31),
    payment_due_day integer null check (payment_due_day is null or payment_due_day between 1 and 31),
    start_date_millis bigint not null,
    due_date_millis bigint null,
    notes text not null default '',
    created_at_millis bigint not null,
    updated_at timestamptz not null default now(),
    deleted_at timestamptz null
);

-- 2. Tabla de abonos / pagos parciales (vinculada por UUID a debts)
create table if not exists public.payments (
    id uuid primary key,
    user_id uuid null references auth.users(id) on delete cascade,
    debt_id uuid not null references public.debts(id) on delete cascade,
    amount double precision not null check (amount > 0),
    payment_date_millis bigint not null,
    payment_method text not null check (payment_method in ('EFECTIVO', 'TRANSFERENCIA', 'TARJETA')),
    installment_number integer null check (installment_number is null or installment_number > 0),
    note text not null default '',
    created_at_millis bigint not null,
    updated_at timestamptz not null default now(),
    deleted_at timestamptz null
);

-- 3. Índices compuestos para Delta Pull ultra rápido O(log N) sin full-table scans
create index if not exists idx_debts_user_updated
    on public.debts (user_id, updated_at asc);

create index if not exists idx_payments_user_updated
    on public.payments (user_id, updated_at asc);

create index if not exists idx_payments_debt_id
    on public.payments (debt_id);

-- 4. Función de reloj del servidor para evitar skew entre dispositivos al sincronizar
--    Garantiza que cada upsert reciba al menos el mayor entre el timestamp cliente y now()
create or replace function public.enforce_monotonic_updated_at()
returns trigger
language plpgsql
as $$
begin
    if new.updated_at is null or new.updated_at < now() then
        new.updated_at := now();
    end if;
    return new;
end;
$$;

drop trigger if exists trg_debts_monotonic_updated_at on public.debts;
create trigger trg_debts_monotonic_updated_at
before insert or update on public.debts
for each row execute function public.enforce_monotonic_updated_at();

drop trigger if exists trg_payments_monotonic_updated_at on public.payments;
create trigger trg_payments_monotonic_updated_at
before insert or update on public.payments
for each row execute function public.enforce_monotonic_updated_at();

-- 5. Row Level Security (RLS) en modo personal sin login + Realtime
alter table public.debts enable row level security;
alter table public.payments enable row level security;

drop policy if exists "debts_select_own" on public.debts;
drop policy if exists "debts_insert_own" on public.debts;
drop policy if exists "debts_update_own" on public.debts;
drop policy if exists "debts_delete_own" on public.debts;
drop policy if exists "debts_personal_all" on public.debts;
create policy "debts_personal_all" on public.debts
    for all to anon, authenticated using (true) with check (true);

drop policy if exists "payments_select_own" on public.payments;
drop policy if exists "payments_insert_own" on public.payments;
drop policy if exists "payments_update_own" on public.payments;
drop policy if exists "payments_delete_own" on public.payments;
drop policy if exists "payments_personal_all" on public.payments;
create policy "payments_personal_all" on public.payments
    for all to anon, authenticated using (true) with check (true);

alter table public.debts replica identity full;
alter table public.payments replica identity full;

grant usage on schema public to anon, authenticated;
grant select, insert, update, delete on table public.debts to anon, authenticated;
grant select, insert, update, delete on table public.payments to anon, authenticated;
