-- ============================================================================
-- Firoza Tracker — Migration 002: RLS Policies, Multi-Device RPCs & Realtime
-- Enforces strict tenant (shop_id) isolation and role/permission access rules
-- ============================================================================

-- Helper security-definer functions
create or replace function public.current_user_shop_id()
returns text
language sql
stable
security definer
set search_path = public
as $$
  select shop_id from public.user_profiles where id = auth.uid() limit 1;
$$;

create or replace function public.current_user_role()
returns text
language sql
stable
security definer
set search_path = public
as $$
  select role from public.user_profiles where id = auth.uid() limit 1;
$$;

create or replace function public.current_user_is_active()
returns boolean
language sql
stable
security definer
set search_path = public
as $$
  select coalesce((select is_active from public.user_profiles where id = auth.uid() limit 1), false);
$$;

create or replace function public.has_permission(perm_key text)
returns boolean
language plpgsql
stable
security definer
set search_path = public
as $$
declare
  u_role text;
  u_active boolean;
  u_perms jsonb;
  override_val text;
begin
  select role, is_active, permissions
    into u_role, u_active, u_perms
  from public.user_profiles
  where id = auth.uid();

  if not coalesce(u_active, false) then
    return false;
  end if;

  if u_role = 'OWNER' then
    return true;
  end if;

  override_val := u_perms ->> perm_key;
  if override_val = 'true' then
    return true;
  elsif override_val = 'false' then
    return false;
  end if;

  if u_role = 'MANAGER' then
    return perm_key not in ('MANAGE_STAFF_ROLES', 'ADMIN_DASHBOARD');
  elsif u_role = 'STAFF' then
    return perm_key in ('MANAGE_SALES', 'MANAGE_STOCK', 'MANAGE_CUSTOMERS', 'USE_SCANNER');
  elsif u_role = 'RETAILER' then
    return perm_key in ('USE_SCANNER');
  end if;

  return false;
end;
$$;

-- RPC 1: Create new Shop Workspace & register signed-in user as OWNER (Admin)
create or replace function public.create_shop_and_claim_owner(
  p_shop_name text default 'Firoza Enterprise',
  p_owner_name text default '',
  p_phone text default '',
  p_active_month text default 'চলতি মাস',
  p_device_tag text default ''
)
returns jsonb
language plpgsql
security definer
set search_path = public
as $$
declare
  v_uid uuid := auth.uid();
  v_email text;
  v_existing_shop text;
  v_existing_name text;
  v_existing_code text;
  v_existing_role text;
  v_clean_shop_name text := coalesce(nullif(trim(p_shop_name), ''), 'Firoza Enterprise');
  v_shop_id text;
  v_join_code text;
begin
  if v_uid is null then
    raise exception 'Authentication required';
  end if;

  select email into v_email from auth.users where id = v_uid;

  select up.shop_id, s.name, s.join_code, up.role
    into v_existing_shop, v_existing_name, v_existing_code, v_existing_role
  from public.user_profiles up
  left join public.shops s on s.id = up.shop_id
  where up.id = v_uid;

  if v_existing_shop is not null then
    return jsonb_build_object(
      'shop_id', v_existing_shop,
      'shop_name', coalesce(v_existing_name, v_clean_shop_name),
      'join_code', coalesce(v_existing_code, ''),
      'role', coalesce(v_existing_role, 'OWNER')
    );
  end if;

  v_shop_id := 'shop_' || substr(replace(gen_random_uuid()::text, '-', ''), 1, 12);
  v_join_code := upper(substr(replace(gen_random_uuid()::text, '-', ''), 1, 6));

  insert into public.shops(id, name, owner_name, shop_phone, active_month, join_code, owner_user_id)
  values (v_shop_id, v_clean_shop_name, coalesce(trim(p_owner_name), ''), coalesce(trim(p_phone), ''), coalesce(nullif(trim(p_active_month), ''), 'চলতি মাস'), v_join_code, v_uid);

  insert into public.user_profiles(id, email, full_name, phone, shop_id, role, permissions, device_tag, is_active)
  values (v_uid, coalesce(v_email, ''), coalesce(nullif(trim(p_owner_name), ''), 'মালিক'), coalesce(trim(p_phone), ''), v_shop_id, 'OWNER', '{}'::jsonb, coalesce(trim(p_device_tag), ''), true);

  return jsonb_build_object(
    'shop_id', v_shop_id,
    'shop_name', v_clean_shop_name,
    'join_code', v_join_code,
    'role', 'OWNER'
  );
