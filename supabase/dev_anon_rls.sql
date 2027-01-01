-- SOLO PARA PRUEBAS INTERNAS INICIALES (cuando la app se conecta solo con anon key sin Supabase Auth).
-- Para producción pública, elimina estas políticas y usa Supabase Auth (rol authenticated).

drop policy if exists "categorias_anon_all" on public.categorias;
create policy "categorias_anon_all" on public.categorias
    for all to anon using (true) with check (true);

drop policy if exists "productos_anon_all" on public.productos;
create policy "productos_anon_all" on public.productos
    for all to anon using (true) with check (true);

drop policy if exists "jornadas_anon_all" on public.jornadas_pedido;
create policy "jornadas_anon_all" on public.jornadas_pedido
    for all to anon using (true) with check (true);

drop policy if exists "pedido_items_anon_all" on public.pedido_items;
create policy "pedido_items_anon_all" on public.pedido_items
    for all to anon using (true) with check (true);

drop policy if exists "siigo_sync_logs_anon_read" on public.siigo_sync_logs;
create policy "siigo_sync_logs_anon_read" on public.siigo_sync_logs
    for select to anon using (true);
