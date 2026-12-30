# Backend Supabase + Integración Siigo API

Las credenciales de Siigo (`Usuario API`, `Access Key` y `Partner-Id`) **nunca** deben ponerse en la app Android ni en GitHub. Solo se cargan como **Secrets** en la Edge Function de Supabase.

## 1. Crear proyecto en Supabase
1. Entra a [supabase.com](https://supabase.com) y crea un proyecto gratuito.
2. En **Project Settings → API** copia:
   - `Project URL` (`https://tu-proyecto.supabase.co`)
   - `anon public key`

## 2. Crear tablas y cargar el catálogo de las 8 hojas
En el **SQL Editor** de Supabase ejecuta en orden:
1. [`migrations/202612300001_initial_schema.sql`](migrations/202612300001_initial_schema.sql)
2. [`seed.sql`](seed.sql)

## 3. Cargar los secretos de Siigo y desplegar la Edge Function
Instala o abre Supabase CLI en tu equipo e inicia sesión:

```bash
supabase login
supabase link --project-ref <TU_PROJECT_REF>

supabase secrets set \
  SIIGO_USERNAME="ney.bor.mol2016@gmail.com" \
  SIIGO_ACCESS_KEY="<TU_ACCESS_KEY_DE_SIIGO>" \
  SIIGO_PARTNER_ID="<TU_PARTNER_ID_REGISTRADO>"

# Opcional: si deseas filtrar existencias de una bodega específica
# supabase secrets set SIIGO_WAREHOUSE_ID="<ID_O_NOMBRE_BODEGA>"

supabase functions deploy sync-siigo-products
```

## 4. Conectar los 3 teléfonos Android (Yenci, Emmanuel y Negocio)
En cada teléfono:
1. Abre **Bodega & Pedidos** y crea el acceso local del operador (`Yenci`, `Emmanuel` o `Negocio`).
2. Ve a **Ajustes → Conexión Supabase + Siigo**.
3. Ingresa:
   - **URL del proyecto Supabase**
   - **Clave pública (`anon key`)**
   - *(Opcional)* **ID bodega Siigo**
4. Pulsa **Guardar conexión** (los valores se cifran en Android Keystore).
5. Pulsa **Sincronizar Siigo** para traer todos los productos y existencias reales, y **Sincronizar equipo** para compartir pedidos y checklist.

> **Nota sobre RLS:** El esquema deja las políticas restringidas al rol `authenticated` por seguridad. Para sincronizar usando únicamente la `anon key` durante pruebas internas privadas, asegúrate de crear primero usuarios en Supabase Auth (o ajustar temporalmente las políticas RLS si entiendes el riesgo en una red privada).

## 5. Clasificar referencias de Siigo
Cuando la Edge Function traiga productos nuevos desde Siigo, aparecerán en la pestaña **Catálogo** marcados en **`Catálogo Siigo` (`sin-clasificar`)**. Toca cualquier producto para moverlo a su línea real (`Fruto Aroma 500 cm³`, `Colorantes x 25 gr`, `Delisabor x 70 cm³`, etc.); las siguientes sincronizaciones respetarán esa categoría y solo actualizarán stock/nombre/código.