end;
$$;

-- RPC 2: Join existing Shop from another device using Join Code
create or replace function public.join_shop_by_code(
  p_join_code text,
  p_full_name text default '',
  p_phone text default '',
  p_device_tag text default ''
)
returns jsonb
language plpgsql
security definer
set search_path = public
as $$
declare
  v_uid uuid := auth.uid();
  v_email text;
  v_shop record;
  v_staff record;
  v_role text := 'STAFF';
  v_perms jsonb := '{}'::jsonb;
  v_brand text := '';
  v_branch text := '';
begin
  if v_uid is null then
    raise exception 'Authentication required';
  end if;

  select email into v_email from auth.users where id = v_uid;

  select * into v_shop from public.shops where upper(join_code) = upper(trim(p_join_code)) limit 1;
  if v_shop.id is null then
    raise exception 'সঠিক Shop Join Code পাওয়া যায়নি';
  end if;

  -- Check if pre-invited in staff_members by email
  select * into v_staff
  from public.staff_members
  where shop_id = v_shop.id and lower(email) = lower(coalesce(v_email, '')) and active = true
  limit 1;

  if v_staff.id is not null then
    v_role := v_staff.role;
    v_brand := v_staff.assigned_brand_id;
    v_branch := v_staff.branch_or_shop;
    if v_staff.permissions_json is not null and trim(v_staff.permissions_json) <> '' then
      begin
        v_perms := v_staff.permissions_json::jsonb;
      exception when others then
        v_perms := '{}'::jsonb;
      end;
    end if;
  end if;

  insert into public.user_profiles(id, email, full_name, phone, shop_id, role, permissions, assigned_brand_id, branch_or_shop, device_tag, is_active)
  values (
    v_uid,
    coalesce(v_email, ''),
    coalesce(nullif(trim(p_full_name), ''), v_staff.name, 'স্টাফ'),
    coalesce(nullif(trim(p_phone), ''), v_staff.phone, ''),
    v_shop.id,
    v_role,
    v_perms,
    v_brand,
    v_branch,
    coalesce(trim(p_device_tag), ''),
    true
  )
  on conflict (id) do update set
    shop_id = excluded.shop_id,
    full_name = excluded.full_name,
    role = excluded.role,
    permissions = excluded.permissions,
    assigned_brand_id = excluded.assigned_brand_id,
    branch_or_shop = excluded.branch_or_shop,
    device_tag = excluded.device_tag,
    is_active = true,
    updated_at = now();

  return jsonb_build_object(
    'shop_id', v_shop.id,
    'shop_name', v_shop.name,
    'join_code', v_shop.join_code,
    'role', v_role
  );
end;
$$;

-- RPC 3: Admin updates another team member's role, permissions, brand scope, or active status
create or replace function public.admin_update_member_access(
  p_target_user_id uuid,
  p_role text,
  p_permissions jsonb default '{}'::jsonb,
  p_assigned_brand_id text default '',
  p_branch_or_shop text default '',
  p_is_active boolean default true
)
returns void
language plpgsql
security definer
set search_path = public
as $$
declare
  v_admin_shop text := public.current_user_shop_id();
begin
  if public.current_user_role() <> 'OWNER' or not public.current_user_is_active() then
    raise exception 'শুধুমাত্র অ্যাডমিন (Owner) ইউজার রোল ও অ্যাক্সেস পরিবর্তন করতে পারবেন';
  end if;

  if p_role not in ('OWNER', 'MANAGER', 'STAFF', 'RETAILER') then
    raise exception 'Invalid role';
  end if;

  update public.user_profiles
  set role = p_role,
      permissions = coalesce(p_permissions, '{}'::jsonb),
      assigned_brand_id = coalesce(p_assigned_brand_id, ''),
      branch_or_shop = coalesce(p_branch_or_shop, ''),
      is_active = coalesce(p_is_active, true),
      updated_at = now()
  where id = p_target_user_id
    and shop_id = v_admin_shop;
