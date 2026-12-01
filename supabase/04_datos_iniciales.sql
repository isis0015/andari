-- =============================================================================
-- Andarí · 04_datos_iniciales.sql
-- Los 12 productos del catálogo local actual + variantes (color 'Único', stock 10).
-- Requiere 01_esquema.sql. Se puede volver a ejecutar: no duplica (on conflict do nothing).
-- imagen_url queda en null: la app usa las imágenes locales por id de producto.
-- =============================================================================

insert into public.productos (id, nombre, categoria, descripcion, precio, imagen_url, activo) values
-- ---------- Dama ----------
('forro', 'Dama Forro de Colores Trenza', 'DAMA',
 'Huarache artesanal elaborado a mano por artesanos mexicanos. Hecho con piel genuina y de alta calidad con una suela comoda y duradera, ideal para el diario. El trensado colorido refleja nuestra tradición.',
 520, null, true),
('bordado', 'Dama Bordado Pulsera', 'DAMA',
 'Huarache artesanal elaborado a mano por artesanos mexicanos. Confeccionado en piel de alta calidad, con bordados florales y trenzado multicolor que resaltan nuestra tradición. Cómodo, duradero e ideal para el diario.',
 580, null, true),
('tacon', 'Dama Tacon Plataforma', 'DAMA',
 'Tacon con diseño elegante, elaborada con materiales de calidad y correas ajustables. Su plataforma con acabado trenzado brinda altura y comodidad, ideal para lucir un estilo moderno y sofisticado en cualquier ocasión.',
 450, null, true),
('esqueleto', 'Dama Esqueleto', 'DAMA',
 'Huarache artesanal elaborado a mano por artesanos mexicanos. Hecho con piel genuina y de alta calidad con una suela comoda y duradera, ideal para el diario. El trensado colorido refleja nuestra tradición.',
 590, null, true),

-- ---------- Caballero ----------
('cab_trenzado', 'Huarache Trenzado', 'CABALLERO',
 'Huarache color café con diseño trenzado y acabado artesanal que le brinda un estilo único. Ideal para complementar tus outfits casuales con un toque tradicional y elegante.',
 520, null, true),
('cab_vinipiel', 'Huarache tipo Sandalia Vinipiel', 'CABALLERO',
 'Sandalia tipo huarache en color café oscuro, elaborada con tiras de vinipiel entrelazadas. Su diseño moderno y versátil es perfecto para lucir un estilo casual en cualquier ocasión.',
 580, null, true),
('cab_cuero', 'Huarache de Cuero', 'CABALLERO',
 'Huarache en tono café con diseño de varias tiras y acabado clásico. Una opción práctica y atemporal para quienes buscan un calzado versátil que combine fácilmente con diferentes prendas.',
 450, null, true),
('cab_bordado', 'Huarache Sandalia con Bordado', 'CABALLERO',
 'Sandalia tipo huarache en tono beige con detalles bordados que resaltan su diseño artesanal. Ideal para quienes buscan un calzado original, con un toque tradicional y perfecto para los días cálidos.',
 590, null, true),

-- ---------- Niño ----------
('nino_suela_negra', 'Niño Forro Café con Suela Negra', 'NINO',
 'Huarache infantil en tonos café con detalles en beige y suela negra. Su diseño de tiras y ajuste con velcro brinda practicidad y un estilo casual, ideal para acompañar a los pequeños en sus actividades diarias.',
 420, null, true),
('nino_trenza', 'Unisex Forro Trenza', 'NINO',
 'Huarache unisex color café miel con diseño de tiras cruzadas y acabado trenzado. Su estilo moderno y versátil lo convierte en una excelente opción para complementar looks casuales durante los días cálidos.',
 480, null, true),
('nino_colores', 'Unisex Forro de Colores', 'NINO',
 'Huarache unisex con una combinación de tonos café, terracota y beige que le da un toque original. Su diseño de varias tiras y hebilla combina comodidad y estilo para el uso diario.',
 450, null, true),
-- TODO: en Figma la tarjeta del menú Niño dice $490 y el artículo $450. Se dejó 450 (igual que la app).
('nino_tonos_cafe', 'Unisex Forro en Tonos Café', 'NINO',
 'Huarache unisex en diferentes tonalidades de café, con detalles decorativos y hebilla lateral. Su diseño de tiras ofrece un estilo clásico y casual, ideal para quienes buscan un calzado versátil y fácil de combinar.',
 450, null, true)
on conflict (id) do nothing;

-- ---------- Variantes: color 'Único', stock 10 por talla ----------
-- Tallas: Dama 23-26, Caballero 25-28, Niño 10/12/14/16 (las mismas que muestra la app).
insert into public.variantes (producto_id, color, talla, stock)
select p.id, 'Único', t.talla, 10
from public.productos p
cross join lateral unnest(
    case p.categoria
        when 'DAMA'      then array[23, 24, 25, 26]
        when 'CABALLERO' then array[25, 26, 27, 28]
        when 'NINO'      then array[10, 12, 14, 16]
    end
) as t(talla)
where p.id in (
    'forro', 'bordado', 'tacon', 'esqueleto',
    'cab_trenzado', 'cab_vinipiel', 'cab_cuero', 'cab_bordado',
    'nino_suela_negra', 'nino_trenza', 'nino_colores', 'nino_tonos_cafe'
)
on conflict (producto_id, color, talla) do nothing;
