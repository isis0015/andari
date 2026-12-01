-- =============================================================================
-- Andarí · 03_funciones.sql
-- confirmar_pedido: crea el pedido de forma transaccional. Requiere 01 y 02.
--
-- Llamada desde la app (RPC):
--   select * from public.confirmar_pedido(
--     '[{"producto_id":"forro","color":"Único","talla":24,"cantidad":2}]'::jsonb,
--     'Ana Pérez', '5512345678', 'Calle 1, Col. Centro, CDMX, CDMX, C.P. 01000', 'EFECTIVO'
--   );
--
-- Garantías:
--   * Usa auth.uid(): el pedido siempre es del usuario con sesión (no se recibe cliente_id).
--   * Precios y nombres salen de la base, no de la app.
--   * Bloquea las variantes con FOR UPDATE (en orden fijo para evitar deadlocks),
--     valida stock y lo descuenta. Si algo falla, no se guarda nada.
--   * Número 'AND-' || secuencia desde 1001. (Si una compra falla, ese número se
--     salta: las secuencias de Postgres no regresan.)
-- =============================================================================

create function public.confirmar_pedido(
    items     jsonb,
    nombre    text,
    telefono  text,
    direccion text,
    metodo    text
)
returns public.pedidos
language plpgsql
security definer
set search_path = ''
as $$
declare
    v_uid      uuid := auth.uid();
    v_metodo   public.metodo_pago;
    v_linea    record;
    v_total    numeric(10, 2) := 0;
    v_pedido   public.pedidos;
begin
    -- ---------- Validaciones de entrada ----------
    if v_uid is null then
        raise exception 'Debes iniciar sesión para comprar' using errcode = '28000';
    end if;

    if not exists (select 1 from public.usuarios where id = v_uid) then
        raise exception 'El usuario no tiene perfil' using errcode = 'P0002';
    end if;

    if items is null or jsonb_typeof(items) <> 'array' or jsonb_array_length(items) = 0 then
        raise exception 'El carrito está vacío' using errcode = '22023';
    end if;

    if coalesce(trim(confirmar_pedido.nombre), '') = ''
       or coalesce(trim(confirmar_pedido.telefono), '') = ''
       or coalesce(trim(confirmar_pedido.direccion), '') = '' then
        raise exception 'Faltan datos de envío (nombre, teléfono o dirección)' using errcode = '22023';
    end if;

    begin
        v_metodo := upper(trim(confirmar_pedido.metodo))::public.metodo_pago;
    exception when invalid_text_representation then
        raise exception 'Método de pago no válido: %', confirmar_pedido.metodo using errcode = '22023';
    end;

    -- ---------- Líneas del carrito (agrupa repetidos) ----------
    -- Tabla temporal que se borra al terminar la transacción.
    if to_regclass('pg_temp._lineas') is not null then
        drop table pg_temp._lineas;
    end if;
    create temporary table _lineas on commit drop as
    select e.producto_id, e.color, e.talla, sum(e.cantidad)::integer as cantidad
    from jsonb_to_recordset(confirmar_pedido.items)
         as e(producto_id text, color text, talla integer, cantidad integer)
    group by e.producto_id, e.color, e.talla;

    if exists (
        select 1 from pg_temp._lineas l
        where l.producto_id is null or l.color is null or l.talla is null
           or l.cantidad is null or l.cantidad <= 0
    ) then
        raise exception 'Hay artículos inválidos en el carrito' using errcode = '22023';
    end if;

    -- ---------- Todas las variantes deben existir y su producto estar activo ----------
    select l.producto_id, l.color, l.talla into v_linea
    from pg_temp._lineas l
    left join public.variantes v
           on v.producto_id = l.producto_id and v.color = l.color and v.talla = l.talla
    left join public.productos p
           on p.id = l.producto_id
    where v.id is null or p.activo is not true
    limit 1;

    if found then
        raise exception 'El producto % (color %, talla %) no está disponible',
            v_linea.producto_id, v_linea.color, v_linea.talla using errcode = 'P0002';
    end if;

    -- ---------- Bloquear variantes (orden fijo por id) y validar stock ----------
    for v_linea in
        select l.cantidad, v.id as variante_id, v.talla, v.stock,
               p.nombre as producto_nombre, p.precio
        from pg_temp._lineas l
        join public.variantes v
          on v.producto_id = l.producto_id and v.color = l.color and v.talla = l.talla
        join public.productos p
          on p.id = l.producto_id
        order by v.id
        for update of v
    loop
        if v_linea.stock < v_linea.cantidad then
            raise exception 'Stock insuficiente para % talla % (quedan %)',
                v_linea.producto_nombre, v_linea.talla, v_linea.stock using errcode = 'P0001';
        end if;

        v_total := v_total + v_linea.precio * v_linea.cantidad;
    end loop;

    -- ---------- Crear pedido ----------
    insert into public.pedidos (numero, cliente_id, estado, total, nombre, telefono, direccion, metodo_pago)
    values (
        'AND-' || nextval('public.pedidos_numero_seq'),
        v_uid,
        'PENDIENTE',
        v_total,
        trim(confirmar_pedido.nombre),
        trim(confirmar_pedido.telefono),
        trim(confirmar_pedido.direccion),
        v_metodo
    )
    returning * into v_pedido;

    -- ---------- Partidas (con copia de nombre y precio) ----------
    insert into public.pedido_items (pedido_id, producto_id, variante_id, nombre, color, talla, precio_unitario, cantidad)
    select v_pedido.id, l.producto_id, v.id, p.nombre, l.color, l.talla, p.precio, l.cantidad
    from pg_temp._lineas l
    join public.variantes v on v.producto_id = l.producto_id and v.color = l.color and v.talla = l.talla
    join public.productos p on p.id = l.producto_id;

    -- ---------- Descontar stock (las filas ya están bloqueadas) ----------
    update public.variantes v
    set stock = v.stock - l.cantidad
    from pg_temp._lineas l
    where v.producto_id = l.producto_id and v.color = l.color and v.talla = l.talla;

    return v_pedido;
end;
$$;

revoke execute on function public.confirmar_pedido(jsonb, text, text, text, text) from public, anon;
grant execute on function public.confirmar_pedido(jsonb, text, text, text, text) to authenticated;
