-- =============================================================================
-- Andarí · 06_permisos.sql
-- Permisos básicos de las tablas para la app. Requiere 01, 02 y 03 (no depende de 05).
-- Se puede volver a ejecutar sin errores.
--
-- Por qué hace falta: hay proyectos de Supabase que NO dan permisos automáticos a las tablas
-- nuevas. Sin esto la app recibe "permission denied for table ..." aunque exista RLS.
-- El permiso abre la puerta de la tabla; RLS (02_rls.sql) sigue decidiendo qué filas se ven o cambian.
-- =============================================================================

grant usage on schema public to anon, authenticated;

-- Catálogo: todos leen; escribir requiere sesión y además RLS exige ser VENDEDOR.
grant select on public.productos, public.variantes to anon, authenticated;
grant insert, update, delete on public.productos, public.variantes to authenticated;

-- Perfil: leer con sesión (RLS: el propio). Cambiar solo el nombre, nunca el rol.
grant select on public.usuarios to authenticated;
grant update (nombre) on public.usuarios to authenticated;

-- Favoritos: con sesión (RLS: solo los propios).
grant select, insert, update, delete on public.favoritos to authenticated;

-- Pedidos: leer con sesión (RLS: los propios o todos si es vendedor).
-- Se crean solo con confirmar_pedido(); el vendedor solo cambia el estado.
grant select on public.pedidos, public.pedido_items to authenticated;
grant update (estado) on public.pedidos to authenticated;
