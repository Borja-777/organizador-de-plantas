// Supabase Edge Function: sync-siigo-products
// Las credenciales de Siigo viven EXCLUSIVAMENTE en los secrets de Supabase:
//   SIIGO_USERNAME, SIIGO_ACCESS_KEY, SIIGO_PARTNER_ID, (opcional) SIIGO_WAREHOUSE_ID

import { createClient } from "https://esm.sh/@supabase/supabase-js@2.47.10";

const SIIGO_BASE_URL = "https://api.siigo.com";
const DEFAULT_CATEGORY_ID = "sin-clasificar";
const PAGE_SIZE = 100;

interface SiigoWarehouse {
  id?: number | string;
  name?: string;
  quantity?: number;
}

interface SiigoProduct {
  id: string;
  code?: string;
  name?: string;
  active?: boolean;
  available_quantity?: number;
  warehouses?: SiigoWarehouse[];
  unit?: { name?: string; code?: string };
}

interface SiigoProductsResponse {
  results?: SiigoProduct[];
  pagination?: {
    page?: number;
    page_size?: number;
    total_results?: number;
  };
}

const corsHeaders = {
  "Access-Control-Allow-Origin": "*",
  "Access-Control-Allow-Headers": "authorization, x-client-info, apikey, content-type",
};

function computeStock(product: SiigoProduct, warehouseFilter: string | null): { stock: number; bodega: string | null } {
  const warehouses = Array.isArray(product.warehouses) ? product.warehouses : [];
  if (warehouseFilter && warehouses.length > 0) {
    const matched = warehouses.find(
      (w) => String(w.id ?? "") === warehouseFilter || (w.name ?? "").toLowerCase() === warehouseFilter.toLowerCase(),
    );
    if (matched) {
      return { stock: Number(matched.quantity ?? 0), bodega: matched.name ?? String(matched.id ?? warehouseFilter) };
    }
    return { stock: 0, bodega: warehouseFilter };
  }
  if (warehouses.length > 0) {
    const sum = warehouses.reduce((acc, w) => acc + Number(w.quantity ?? 0), 0);
    return { stock: sum, bodega: warehouses.length === 1 ? (warehouses[0].name ?? null) : null };
  }
  return { stock: Number(product.available_quantity ?? 0), bodega: null };
}

async function authenticateSiigo(username: string, accessKey: string, partnerId: string): Promise<string> {
  const response = await fetch(`${SIIGO_BASE_URL}/auth`, {
    method: "POST",
    headers: {
      "Content-Type": "application/json",
      "Partner-Id": partnerId,
    },
    body: JSON.stringify({
      username,
      access_key: accessKey,
    }),
  });

  if (!response.ok) {
    const detail = await response.text();
    throw new Error(`Siigo auth failed (HTTP ${response.status}): ${detail.slice(0, 200)}`);
  }

  const data = await response.json();
  if (!data?.access_token) {
    throw new Error("Siigo auth response missing access_token");
  }
  return data.access_token as string;
}