end;
$$;

-- Enable RLS across all tables
alter table public.shops enable row level security;
alter table public.user_profiles enable row level security;
alter table public.brand_targets enable row level security;
alter table public.brand_policy_notes enable row level security;
alter table public.incentive_rules enable row level security;
alter table public.claims enable row level security;
alter table public.lifting_batches enable row level security;
alter table public.offer_actions enable row level security;
alter table public.daily_sales enable row level security;
alter table public.installment_sales enable row level security;
alter table public.settlement_receipts enable row level security;
alter table public.scan_history enable row level security;
alter table public.monthly_target_snapshots enable row level security;
alter table public.stock_items enable row level security;
alter table public.customer_profiles enable row level security;
alter table public.staff_members enable row level security;
alter table public.policy_documents enable row level security;
alter table public.bank_reconciliations enable row level security;
alter table public.reminders enable row level security;
alter table public.audit_logs enable row level security;
alter table public.cash_book_entries enable row level security;
alter table public.sync_tombstones enable row level security;

-- Shops policies
create policy shops_select on public.shops for select
  using (id = public.current_user_shop_id());
create policy shops_owner_update on public.shops for update
  using (id = public.current_user_shop_id() and public.current_user_role() = 'OWNER')
  with check (id = public.current_user_shop_id() and public.current_user_role() = 'OWNER');

-- User profiles policies
create policy user_profiles_select on public.user_profiles for select
  using (id = auth.uid() or (shop_id = public.current_user_shop_id() and public.current_user_is_active()));
create policy user_profiles_self_update on public.user_profiles for update
  using (id = auth.uid())
  with check (id = auth.uid() and role = (select role from public.user_profiles where id = auth.uid()));
create policy user_profiles_owner_manage on public.user_profiles for all
  using (shop_id = public.current_user_shop_id() and public.current_user_role() = 'OWNER')
  with check (shop_id = public.current_user_shop_id() and public.current_user_role() = 'OWNER');

-- Standard Shop Tenant Read Policy + Permission-checked Write Policies
create policy brand_targets_read on public.brand_targets for select
  using (shop_id = public.current_user_shop_id() and public.current_user_is_active());
create policy brand_targets_write on public.brand_targets for all
  using (shop_id = public.current_user_shop_id() and (public.has_permission('MANAGE_TARGETS') or public.has_permission('MANAGE_SALES')))
  with check (shop_id = public.current_user_shop_id() and (public.has_permission('MANAGE_TARGETS') or public.has_permission('MANAGE_SALES')));

create policy brand_policy_notes_read on public.brand_policy_notes for select
  using (shop_id = public.current_user_shop_id() and public.current_user_is_active());
create policy brand_policy_notes_write on public.brand_policy_notes for all
  using (shop_id = public.current_user_shop_id() and public.has_permission('MANAGE_POLICIES'))
  with check (shop_id = public.current_user_shop_id() and public.has_permission('MANAGE_POLICIES'));

create policy incentive_rules_read on public.incentive_rules for select
  using (shop_id = public.current_user_shop_id() and public.current_user_is_active());
create policy incentive_rules_write on public.incentive_rules for all
  using (shop_id = public.current_user_shop_id() and public.has_permission('MANAGE_CLAIMS_INCENTIVES'))
  with check (shop_id = public.current_user_shop_id() and public.has_permission('MANAGE_CLAIMS_INCENTIVES'));

create policy claims_read on public.claims for select
  using (shop_id = public.current_user_shop_id() and public.current_user_is_active());
create policy claims_write on public.claims for all
  using (shop_id = public.current_user_shop_id() and public.has_permission('MANAGE_CLAIMS_INCENTIVES'))
  with check (shop_id = public.current_user_shop_id() and public.has_permission('MANAGE_CLAIMS_INCENTIVES'));

create policy lifting_batches_read on public.lifting_batches for select
  using (shop_id = public.current_user_shop_id() and public.current_user_is_active());
