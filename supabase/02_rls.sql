-- =============================================================================
-- Andarí · 02_rls.sql
-- Row Level Security. Requiere 01_esquema.sql.
-- Reglas:
--   * Catálogo (productos, variantes) legible por todos; escritura solo VENDEDOR.
--   * Favoritos y pedidos: cada usuario ve solo los suyos; el VENDEDOR ve todos los pedidos.
--   * Los pedidos se crean solo con la función confirmar_pedido (03_funciones.sql).
--   * Nadie cambia su propio rol desde la app.
-- =============================================================================

-- ---------- Función auxiliar ----------
-- security definer: lee usuarios sin pasar por su RLS (evita recursión en las políticas).
create function public.es_vendedor()
returns boolean
language sql
stable
security definer
set search_path = ''
as $$
    select exists (
        select 1 from public.usuarios
        where id = (select auth.uid()) and rol = 'VENDEDOR'
    );
$$;

revoke execute on function public.es_vendedor() from public;
grant execute on function public.es_vendedor() to anon, authenticated;

-- ---------- Activar RLS ----------
alter table public.usuarios     enable row level security;
alter table public.productos    enable row level security;
alter table public.variantes    enable row level security;
alter table public.favoritos    enable row level security;
alter table public.pedidos      enable row level security;
alter table public.pedido_items enable row level security;

-- ---------- usuarios ----------
create policy "usuarios: ver el propio perfil o todos si es vendedor"
    on public.usuarios for select to authenticated
    using (id = (select auth.uid()) or (select public.es_vendedor()));

create policy "usuarios: editar el propio perfil"
    on public.usuarios for update to authenticated
    using (id = (select auth.uid()))
    with check (id = (select auth.uid()));

-- Desde la app solo se puede cambiar el nombre (el rol y el correo no).
revoke insert, update, delete on public.usuarios from anon, authenticated;
grant update (nombre) on public.usuarios to authenticated;

-- Segunda barrera: aunque alguien amplíe los permisos, el rol no cambia desde la app.
-- Desde el SQL Editor (sin sesión de usuario, auth.uid() es null) el admin sí puede asignar VENDEDOR.
create function public.impedir_cambio_de_rol()
returns trigger
language plpgsql
set search_path = ''
as $$
begin
    if new.rol is distinct from old.rol and (select auth.uid()) is not null then
        raise exception 'No se permite cambiar el rol desde la app';
    end if;
    return new;
end;
$$;

create trigger usuarios_impedir_cambio_de_rol
    before update on public.usuarios
    for each row execute function public.impedir_cambio_de_rol();

-- ---------- productos ----------
-- Todos ven los activos; el vendedor también ve los inactivos.
create policy "productos: lectura publica"
    on public.productos for select to anon, authenticated
    using (activo or (select public.es_vendedor()));

create policy "productos: alta solo vendedor"
    on public.productos for insert to authenticated
    with check ((select public.es_vendedor()));

create policy "productos: edicion solo vendedor"
    on public.productos for update to authenticated
    using ((select public.es_vendedor()))
    with check ((select public.es_vendedor()));

create policy "productos: baja solo vendedor"
    on public.productos for delete to authenticated
    using ((select public.es_vendedor()));

-- ---------- variantes ----------
create policy "variantes: lectura publica"
    on public.variantes for select to anon, authenticated
    using (true);

create policy "variantes: alta solo vendedor"
    on public.variantes for insert to authenticated
    with check ((select public.es_vendedor()));

create policy "variantes: edicion solo vendedor"
    on public.variantes for update to authenticated
    using ((select public.es_vendedor()))
    with check ((select public.es_vendedor()));

create policy "variantes: baja solo vendedor"
    on public.variantes for delete to authenticated
    using ((select public.es_vendedor()));

-- ---------- favoritos (solo del dueño) ----------
create policy "favoritos: ver los propios"
    on public.favoritos for select to authenticated
    using (usuario_id = (select auth.uid()));

create policy "favoritos: agregar los propios"
    on public.favoritos for insert to authenticated
    with check (usuario_id = (select auth.uid()));

create policy "favoritos: editar los propios"
    on public.favoritos for update to authenticated
    using (usuario_id = (select auth.uid()))
    with check (usuario_id = (select auth.uid()));

create policy "favoritos: quitar los propios"
    on public.favoritos for delete to authenticated
    using (usuario_id = (select auth.uid()));

-- ---------- pedidos ----------
-- Sin política de INSERT: los clientes solo crean pedidos con confirmar_pedido().
create policy "pedidos: ver los propios o todos si es vendedor"
    on public.pedidos for select to authenticated
    using (cliente_id = (select auth.uid()) or (select public.es_vendedor()));

-- El vendedor actualiza pedidos (p. ej. el estado). Los clientes no.
create policy "pedidos: actualizar solo vendedor"
    on public.pedidos for update to authenticated
    using ((select public.es_vendedor()))
    with check ((select public.es_vendedor()));

revoke insert, delete on public.pedidos from anon, authenticated;
revoke update on public.pedidos from anon, authenticated;
grant update (estado) on public.pedidos to authenticated;

-- ---------- pedido_items ----------
create policy "pedido_items: ver los de mis pedidos o todos si es vendedor"
    on public.pedido_items for select to authenticated
    using (
        (select public.es_vendedor())
        or exists (
            select 1 from public.pedidos p
            where p.id = pedido_items.pedido_id and p.cliente_id = (select auth.uid())
        )
    );

revoke insert, update, delete on public.pedido_items from anon, authenticated;

-- La secuencia de números de pedido solo la usa confirmar_pedido().
revoke all on sequence public.pedidos_numero_seq from anon, authenticated;