Deno.serve(async (req) => {
  if (req.method === "OPTIONS") {
    return new Response("ok", { headers: corsHeaders });
  }

  const supabaseUrl = Deno.env.get("SUPABASE_URL") ?? "";
  const serviceRoleKey = Deno.env.get("SUPABASE_SERVICE_ROLE_KEY") ?? "";
  const siigoUsername = Deno.env.get("SIIGO_USERNAME") ?? "";
  const siigoAccessKey = Deno.env.get("SIIGO_ACCESS_KEY") ?? "";
  const siigoPartnerId = Deno.env.get("SIIGO_PARTNER_ID") ?? "";
  const defaultWarehouseId = Deno.env.get("SIIGO_WAREHOUSE_ID") ?? "";

  if (!supabaseUrl || !serviceRoleKey) {
    return new Response(
      JSON.stringify({ ok: false, message: "Missing Supabase service environment variables" }),
      { status: 500, headers: { ...corsHeaders, "Content-Type": "application/json" } },
    );
  }

  const supabase = createClient(supabaseUrl, serviceRoleKey);

  if (!siigoUsername || !siigoAccessKey || !siigoPartnerId) {
    return new Response(
      JSON.stringify({
        ok: false,
        message: "Missing Siigo secrets (SIIGO_USERNAME, SIIGO_ACCESS_KEY, SIIGO_PARTNER_ID)",
      }),
      { status: 500, headers: { ...corsHeaders, "Content-Type": "application/json" } },
    );
  }

  let requestedWarehouse: string | null = defaultWarehouseId.trim() || null;
  try {
    const body = await req.json();
    if (typeof body?.warehouse_id === "string" && body.warehouse_id.trim().length > 0) {
      requestedWarehouse = body.warehouse_id.trim();
    }
  } catch {
    // Cuerpo vacío o no JSON: usar SIIGO_WAREHOUSE_ID por defecto
  }

  try {
    const jwt = await authenticateSiigo(siigoUsername, siigoAccessKey, siigoPartnerId);

    // Cargar mapeo existente completo (paginado para superar el límite de 1000 filas de PostgREST)
    const existingRows: Array<{ id: string; siigo_id: string | null; categoria_id: string }> = [];
    let rangeFrom = 0;
    const rangeStep = 1000;
    while (true) {
      const { data: pageRows, error: fetchError } = await supabase
        .from("productos")
        .select("id, siigo_id, categoria_id")
        .range(rangeFrom, rangeFrom + rangeStep - 1);
      if (fetchError) throw fetchError;
      const rows = pageRows ?? [];
      existingRows.push(...rows);
      if (rows.length < rangeStep) break;
      rangeFrom += rangeStep;
    }

    const existingBySiigoId = new Map<string, { id: string; categoria_id: string }>();
    for (const row of existingRows) {
      if (row.siigo_id) {
        existingBySiigoId.set(String(row.siigo_id), {
          id: String(row.id),
          categoria_id: String(row.categoria_id),
        });
      }
    }

    const syncedAt = new Date().toISOString();
    let page = 1;
    let totalResults = Infinity;
    let fetchedTotal = 0;
    let processedCount = 0;
    let createdCount = 0;
    let updatedCount = 0;
    const syncedIds = new Set<string>();

    while (fetchedTotal < totalResults) {
      const url = `${SIIGO_BASE_URL}/v1/products?page=${page}&page_size=${PAGE_SIZE}`;
      const res = await fetch(url, {
        method: "GET",
        headers: {
          Authorization: `Bearer ${jwt}`,
          "Partner-Id": siigoPartnerId,
          Accept: "application/json",
        },
      });

      if (!res.ok) {
        const errText = await res.text();
        throw new Error(`Siigo GET /v1/products page ${page} failed (HTTP ${res.status}): ${errText.slice(0, 200)}`);
      }

      const payload = (await res.json()) as SiigoProductsResponse;
      const results = Array.isArray(payload.results) ? payload.results : [];
      if (typeof payload.pagination?.total_results === "number") {
        totalResults = payload.pagination.total_results;
      } else if (results.length < PAGE_SIZE) {
        totalResults = fetchedTotal + results.length;
      }

      if (results.length === 0) break;
      fetchedTotal += results.length;

      const neyProducts = results.filter((prod) => {
        const name = String(prod.name ?? "").trim();
        return /(?:^|[\s\-_/])NEY$/i.test(name);
      });

      if (neyProducts.length > 0) {
        const batch = neyProducts.map((prod) => {
          const siigoId = String(prod.id);
          const existing = existingBySiigoId.get(siigoId);
          const { stock, bodega } = computeStock(prod, requestedWarehouse);
          const rowId = existing?.id ?? `siigo-${siigoId}`;
          syncedIds.add(rowId);
          if (existing) {
            updatedCount += 1;
          } else {
            createdCount += 1;
          }
          return {
            id: rowId,
            siigo_id: siigoId,
            codigo_siigo: String(prod.code ?? ""),
            nombre: String(prod.name ?? prod.code ?? siigoId).trim(),
            categoria_id: existing?.categoria_id ?? DEFAULT_CATEGORY_ID,
            stock_siigo: stock,
            bodega_siigo: bodega,
            unidad: String(prod.unit?.code ?? prod.unit?.name ?? "UND").toUpperCase(),
            activo: prod.active !== false,
            siigo_synced_at: syncedAt,
            updated_at: syncedAt,
          };
        });

        const { error: upsertError } = await supabase
          .from("productos")
          .upsert(batch, { onConflict: "id" });
        if (upsertError) throw upsertError;

        processedCount += batch.length;
      }

      page += 1;
      if (page > 500) break; // Salvaguarda contra paginación infinita
    }

    // Limpiar productos siigo-* que ya no terminan en NEY (ej. productos de LUIS)
    const staleIds = existingRows
      .map((r) => String(r.id))
      .filter((id) => id.startsWith("siigo-") && !syncedIds.has(id));
    for (let i = 0; i < staleIds.length; i += 200) {
      const chunk = staleIds.slice(i, i + 200);
      await supabase.from("productos").delete().in("id", chunk);
    }

    await supabase.from("siigo_sync_logs").insert({
      status: "OK",
      processed_count: processedCount,
      created_count: createdCount,
      updated_count: updatedCount,
      warehouse_id: requestedWarehouse,
      synced_at: syncedAt,
    });

    return new Response(
      JSON.stringify({
        ok: true,
        processed_count: processedCount,
        created_count: createdCount,
        updated_count: updatedCount,
        synced_at: syncedAt,
      }),
      { status: 200, headers: { ...corsHeaders, "Content-Type": "application/json" } },
    );
  } catch (err) {
    const message = err instanceof Error
      ? err.message
      : (typeof err === "object" && err !== null)
        ? JSON.stringify(err)
        : String(err);
    await supabase.from("siigo_sync_logs").insert({
      status: "ERROR",
      warehouse_id: requestedWarehouse,
      error_message: message.slice(0, 500),
      synced_at: new Date().toISOString(),
    });
    return new Response(
      JSON.stringify({ ok: false, message }),
      { status: 500, headers: { ...corsHeaders, "Content-Type": "application/json" } },
    );
  }
});
