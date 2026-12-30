package com.borja.bodegapedidos.data.local.room

/**
 * Catálogo inicial transcrito de las 8 hojas físicas de inventario y pedidos de la bodega,
 * más la categoría comodín para productos nuevos que lleguen desde Siigo sin clasificar.
 */
object CatalogoInicial {
    const val CATEGORIA_SIN_CLASIFICAR = "sin-clasificar"
    const val JORNADA_INICIAL_ID = "jornada-inicial"

    fun categorias(nowMs: Long = 0L): List<CategoriaEntity> = listOf(
        CategoriaEntity(
            id = "fruto-aroma-500",
            nombre = "Fruto Aroma 500 cm³",
            proveedor = "Fruto Aroma",
            orden = 1,
            pasosRapidos = "1,2,6,12",
            activa = true,
            updatedAt = nowMs
        ),
        CategoriaEntity(
            id = "colorantes-25g",
            nombre = "Colorantes x 25 gr",
            proveedor = "Colorantes",
            orden = 2,
            pasosRapidos = "1,10,20,40",
            activa = true,
            updatedAt = nowMs
        ),
        CategoriaEntity(
            id = "colorantes-caja",
            nombre = "Colorantes caja",
            proveedor = "Colorantes",
            orden = 3,
            pasosRapidos = "1,2,4,8",
            activa = true,
            updatedAt = nowMs
        ),
        CategoriaEntity(
            id = "delisabor-70",
            nombre = "Delisabor x 70 cm³",
            proveedor = "Delisabor",
            orden = 4,
            pasosRapidos = "6,12,24,48",
            activa = true,
            updatedAt = nowMs
        ),
        CategoriaEntity(
            id = "delisabor-520",
            nombre = "Delisabor x 520",
            proveedor = "Delisabor",
            orden = 5,
            pasosRapidos = "1,2,6,12",
            activa = true,
            updatedAt = nowMs
        ),
        CategoriaEntity(
            id = "saborama-130",
            nombre = "Saborama x 130",
            proveedor = "Saborama",
            orden = 6,
            pasosRapidos = "1,6,12,24",
            activa = true,
            updatedAt = nowMs
        ),
        CategoriaEntity(
            id = "saborama-500",
            nombre = "Saborama x 500 cm³",
            proveedor = "Saborama",
            orden = 7,
            pasosRapidos = "1,2,6,12",
            activa = true,
            updatedAt = nowMs
        ),
        CategoriaEntity(
            id = "multigel",
            nombre = "Multigel",
            proveedor = "Multigel",
            orden = 8,
            pasosRapidos = "1,6,12,30",
            activa = true,
            updatedAt = nowMs
        ),
        CategoriaEntity(
            id = CATEGORIA_SIN_CLASIFICAR,
            nombre = "Catálogo Siigo",
            proveedor = "Por asignar",
            orden = 99,
            pasosRapidos = "1,6,12,24",
            activa = true,
            updatedAt = nowMs
        )
    )

