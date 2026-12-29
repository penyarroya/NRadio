package es.jlrn.miradio.core.domain.model

object GeografiaEspana {
    val comunidadesYProvincias: Map<String, List<String>> = linkedMapOf(
        "Todas" to listOf("Todas"),
        "Nacional" to listOf("Nacional"),
        "Andalucía" to listOf("Todas", "Almería", "Cádiz", "Córdoba", "Granada", "Huelva", "Jaén", "Málaga", "Sevilla"),
        "Aragón" to listOf("Todas", "Huesca", "Teruel", "Zaragoza"),
        "Asturias" to listOf("Todas", "Asturias"),
        "Baleares" to listOf("Todas", "Illes Balears"),
        "Canarias" to listOf("Todas", "Las Palmas", "Santa Cruz de Tenerife"),
        "Cantabria" to listOf("Todas", "Cantabria"),
        "Castilla-La Mancha" to listOf("Todas", "Albacete", "Ciudad Real", "Cuenca", "Guadalajara", "Toledo"),
        "Castilla y León" to listOf("Todas", "Ávila", "Burgos", "León", "Palencia", "Salamanca", "Segovia", "Soria", "Valladolid", "Zamora"),
        "Cataluña" to listOf("Todas", "Barcelona", "Girona", "Lleida", "Tarragona"),
        "Ceuta" to listOf("Todas", "Ceuta"),
        "Comunidad Valenciana" to listOf("Todas", "Alicante", "Castellón", "Valencia"),
        "Extremadura" to listOf("Todas", "Badajoz", "Cáceres"),
        "Galicia" to listOf("Todas", "A Coruña", "Lugo", "Ourense", "Pontevedra"),
        "La Rioja" to listOf("Todas", "La Rioja"),
        "Madrid" to listOf("Todas", "Madrid"),
        "Melilla" to listOf("Todas", "Melilla"),
        "Murcia" to listOf("Todas", "Murcia"),
        "Navarra" to listOf("Todas", "Navarra"),
        "País Vasco" to listOf("Todas", "Álava", "Gipuzkoa", "Bizkaia")
    )

    val listaComunidades: List<String> = comunidadesYProvincias.keys.toList()

    fun provinciasDe(comunidad: String): List<String> =
        comunidadesYProvincias[comunidad] ?: listOf("Todas")
}