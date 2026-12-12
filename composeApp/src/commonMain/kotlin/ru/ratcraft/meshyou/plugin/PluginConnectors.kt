package ru.ratcraft.meshyou.plugin

/**
 * Типизированный сетевой коннектор (§7.6). Произвольного HTTP в API нет:
 * каждый коннектор — фиксированная host-функция со своим правом.
 */
data class NetworkConnector(
    val id: String,
    val permission: String,
    val description: String
)

object PluginConnectors {

    val ALL: List<NetworkConnector> = listOf(
        NetworkConnector("weather.current", "net.weather", "Текущая погода по cityId"),
        NetworkConnector("currency.rates", "net.currency", "Курсы валют по фиксированному списку"),
        NetworkConnector("holidays.ru", "net.holidays", "Производственный календарь РФ по году"),
        NetworkConnector("quote.daily", "net.quote", "Цитата дня без параметров")
    )

    private val byId = ALL.associateBy { it.id }

    fun get(id: String): NetworkConnector? = byId[id]

    fun exists(id: String): Boolean = byId.containsKey(id)

    fun unknown(ids: List<String>): List<String> = ids.filterNot { byId.containsKey(it) }

    /** Коннекторы, для которых в списке прав нет соответствующего `net.*`. */
    fun missingPermissions(connectors: List<String>, permissions: List<String>): List<String> =
        connectors.filter { id ->
            val connector = byId[id] ?: return@filter false
            connector.permission !in permissions
        }
}