    fun productos(nowMs: Long = 0L): List<ProductoEntity> {
        val result = mutableListOf<ProductoEntity>()

        fun addGroup(categoriaId: String, unidad: String, nombres: List<String>) {
            nombres.forEachIndexed { index, nombre ->
                val slug = slugify(nombre)
                result.add(
                    ProductoEntity(
                        id = "${categoriaId}_${slug}",
                        siigoId = null,
                        codigoSiigo = "",
                        nombre = nombre,
                        categoriaId = categoriaId,
                        stockSiigo = 0.0,
                        bodegaSiigo = null,
                        unidad = unidad,
                        activo = true,
                        ordenEnCategoria = index + 1,
                        siigoSyncedAt = null,
                        updatedAt = nowMs
                    )
                )
            }
        }

        addGroup(
            categoriaId = "fruto-aroma-500",
            unidad = "FRASCO",
            nombres = listOf(
                "Arequipe",
                "Chicle",
                "Coco",
                "Fresa",
                "Kola Champaña",
                "Melocotón",
                "Naranja",
                "Piña",
                "Ponqué",
                "Ron Pasas",
                "Vainilla Blanca",
                "Vainilla Negra",
                "Mantequilla",
                "Maní",
                "Maracuyá"
            )
        )

        addGroup(
            categoriaId = "colorantes-25g",
            unidad = "SOBRE",
            nombres = listOf(
                "Amarillo Claro C-11",
                "Amarillo Huevo C-14",
                "Amarillo Lima C-11",
                "Azul C-11",
                "Naranja C-11",
                "Pardo C-11",
                "Rojo Escarlata C-11",
                "Rojo Fresa C-11",
                "Rojo Kola C-14",
                "Rosa Brillante C-13",
                "Uva C-11",
                "Verde Menta C-11",
                "Rojo Mora C-11",
                "Blanco"
            )
        )

        addGroup(
            categoriaId = "colorantes-caja",
            unidad = "CAJA",
            nombres = listOf(
                "Rojo Mora x 500",
                "Rojo Escarlata x 500",
                "Amarillo Huevo x 500",
                "Verde Menta x 500",
                "Rojo Escarlata x 250",
                "Amarillo Huevo x 250",
                "Rojo Escarlata x 100",
                "Amarillo Huevo x 100",
                "Rojo Fresa x 100",
                "Rojo Kola x 100",
                "Azul x 100",
                "Amarillo Claro x 100"
            )
        )

        addGroup(
            categoriaId = "delisabor-70",
            unidad = "FRASCO",
            nombres = listOf(
                "Arequipe",
                "Banana",
                "Canela",
                "Chicle",
                "Coco",
                "Crema de Leche",
                "Fresa",
                "Leche Condensada",
                "Limón",
                "Mantequilla",
                "Mora",
                "Naranja",
                "Piña",
                "Ponqué",
                "Queso",
                "Ron Pasas",
                "Vainilla Blanca",
                "Vainilla Negra",
                "Maracuyá",
                "Lima Limón",
                "Tres Leches",
                "Mandarina",
                "Mango",
                "Maní",
                "Color Caramelo"
            )
        )

        addGroup(
            categoriaId = "delisabor-520",
            unidad = "FRASCO",
            nombres = listOf(
                "Arequipe",
                "Banana",
                "Chicle",
                "Coco",
                "Crema de Leche",
                "Fresa",
                "Leche Condensada",
                "Mantequilla",
                "Mora",
                "Naranja",
                "Piña",
                "Ponqué",
                "Ron Pasas",
                "Vainilla Negra",
                "Vainilla Blanca",
                "Canela"
            )
        )

        addGroup(
            categoriaId = "saborama-130",
            unidad = "FRASCO",
            nombres = listOf(
                "Arequipe",
                "Banana",
                "Chicle",
                "Fresa",
                "Maracuyá",
                "Mango Biche",
                "Limón",
                "Maní",
                "Mora",
                "Piña",
                "Tres Leches",
                "Vainilla"
            )
        )

        addGroup(
            categoriaId = "saborama-500",
            unidad = "FRASCO",
            nombres = listOf(
                "Arequipe",
                "Banana",
                "Chicle",
                "Fresa",
                "Maracuyá",
                "Mango Biche",
                "Mora",
                "Piña",
                "Vainilla",
                "Maní"
            )
        )

        addGroup(
            categoriaId = "multigel",
            unidad = "UND",
            nombres = listOf(
                "Multigel x 100 gr",
                "Multigel x 500 gr"
            )
        )

        return result
    }

    private fun slugify(raw: String): String = raw
        .lowercase()
        .replace('á', 'a')
        .replace('é', 'e')
        .replace('í', 'i')
        .replace('ó', 'o')
        .replace('ú', 'u')
        .replace('ñ', 'n')
        .replace('³', '3')
        .replace(Regex("[^a-z0-9]+"), "-")
        .trim('-')
}
