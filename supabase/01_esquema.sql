-- =============================================================================
-- Andarí · 01_esquema.sql
-- Tipos, tablas, secuencia e índices + trigger que crea el perfil al registrarse.
-- Orden de ejecución: 01_esquema -> 02_rls -> 03_funciones -> 04_datos_iniciales
-- Pensado para ejecutarse UNA vez en un proyecto nuevo (SQL Editor de Supabase).
-- =============================================================================

-- ---------- Tipos (mismos valores que los enums de Kotlin) ----------
create type public.rol_usuario        as enum ('CLIENTE', 'VENDEDOR');
create type public.categoria_producto as enum ('DAMA', 'CABALLERO', 'NINO');
create type public.estado_pedido      as enum ('PENDIENTE', 'PAGADO', 'ENVIADO', 'ENTREGADO', 'CANCELADO');
create type public.metodo_pago        as enum ('TARJETA', 'EFECTIVO', 'TRANSFERENCIA');

-- ---------- usuarios (perfil público de auth.users) ----------
create table public.usuarios (
    id        uuid primary key references auth.users (id) on delete cascade,
    nombre    text not null default '',
    correo    text,
    rol       public.rol_usuario not null default 'CLIENTE',
    creado_en timestamptz not null default now()
);

-- ---------- productos ----------
-- id es texto ('forro', 'cab_cuero', ...) para que coincida con los recursos locales de la app.
-- imagen_url null = la app usa la imagen local por id; con valor = imagen remota (Storage).
create table public.productos (
    id          text primary key,
    nombre      text not null,
    categoria   public.categoria_producto not null,
    descripcion text not null default '',
    precio      numeric(10, 2) not null check (precio >= 0),
    imagen_url  text,
    activo      boolean not null default true,
    creado_en   timestamptz not null default now()
);

-- ---------- variantes ----------
create table public.variantes (
    id          bigint generated always as identity primary key,
    producto_id text not null references public.productos (id) on delete cascade,
    color       text not null,
    talla       integer not null check (talla > 0),
    stock       integer not null default 0 check (stock >= 0),
    constraint variantes_producto_color_talla_unico unique (producto_id, color, talla)
);

-- ---------- favoritos ----------
create table public.favoritos (
    usuario_id  uuid not null references public.usuarios (id) on delete cascade,
    producto_id text not null references public.productos (id) on delete cascade,
    talla       integer,
    creado_en   timestamptz not null default now(),
    primary key (usuario_id, producto_id)
);

-- ---------- pedidos ----------
create sequence public.pedidos_numero_seq start with 1001;

create table public.pedidos (
    id          uuid primary key default gen_random_uuid(),
    numero      text not null unique,
    cliente_id  uuid not null references public.usuarios (id) on delete restrict,
    estado      public.estado_pedido not null default 'PENDIENTE',
    fecha       timestamptz not null default now(),
    total       numeric(10, 2) not null check (total >= 0),
    nombre      text not null,
    telefono    text not null,
    direccion   text not null,
    metodo_pago public.metodo_pago not null
);

-- ---------- pedido_items ----------
-- nombre/color/talla/precio se copian al comprar: el pedido no cambia si luego se edita el producto.
create table public.pedido_items (
    id              bigint generated always as identity primary key,
    pedido_id       uuid not null references public.pedidos (id) on delete cascade,
    producto_id     text references public.productos (id) on delete set null,
    variante_id     bigint references public.variantes (id) on delete set null,
    nombre          text not null,
    color           text not null,
    talla           integer not null,
    precio_unitario numeric(10, 2) not null check (precio_unitario >= 0),
    cantidad        integer not null check (cantidad > 0),
    subtotal        numeric(10, 2) generated always as (precio_unitario * cantidad) stored
);

-- ---------- Índices para llaves foráneas y filtros comunes ----------
create index productos_categoria_idx     on public.productos (categoria) where activo;
create index variantes_producto_idx      on public.variantes (producto_id);
create index favoritos_producto_idx      on public.favoritos (producto_id);
create index pedidos_cliente_idx         on public.pedidos (cliente_id, fecha desc);
create index pedido_items_pedido_idx     on public.pedido_items (pedido_id);
create index pedido_items_producto_idx   on public.pedido_items (producto_id);
create index pedido_items_variante_idx   on public.pedido_items (variante_id);

-- ---------- Perfil automático al registrarse ----------
-- El rol SIEMPRE nace como CLIENTE: no se lee de raw_user_meta_data porque el usuario
-- puede escribir ahí lo que quiera al registrarse.
create function public.crear_usuario_al_registrarse()
returns trigger
language plpgsql
security definer
set search_path = ''
as $$
begin
    insert into public.usuarios (id, nombre, correo)
    values (
        new.id,
        coalesce(new.raw_user_meta_data ->> 'full_name', new.raw_user_meta_data ->> 'name', ''),
        new.email
    )
    on conflict (id) do nothing;
    return new;
end;
$$;

create trigger al_registrarse
    after insert on auth.users
    for each row execute function public.crear_usuario_al_registrarse();
