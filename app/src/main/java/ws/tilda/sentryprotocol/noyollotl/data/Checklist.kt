package ws.tilda.sentryprotocol.noyollotl.data

data class Checklist(
    val id: String,
    val title: String,
    val createdAt: Long,
)

data class Item(
    val id: String,
    val checklistId: String,
    val text: String,
    val checked: Boolean,
    val order: Int,
)