create policy lifting_batches_write on public.lifting_batches for all
  using (shop_id = public.current_user_shop_id() and public.has_permission('MANAGE_LIFTINGS_ACTIONS'))
  with check (shop_id = public.current_user_shop_id() and public.has_permission('MANAGE_LIFTINGS_ACTIONS'));

create policy offer_actions_read on public.offer_actions for select
  using (shop_id = public.current_user_shop_id() and public.current_user_is_active());
create policy offer_actions_write on public.offer_actions for all
  using (shop_id = public.current_user_shop_id() and public.has_permission('MANAGE_LIFTINGS_ACTIONS'))
  with check (shop_id = public.current_user_shop_id() and public.has_permission('MANAGE_LIFTINGS_ACTIONS'));

create policy daily_sales_read on public.daily_sales for select
  using (shop_id = public.current_user_shop_id() and public.current_user_is_active());
create policy daily_sales_insert on public.daily_sales for insert
  with check (shop_id = public.current_user_shop_id() and public.has_permission('MANAGE_SALES'));
create policy daily_sales_update on public.daily_sales for update
  using (shop_id = public.current_user_shop_id() and public.has_permission('EDIT_DELETE_SALES'))
  with check (shop_id = public.current_user_shop_id() and public.has_permission('EDIT_DELETE_SALES'));
create policy daily_sales_delete on public.daily_sales for delete
  using (shop_id = public.current_user_shop_id() and public.has_permission('EDIT_DELETE_SALES'));

create policy installment_sales_read on public.installment_sales for select
  using (shop_id = public.current_user_shop_id() and public.current_user_is_active());
create policy installment_sales_insert on public.installment_sales for insert
  with check (shop_id = public.current_user_shop_id() and public.has_permission('MANAGE_SALES'));
create policy installment_sales_update on public.installment_sales for update
  using (shop_id = public.current_user_shop_id() and (public.has_permission('EDIT_DELETE_SALES') or public.has_permission('MANAGE_SALES')))
  with check (shop_id = public.current_user_shop_id() and (public.has_permission('EDIT_DELETE_SALES') or public.has_permission('MANAGE_SALES')));
create policy installment_sales_delete on public.installment_sales for delete
  using (shop_id = public.current_user_shop_id() and public.has_permission('EDIT_DELETE_SALES'));

create policy settlement_receipts_read on public.settlement_receipts for select
  using (shop_id = public.current_user_shop_id() and public.current_user_is_active());
create policy settlement_receipts_write on public.settlement_receipts for all
  using (shop_id = public.current_user_shop_id() and public.has_permission('MANAGE_SALES'))
  with check (shop_id = public.current_user_shop_id() and public.has_permission('MANAGE_SALES'));

create policy scan_history_read on public.scan_history for select
  using (shop_id = public.current_user_shop_id() and public.current_user_is_active());
create policy scan_history_write on public.scan_history for all
  using (shop_id = public.current_user_shop_id() and public.has_permission('USE_SCANNER'))
  with check (shop_id = public.current_user_shop_id() and public.has_permission('USE_SCANNER'));

create policy monthly_snapshots_read on public.monthly_target_snapshots for select
  using (shop_id = public.current_user_shop_id() and public.current_user_is_active());
create policy monthly_snapshots_write on public.monthly_target_snapshots for all
  using (shop_id = public.current_user_shop_id() and public.has_permission('MANAGE_TARGETS'))
  with check (shop_id = public.current_user_shop_id() and public.has_permission('MANAGE_TARGETS'));

create policy stock_items_read on public.stock_items for select
  using (shop_id = public.current_user_shop_id() and public.current_user_is_active());
create policy stock_items_upsert on public.stock_items for insert
  with check (shop_id = public.current_user_shop_id() and (public.has_permission('MANAGE_STOCK') or public.has_permission('MANAGE_SALES')));
create policy stock_items_update on public.stock_items for update
  using (shop_id = public.current_user_shop_id() and (public.has_permission('MANAGE_STOCK') or public.has_permission('MANAGE_SALES')))
  with check (shop_id = public.current_user_shop_id() and (public.has_permission('MANAGE_STOCK') or public.has_permission('MANAGE_SALES')));
