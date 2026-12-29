package com.example.tokoberas.uicontroller.route

object DestinasiEdit : DestinasiNavigasi {
    override val route = "item_edit"
    override val title = "Ubah Beras"
    const val itemIdArg = "idBeras"
    val routeWithArgs = "$route/{$itemIdArg}"
}
