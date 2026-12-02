package com.amirnourhan.zarpulse.data

object Assets {
    const val ABSHODEH = "abshodeh"
    const val GOLD18 = "gold18"
    const val GRAM = "gram"
    const val COIN_CASH = "coinCash"
    const val COIN_HAVALEH = "coinHavaleh"
    const val USD = "usd"
    const val EUR = "eur"
    const val OUNCE = "ounce"
    const val USDT = "usdt"

    val all = listOf(ABSHODEH, GOLD18, GRAM, COIN_CASH, COIN_HAVALEH, USD, EUR, OUNCE, USDT)

    fun custom(name:String,unit:String)="custom:"+name.trim()+"|"+unit.trim()
    fun unit(key:String)=if(key.startsWith("custom:")) key.substringAfter('|') else if(key==OUNCE) "دلار / اونس" else if(key==ABSHODEH) "تومان / مثقال" else if(key in listOf(GOLD18,GRAM)) "تومان / گرم" else "تومان"
    fun decimals(key:String)=if(key==OUNCE||key.startsWith("custom:")) 2 else 0
    fun label(key: String): String = when (key) {
        ABSHODEH -> "آبشده"
        GOLD18 -> "طلای ۱۸"
        GRAM -> "گرم طلا"
        COIN_CASH -> "سکه نقدی"
        COIN_HAVALEH -> "سکه حواله"
        USD -> "دلار"
        EUR -> "یورو"
        OUNCE -> "اونس"
        USDT -> "تتر"
        else -> if(key.startsWith("custom:")) key.removePrefix("custom:").substringBefore('|') else key
    }
}

data class Quote(
    val label: String,
    val value: Long? = null,
    val unit: String = "تومان",
    val direction: Int = 0,
    val source: String = "",
    val timestamp: Long = 0, val changePercent: Double? = null,
    val cached: Boolean = false, val sourceIds: Set<String> = emptySet(), val decimals: Int = 0
)

data class MarketSnapshot(
    val abshodeh: Quote = Quote("آبشده"),
    val gramTelegram: Quote = Quote("گرم طلا"),
    val coinCash: Quote = Quote("سکه نقدی"),
    val coinHavaleh: Quote = Quote("سکه حواله"),
    val gold18: Quote = Quote("طلای ۱۸ عیار"),
    val usd: Quote = Quote("دلار"),
    val eur: Quote = Quote("یورو"),
    val ounce: Quote = Quote("اونس"),
    val usdt: Quote = Quote("تتر"),
    val updatedAt: Long = 0L,
    val telegramOk: Boolean = false,
    val talaOk: Boolean = false,
    val extra: Map<String,Quote> = emptyMap()
)

fun MarketSnapshot.quoteFor(asset: String): Quote = when (asset) {
    Assets.ABSHODEH -> abshodeh
    Assets.GOLD18 -> gold18
    Assets.GRAM -> gramTelegram
    Assets.COIN_CASH -> coinCash
    Assets.COIN_HAVALEH -> coinHavaleh
    Assets.USD -> usd
    Assets.EUR -> eur
    Assets.OUNCE -> ounce
    Assets.USDT -> usdt
    else -> extra[asset] ?: Quote(Assets.label(asset),unit=Assets.unit(asset),decimals=Assets.decimals(asset))
}

fun MarketSnapshot.withQuote(asset: String, quote: Quote): MarketSnapshot = when (asset) {
    Assets.ABSHODEH -> copy(abshodeh = quote)
    Assets.GOLD18 -> copy(gold18 = quote)
    Assets.GRAM -> copy(gramTelegram = quote)
    Assets.COIN_CASH -> copy(coinCash = quote)
    Assets.COIN_HAVALEH -> copy(coinHavaleh = quote)
    Assets.USD -> copy(usd = quote)
    Assets.EUR -> copy(eur = quote)
    Assets.OUNCE -> copy(ounce = quote)
    Assets.USDT -> copy(usdt = quote)
    else -> copy(extra=extra+(asset to quote))
}