create policy stock_items_delete on public.stock_items for delete
  using (shop_id = public.current_user_shop_id() and public.has_permission('DELETE_STOCK'));

create policy customer_profiles_read on public.customer_profiles for select
  using (shop_id = public.current_user_shop_id() and public.current_user_is_active());
create policy customer_profiles_write on public.customer_profiles for all
  using (shop_id = public.current_user_shop_id() and public.has_permission('MANAGE_CUSTOMERS'))
  with check (shop_id = public.current_user_shop_id() and public.has_permission('MANAGE_CUSTOMERS'));

create policy staff_members_read on public.staff_members for select
  using (shop_id = public.current_user_shop_id() and public.current_user_is_active());
create policy staff_members_write on public.staff_members for all
  using (shop_id = public.current_user_shop_id() and public.has_permission('MANAGE_STAFF_ROLES'))
  with check (shop_id = public.current_user_shop_id() and public.has_permission('MANAGE_STAFF_ROLES'));

create policy policy_documents_read on public.policy_documents for select
  using (shop_id = public.current_user_shop_id() and public.current_user_is_active());
create policy policy_documents_write on public.policy_documents for all
  using (shop_id = public.current_user_shop_id() and public.has_permission('MANAGE_POLICIES'))
  with check (shop_id = public.current_user_shop_id() and public.has_permission('MANAGE_POLICIES'));

create policy bank_reconciliations_read on public.bank_reconciliations for select
  using (shop_id = public.current_user_shop_id() and public.current_user_is_active());
create policy bank_reconciliations_write on public.bank_reconciliations for all
  using (shop_id = public.current_user_shop_id() and public.has_permission('MANAGE_BANK_RECONCILIATION'))
  with check (shop_id = public.current_user_shop_id() and public.has_permission('MANAGE_BANK_RECONCILIATION'));

create policy reminders_read on public.reminders for select
  using (shop_id = public.current_user_shop_id() and public.current_user_is_active());
create policy reminders_write on public.reminders for all
  using (shop_id = public.current_user_shop_id() and public.current_user_is_active())
  with check (shop_id = public.current_user_shop_id() and public.current_user_is_active());

create policy audit_logs_read on public.audit_logs for select
  using (shop_id = public.current_user_shop_id() and public.has_permission('VIEW_AUDIT_LOG'));
create policy audit_logs_insert on public.audit_logs for insert
  with check (shop_id = public.current_user_shop_id() and public.current_user_is_active());
create policy audit_logs_delete on public.audit_logs for delete
  using (shop_id = public.current_user_shop_id() and public.current_user_role() = 'OWNER');

create policy cash_book_entries_read on public.cash_book_entries for select
  using (shop_id = public.current_user_shop_id() and public.has_permission('VIEW_CASH_BOOK'));
create policy cash_book_entries_write on public.cash_book_entries for all
  using (shop_id = public.current_user_shop_id() and public.has_permission('MANAGE_CASH_BOOK'))
  with check (shop_id = public.current_user_shop_id() and public.has_permission('MANAGE_CASH_BOOK'));

create policy sync_tombstones_read on public.sync_tombstones for select
  using (shop_id = public.current_user_shop_id() and public.current_user_is_active());
create policy sync_tombstones_insert on public.sync_tombstones for insert
  with check (shop_id = public.current_user_shop_id() and public.current_user_is_active());

-- Enable Realtime broadcasts on core tables for multi-device instant sync
do $$
begin
  alter publication supabase_realtime add table
    public.shops,
    public.brand_targets,
    public.brand_policy_notes,
    public.daily_sales,
    public.installment_sales,
    public.settlement_receipts,
    public.stock_items,
    public.claims,
    public.incentive_rules,
    public.lifting_batches,
    public.offer_actions,
    public.scan_history,
    public.monthly_target_snapshots,
    public.customer_profiles,
    public.staff_members,
    public.policy_documents,
    public.bank_reconciliations,
    public.reminders,
    public.audit_logs,
    public.cash_book_entries,
    public.user_profiles,
    public.sync_tombstones;
exception when others then
  null;
end $$;
