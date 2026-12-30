package com.borja.bodegapedidos

import com.borja.bodegapedidos.notifications.SyncNotificationHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SyncNotificationHelperTest {

    @Test
    fun smallIcon_usesMonochromeStatDrawable() {
        assertEquals(R.drawable.ic_stat_bodega, SyncNotificationHelper.SMALL_ICON_RES)
    }

    @Test
    fun formatearListaNombres_handlesEmptySmallAndOverflowLists() {
        assertNull(SyncNotificationHelper.formatearListaNombres(emptyList()) { a, b -> "$a +$b" })
        assertEquals(
            "Arequipe, Coco",
            SyncNotificationHelper.formatearListaNombres(listOf("Arequipe", "Coco")) { a, b -> "$a y $b más" }
        )
        assertEquals(
            "Arequipe, Coco, Fresa y 2 más",
            SyncNotificationHelper.formatearListaNombres(
                listOf("Arequipe", "Coco", "Fresa", "Mora", "Piña")
            ) { a, b -> "$a y $b más" }
        )
    }
}
