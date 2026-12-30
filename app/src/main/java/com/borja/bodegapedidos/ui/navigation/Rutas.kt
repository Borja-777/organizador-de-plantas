package com.borja.bodegapedidos.ui.navigation

sealed class Rutas(val ruta: String) {
    data object Bodega : Rutas("bodega")
    data object Pedido : Rutas("pedido")
    data object Catalogo : Rutas("catalogo")
    data object Ajustes : Rutas("ajustes")
}
