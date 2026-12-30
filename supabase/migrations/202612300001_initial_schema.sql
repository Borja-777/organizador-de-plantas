-- Esquema inicial para Bodega & Pedidos (offline-first Android + Siigo Nube)

create table if not exists public.categorias (
    id text primary key,
    nombre text not null,
    proveedor text not null default '',
    orden integer not null default 0,
    pasos_rapidos text not null default '1,6,12,24',
    activa boolean not null default true,
    updated_at timestamptz not null default now()
);

create table if not exists public.productos (
    id text primary key,
    siigo_id text unique,
    codigo_siigo text not null default '',
    nombre text not null,
    categoria_id text not null references public.categorias(id) on update cascade on delete restrict,
    stock_siigo double precision not null default 0,
    bodega_siigo text,
    unidad text not null default 'UND',
    activo boolean not null default true,
    orden_en_categoria integer not null default 0,
    siigo_synced_at timestamptz,
    updated_at timestamptz not null default now()
);

create index if not exists idx_productos_categoria on public.productos(categoria_id);
create index if not exists idx_productos_codigo_siigo on public.productos(codigo_siigo);

create table if not exists public.jornadas_pedido (
    id text primary key,
    titulo text not null,
    estado text not null default 'BORRADOR' check (estado in ('BORRADOR', 'ENVIADO', 'CERRADO')),
    creado_por text not null default '',
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now()
);

create table if not exists public.pedido_items (
    id text primary key,
    jornada_id text not null references public.jornadas_pedido(id) on delete cascade,
    producto_id text not null references public.productos(id) on delete cascade,
    inventario_fisico integer check (inventario_fisico is null or inventario_fisico >= 0),
    cantidad_pedida integer not null default 0 check (cantidad_pedida >= 0),
    cantidad_corregida integer check (cantidad_corregida is null or cantidad_corregida >= 0),
    verificado boolean not null default false,
    nota text not null default '',
    actualizado_por text not null default '',
    updated_at timestamptz not null default now(),
    unique (jornada_id, producto_id)
);

create index if not exists idx_pedido_items_jornada on public.pedido_items(jornada_id);
create index if not exists idx_pedido_items_producto on public.pedido_items(producto_id);

create table if not exists public.siigo_sync_logs (
    id bigserial primary key,
    status text not null,
    processed_count integer not null default 0,
    created_count integer not null default 0,
    updated_count integer not null default 0,
    warehouse_id text,
    error_message text,
    synced_at timestamptz not null default now()
);

-- Trigger automático para mantener updated_at en modificaciones
create or replace function public.set_updated_at()
returns trigger
language plpgsql
as $$
begin
    new.updated_at = now();
    return new;
end;
$$;

drop trigger if exists trg_categorias_updated_at on public.categorias;
create trigger trg_categorias_updated_at
before update on public.categorias
for each row execute function public.set_updated_at();

drop trigger if exists trg_productos_updated_at on public.productos;
create trigger trg_productos_updated_at
before update on public.productos
for each row execute function public.set_updated_at();

drop trigger if exists trg_jornadas_pedido_updated_at on public.jornadas_pedido;
create trigger trg_jornadas_pedido_updated_at
before update on public.jornadas_pedido
for each row execute function public.set_updated_at();

drop trigger if exists trg_pedido_items_updated_at on public.pedido_items;
create trigger trg_pedido_items_updated_at
before update on public.pedido_items
for each row execute function public.set_updated_at();

-- Row Level Security (RLS)
alter table public.categorias enable row level security;
alter table public.productos enable row level security;
alter table public.jornadas_pedido enable row level security;
alter table public.pedido_items enable row level security;
alter table public.siigo_sync_logs enable row level security;

-- Políticas para usuarios autenticados (Yenci, Emmanuel y teléfono del negocio).
-- Nota: Si pruebas inicialmente solo con anon key sin sesión de Supabase Auth,
-- revisa supabase/README.md antes de abrir acceso temporal.
drop policy if exists "categorias_authenticated_all" on public.categorias;
create policy "categorias_authenticated_all" on public.categorias
    for all to authenticated using (true) with check (true);

drop policy if exists "productos_authenticated_all" on public.productos;
create policy "productos_authenticated_all" on public.productos
    for all to authenticated using (true) with check (true);

drop policy if exists "jornadas_authenticated_all" on public.jornadas_pedido;
create policy "jornadas_authenticated_all" on public.jornadas_pedido
    for all to authenticated using (true) with check (true);

drop policy if exists "pedido_items_authenticated_all" on public.pedido_items;
create policy "pedido_items_authenticated_all" on public.pedido_items
    for all to authenticated using (true) with check (true);

drop policy if exists "siigo_sync_logs_authenticated_read" on public.siigo_sync_logs;
create policy "siigo_sync_logs_authenticated_read" on public.siigo_sync_logs
    for select to authenticated using (true);

-- Publicación Realtime para sincronización entre dispositivos
do $$
begin
    alter publication supabase_realtime add table public.pedido_items;
exception when duplicate_object then null;
end $$;

do $$
begin
    alter publication supabase_realtime add table public.jornadas_pedido;
exception when duplicate_object then null;
end $$;

do $$
begin
    alter publication supabase_realtime add table public.productos;
exception when duplicate_object then null;
end $$;
