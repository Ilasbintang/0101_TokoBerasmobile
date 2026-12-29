package com.example.tokoberas.uicontroller.route

object DestinasiDetail : DestinasiNavigasi {
    override val route = "detail_beras"
    override val title = "Detail Beras"
    const val itemIdArg = "idBeras"
    val routeWithArgs = "$route/{$itemIdArg}"
}
