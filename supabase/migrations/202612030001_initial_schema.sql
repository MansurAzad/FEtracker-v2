-- ============================================================================
-- Firoza Tracker — Migration 001: Multi-Device Core Schema & Sync Tables
-- Compatible with PostgreSQL 15+ / Supabase
-- ============================================================================

create extension if not exists pgcrypto;

-- Auto-update updated_at timestamp trigger function
create or replace function public.set_updated_at()
returns trigger
language plpgsql
as $$
begin
  new.updated_at = now();
  return new;
end;
$$;

-- 1. Shops / Workspaces (multi-device tenant root)
create table if not exists public.shops (
  id text primary key,
  name text not null default 'Firoza Enterprise',
  owner_name text not null default '',
  shop_phone text not null default '',
  active_month text not null default 'চলতি মাস',
  join_code text not null unique,
  owner_user_id uuid references auth.users(id) on delete set null,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

drop trigger if exists trg_shops_updated_at on public.shops;
create trigger trg_shops_updated_at
  before update on public.shops
  for each row execute function public.set_updated_at();

-- 2. User Profiles & Role-Based Access Rules (linked to Supabase Auth)
create table if not exists public.user_profiles (
  id uuid primary key references auth.users(id) on delete cascade,
  email text not null,
  full_name text not null default 'মালিক',
  phone text not null default '',
  shop_id text not null references public.shops(id) on delete cascade,
  role text not null default 'STAFF' check (role in ('OWNER', 'MANAGER', 'STAFF', 'RETAILER')),
  permissions jsonb not null default '{}'::jsonb,
  assigned_brand_id text not null default '',
  branch_or_shop text not null default '',
  device_tag text not null default '',
  is_active boolean not null default true,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

create index if not exists idx_user_profiles_shop_id on public.user_profiles(shop_id);
create index if not exists idx_user_profiles_email on public.user_profiles(lower(email));

drop trigger if exists trg_user_profiles_updated_at on public.user_profiles;
create trigger trg_user_profiles_updated_at
  before update on public.user_profiles
  for each row execute function public.set_updated_at();

-- 3. Brand Targets
create table if not exists public.brand_targets (
  id text primary key,
  shop_id text not null references public.shops(id) on delete cascade,
  brand_id text not null,
  target_qty integer not null default 0,
  achieved_qty integer not null default 0,
  target_amount double precision not null default 0.0,
  achieved_amount double precision not null default 0.0,
  month text not null default 'চলতি মাস',
  updated_by uuid references auth.users(id) on delete set null,
  updated_at timestamptz not null default now(),
  unique (shop_id, brand_id)
);

create index if not exists idx_brand_targets_shop on public.brand_targets(shop_id);
drop trigger if exists trg_brand_targets_updated_at on public.brand_targets;
create trigger trg_brand_targets_updated_at
  before update on public.brand_targets
  for each row execute function public.set_updated_at();

-- 4. Brand Policy Notes
create table if not exists public.brand_policy_notes (
  id text primary key,
  shop_id text not null references public.shops(id) on delete cascade,
  brand_id text not null,
  note text not null default '',
  updated_at_millis bigint not null default 0,
  updated_by uuid references auth.users(id) on delete set null,
  updated_at timestamptz not null default now(),
  unique (shop_id, brand_id)
);

create index if not exists idx_brand_policy_notes_shop on public.brand_policy_notes(shop_id);
drop trigger if exists trg_brand_policy_notes_updated_at on public.brand_policy_notes;
create trigger trg_brand_policy_notes_updated_at
  before update on public.brand_policy_notes
  for each row execute function public.set_updated_at();

-- 5. Incentive Rules
create table if not exists public.incentive_rules (
  id text primary key,
  shop_id text not null references public.shops(id) on delete cascade,
  brand_id text not null,
  title text not null,
  type text not null default 'retailer',
  amount_per_unit double precision not null default 0.0,
  period text not null default '',
  policy_note text not null default '',
  updated_by uuid references auth.users(id) on delete set null,
  updated_at timestamptz not null default now()
);

create index if not exists idx_incentive_rules_shop on public.incentive_rules(shop_id);
drop trigger if exists trg_incentive_rules_updated_at on public.incentive_rules;
create trigger trg_incentive_rules_updated_at
  before update on public.incentive_rules
  for each row execute function public.set_updated_at();

-- 6. Claims
create table if not exists public.claims (
  id text primary key,
  shop_id text not null references public.shops(id) on delete cascade,
  brand_id text not null,
  title text not null,
  amount double precision not null default 0.0,
  status text not null default 'pending',
  date text not null,
  updated_by uuid references auth.users(id) on delete set null,
  updated_at timestamptz not null default now()
);

create index if not exists idx_claims_shop on public.claims(shop_id);
drop trigger if exists trg_claims_updated_at on public.claims;
create trigger trg_claims_updated_at
  before update on public.claims
  for each row execute function public.set_updated_at();

-- 7. Lifting Batches
create table if not exists public.lifting_batches (
  id text primary key,
  shop_id text not null references public.shops(id) on delete cascade,
  brand_id text not null,
  title text not null,
  model_name text not null default '',
  supplier_name text not null default '',
  lifting_date text not null,
  lifted_qty integer not null default 1,
  unit_buy_price double precision not null default 0.0,
  total_buy_cost double precision not null default 0.0,
  extra_expense double precision not null default 0.0,
  instant_rebate double precision not null default 0.0,
  price_drop_loss double precision not null default 0.0,
  sold_qty_override integer not null default 0,
  direct_sales_revenue double precision not null default 0.0,
  claimed_bonus double precision not null default 0.0,
  action_id text not null default '',
  status text not null default 'active',
  note text not null default '',
  updated_by uuid references auth.users(id) on delete set null,
  updated_at timestamptz not null default now()
);

create index if not exists idx_lifting_batches_shop on public.lifting_batches(shop_id);
drop trigger if exists trg_lifting_batches_updated_at on public.lifting_batches;
create trigger trg_lifting_batches_updated_at
  before update on public.lifting_batches
  for each row execute function public.set_updated_at();

-- 8. Offer Actions
create table if not exists public.offer_actions (
  id text primary key,
  shop_id text not null references public.shops(id) on delete cascade,
  brand_id text not null,
  title text not null,
  category text not null default 'salesSlab',
  period_label text not null default '',
  start_date text not null,
  end_date text,
  target_qty integer not null default 0,
  achieved_qty_override integer not null default 0,
  target_amount double precision not null default 0.0,
  achieved_amount_override double precision not null default 0.0,
  expected_reward_amount double precision not null default 0.0,
  received_reward_amount double precision not null default 0.0,
  action_cost double precision not null default 0.0,
  status text not null default 'inProgress',
  what_happened_note text not null default '',
  updated_by uuid references auth.users(id) on delete set null,
  updated_at timestamptz not null default now()
);

create index if not exists idx_offer_actions_shop on public.offer_actions(shop_id);
drop trigger if exists trg_offer_actions_updated_at on public.offer_actions;
create trigger trg_offer_actions_updated_at
  before update on public.offer_actions
  for each row execute function public.set_updated_at();

-- 9. Daily Sales (Cash / MFS / Card / Multi-Product)
create table if not exists public.daily_sales (
  id text primary key,
  shop_id text not null references public.shops(id) on delete cascade,
  brand_id text not null,
  model text not null,
  imei text not null default '',
  quantity integer not null default 1,
  unit_price double precision not null default 0.0,
  total_amount double precision not null default 0.0,
  payment_method text not null default 'নগদ',
  customer_name text not null default '',
  customer_phone text not null default '',
  sale_date text not null,
  note text not null default '',
  cost_price double precision not null default 0.0,
  extra_cost double precision not null default 0.0,
  lifting_id text not null default '',
  synced_to_target boolean not null default true,
  updated_by uuid references auth.users(id) on delete set null,
  updated_at timestamptz not null default now()
);

create index if not exists idx_daily_sales_shop on public.daily_sales(shop_id);
create index if not exists idx_daily_sales_imei on public.daily_sales(shop_id, imei);
drop trigger if exists trg_daily_sales_updated_at on public.daily_sales;
create trigger trg_daily_sales_updated_at
  before update on public.daily_sales
  for each row execute function public.set_updated_at();

-- 10. Installment Sales
create table if not exists public.installment_sales (
  id text primary key,
  shop_id text not null references public.shops(id) on delete cascade,
  brand_id text not null,
  partner_id text not null,
  custom_partner_name text not null default '',
  customer_name text not null default '',
  customer_phone text not null default '',
  model text not null default '',
  imei text not null default '',
  sale_date text not null,
  cash_price double precision not null default 0.0,
  emi_price double precision not null default 0.0,
  down_payment double precision not null default 0.0,
  down_payment_method text not null default 'নগদ',
  tenure_months integer not null default 6,
  partner_application_id text not null default '',
  expected_settlement_date text,
  note text not null default '',
  cost_price double precision not null default 0.0,
  extra_cost double precision not null default 0.0,
  lifting_id text not null default '',
  synced_to_target boolean not null default true,
  updated_by uuid references auth.users(id) on delete set null,
  updated_at timestamptz not null default now()
);

create index if not exists idx_installment_sales_shop on public.installment_sales(shop_id);
create index if not exists idx_installment_sales_imei on public.installment_sales(shop_id, imei);
drop trigger if exists trg_installment_sales_updated_at on public.installment_sales;
create trigger trg_installment_sales_updated_at
  before update on public.installment_sales
  for each row execute function public.set_updated_at();

-- 11. Settlement Receipts
create table if not exists public.settlement_receipts (
  id text primary key,
  shop_id text not null references public.shops(id) on delete cascade,
  sale_id text not null references public.installment_sales(id) on delete cascade,
  amount double precision not null default 0.0,
  date text not null,
  bank_reference text not null default '',
  note text not null default '',
  updated_by uuid references auth.users(id) on delete set null,
  updated_at timestamptz not null default now()
);

create index if not exists idx_settlement_receipts_shop on public.settlement_receipts(shop_id);
create index if not exists idx_settlement_receipts_sale on public.settlement_receipts(sale_id);
drop trigger if exists trg_settlement_receipts_updated_at on public.settlement_receipts;
create trigger trg_settlement_receipts_updated_at
  before update on public.settlement_receipts
  for each row execute function public.set_updated_at();

-- 12. Scan History
create table if not exists public.scan_history (
  id text primary key,
  shop_id text not null references public.shops(id) on delete cascade,
  raw_value text not null,
  format_name text not null default '',
  semantic_type text not null default '',
  signal_name text not null default 'VALID',
  headline_bn text not null default '',
  detail_bn text not null default '',
  scanned_at bigint not null default 0,
  updated_by uuid references auth.users(id) on delete set null,
  updated_at timestamptz not null default now()
);

create index if not exists idx_scan_history_shop on public.scan_history(shop_id);
drop trigger if exists trg_scan_history_updated_at on public.scan_history;
create trigger trg_scan_history_updated_at
  before update on public.scan_history
  for each row execute function public.set_updated_at();

-- 13. Monthly Target Snapshots
create table if not exists public.monthly_target_snapshots (
  id text primary key,
  shop_id text not null references public.shops(id) on delete cascade,
  month_label text not null,
  brand_id text not null,
  target_qty integer not null default 0,
  achieved_qty integer not null default 0,
  target_amount double precision not null default 0.0,
  achieved_amount double precision not null default 0.0,
  archived_at bigint not null default 0,
  updated_by uuid references auth.users(id) on delete set null,
  updated_at timestamptz not null default now()
);

create index if not exists idx_monthly_snapshots_shop on public.monthly_target_snapshots(shop_id);
drop trigger if exists trg_monthly_snapshots_updated_at on public.monthly_target_snapshots;
create trigger trg_monthly_snapshots_updated_at
  before update on public.monthly_target_snapshots
  for each row execute function public.set_updated_at();

-- 14. Stock & IMEI Inventory
create table if not exists public.stock_items (
  id text primary key,
  shop_id text not null references public.shops(id) on delete cascade,
  brand_id text not null,
  model text not null,
  variant text not null default '',
  imei text not null default '',
  buy_price double precision not null default 0.0,
  lifting_id text not null default '',
  status text not null default 'inStock',
  sold_sale_id text not null default '',
  note text not null default '',
  added_at bigint not null default 0,
  sold_at bigint,
  updated_by uuid references auth.users(id) on delete set null,
  updated_at timestamptz not null default now()
);

create index if not exists idx_stock_items_shop on public.stock_items(shop_id);
create index if not exists idx_stock_items_imei on public.stock_items(shop_id, imei);
drop trigger if exists trg_stock_items_updated_at on public.stock_items;
create trigger trg_stock_items_updated_at
  before update on public.stock_items
  for each row execute function public.set_updated_at();

-- 15. Customer Profiles
create table if not exists public.customer_profiles (
  id text primary key,
  shop_id text not null references public.shops(id) on delete cascade,
  name text not null,
  phone text not null default '',
  address text not null default '',
  nid_or_id text not null default '',
  credit_note text not null default '',
  updated_at_millis bigint not null default 0,
  updated_by uuid references auth.users(id) on delete set null,
  updated_at timestamptz not null default now()
);

create index if not exists idx_customer_profiles_shop on public.customer_profiles(shop_id);
drop trigger if exists trg_customer_profiles_updated_at on public.customer_profiles;
create trigger trg_customer_profiles_updated_at
  before update on public.customer_profiles
  for each row execute function public.set_updated_at();

-- 16. Staff & Retailers (Admin Managed Directory + Granular Access Overrides)
create table if not exists public.staff_members (
  id text primary key,
  shop_id text not null references public.shops(id) on delete cascade,
  name text not null,
  phone text not null default '',
  email text not null default '',
  role text not null default 'STAFF' check (role in ('OWNER', 'MANAGER', 'STAFF', 'RETAILER')),
  branch_or_shop text not null default '',
  assigned_brand_id text not null default '',
  active boolean not null default true,
  note text not null default '',
  permissions_json text not null default '',
  device_tag text not null default '',
  created_at_millis bigint not null default 0,
  updated_by uuid references auth.users(id) on delete set null,
  updated_at timestamptz not null default now()
);

create index if not exists idx_staff_members_shop on public.staff_members(shop_id);
drop trigger if exists trg_staff_members_updated_at on public.staff_members;
create trigger trg_staff_members_updated_at
  before update on public.staff_members
  for each row execute function public.set_updated_at();

-- 17. Policy Store Documents
create table if not exists public.policy_documents (
  id text primary key,
  shop_id text not null references public.shops(id) on delete cascade,
  brand_id text not null default '',
  title text not null,
  category text not null default 'GENERAL',
  period text not null default '',
  content text not null default '',
  pinned boolean not null default false,
  updated_at_millis bigint not null default 0,
  updated_by uuid references auth.users(id) on delete set null,
  updated_at timestamptz not null default now()
);

create index if not exists idx_policy_documents_shop on public.policy_documents(shop_id);
drop trigger if exists trg_policy_documents_updated_at on public.policy_documents;
create trigger trg_policy_documents_updated_at
  before update on public.policy_documents
  for each row execute function public.set_updated_at();

-- 18. Bank Reconciliations
create table if not exists public.bank_reconciliations (
  id text primary key,
  shop_id text not null references public.shops(id) on delete cascade,
  source_type text not null default 'EMI_RECEIPT',
  source_id text not null default '',
  partner_or_bank text not null default '',
  bank_reference text not null default '',
  expected_amount double precision not null default 0.0,
  bank_amount double precision not null default 0.0,
  status text not null default 'PENDING',
  entry_date_millis bigint not null default 0,
  note text not null default '',
  updated_by uuid references auth.users(id) on delete set null,
  updated_at timestamptz not null default now()
);

create index if not exists idx_bank_reconciliations_shop on public.bank_reconciliations(shop_id);
drop trigger if exists trg_bank_reconciliations_updated_at on public.bank_reconciliations;
create trigger trg_bank_reconciliations_updated_at
  before update on public.bank_reconciliations
  for each row execute function public.set_updated_at();

-- 19. Reminders
create table if not exists public.reminders (
  id text primary key,
  shop_id text not null references public.shops(id) on delete cascade,
  title text not null,
  description text not null default '',
  category text not null default 'GENERAL',
  due_at bigint not null default 0,
  brand_id text not null default '',
  completed boolean not null default false,
  updated_by uuid references auth.users(id) on delete set null,
  updated_at timestamptz not null default now()
);

create index if not exists idx_reminders_shop on public.reminders(shop_id);
drop trigger if exists trg_reminders_updated_at on public.reminders;
create trigger trg_reminders_updated_at
  before update on public.reminders
  for each row execute function public.set_updated_at();

-- 20. Audit Logs (with multi-device actor/device tracking)
create table if not exists public.audit_logs (
  id text primary key,
  shop_id text not null references public.shops(id) on delete cascade,
  action_type text not null,
  entity_type text not null,
  entity_id text not null default '',
  summary text not null,
  actor_name text not null default '',
  actor_role text not null default '',
  created_at_millis bigint not null default 0,
  updated_by uuid references auth.users(id) on delete set null,
  updated_at timestamptz not null default now()
);

create index if not exists idx_audit_logs_shop on public.audit_logs(shop_id, created_at_millis desc);
drop trigger if exists trg_audit_logs_updated_at on public.audit_logs;
create trigger trg_audit_logs_updated_at
  before update on public.audit_logs
  for each row execute function public.set_updated_at();

-- 21. Cash Book Entries
create table if not exists public.cash_book_entries (
  id text primary key,
  shop_id text not null references public.shops(id) on delete cascade,
  type text not null default 'CASH_IN',
  category text not null default '',
  amount double precision not null default 0.0,
  payment_method text not null default 'নগদ',
  party_or_ref text not null default '',
  note text not null default '',
  entry_date_millis bigint not null default 0,
  updated_by uuid references auth.users(id) on delete set null,
  updated_at timestamptz not null default now()
);

create index if not exists idx_cash_book_entries_shop on public.cash_book_entries(shop_id);
drop trigger if exists trg_cash_book_entries_updated_at on public.cash_book_entries;
create trigger trg_cash_book_entries_updated_at
  before update on public.cash_book_entries
  for each row execute function public.set_updated_at();

-- 22. Sync Tombstones (propagates deletes across multiple devices)
create table if not exists public.sync_tombstones (
  id text primary key,
  shop_id text not null references public.shops(id) on delete cascade,
  table_name text not null,
  record_id text not null,
  deleted_by uuid references auth.users(id) on delete set null,
  deleted_at timestamptz not null default now()
);

create index if not exists idx_sync_tombstones_shop on public.sync_tombstones(shop_id, deleted_at desc);
