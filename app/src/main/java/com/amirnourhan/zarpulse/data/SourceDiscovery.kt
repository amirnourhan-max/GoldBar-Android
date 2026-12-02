package com.amirnourhan.zarpulse.data

import org.jsoup.Jsoup
import org.jsoup.nodes.Element
import java.net.URI

/** Bounded, same-origin public HTML discovery. Never evaluates scripts or bypasses login. */
object SourceDiscovery {
    data class Candidate(val title:String,val url:String,val selector:String,val attribute:String,val raw:String,val unit:String) {
        fun config(id:String, asset:String)=SourceConfig(id,title,asset,url,regex="([0-9۰-۹٠-٩][0-9۰-۹٠-٩,٬٫.]*)",cssSelector=selector,
            unitConversion=if(unit.startsWith("ریال")) "RIAL_TO_TOMAN" else "NONE",valueAttribute=attribute,expectedLabel=title,discoveredUnit=unit)
    }
    fun asset(title:String,unit:String):String {
        val t=normalize(title)
        if(unit=="تومان") return when(t) {
            "دلار", "دلار امریکا", "دلار آمریکا", "دلار ازاد", "دلار آمریکا (آزاد)"->Assets.USD
            "یورو"->Assets.EUR
            "تتر"->Assets.USDT
            "سکه امامی", "سکه نقدی", "سکه طرح امامی"->Assets.COIN_CASH
            else->Assets.custom(title,unit)
        }
        if(unit=="تومان / مثقال" && t in listOf("ابشده","ابشده نقدی","مثقال طلای ابشده")) return Assets.ABSHODEH
        if(unit=="تومان / گرم" && t in listOf("طلا 18", "طلای 18", "طلا 18 عیار", "طلای 18 عیار", "طلای ۱۸ عیار", "طلای 18 عیار / 750", "طلای ۱۸ عیار / ۷۵۰")) return Assets.GOLD18
        if(unit=="دلار / اونس" && t in listOf("اونس طلا","انس طلا","اونس")) return Assets.OUNCE
        return Assets.custom(title,unit)
    }
    fun normalize(s:String)=s.map { if(it.isDigit()) Character.forDigit(Character.getNumericValue(it),10) else it }.joinToString("").replace('ي','ی').replace('ك','ک').replace("آ","ا").replace('\u200c',' ').lowercase().replace(Regex("\\s+")," ").trim()
    fun matches(title:String,query:String):Boolean {
        val t=normalize(title);val words=normalize(query).split(' ').filter { it.isNotBlank() }
        return words.isNotEmpty() && words.all { t.contains(it) }
    }
    fun url(raw:String):String {
        val u=URI(if(raw.contains("://")) raw.trim() else "https://"+raw.trim())
        require(u.scheme=="https" && !u.host.isNullOrBlank() && u.userInfo==null) { "آدرس HTTPS معتبر وارد کنید" }
        return u.toString()
    }
    fun discover(rawUrl:String,query:String):List<Candidate> {
        require(query.trim().length>=2) { "نام دارایی را بنویسید" }
        val root=url(rawUrl);val html=SourceHttp.get(root).body;val results=parse(html,root,query).toMutableList()
        val doc=Jsoup.parse(html,root);val host=URI(root).host
        val links=doc.select("a[href]").toList().filter { matches(it.text(),query) }.map { it.absUrl("href").substringBefore('#') }
            .filter { runCatching { val u=URI(it);u.scheme=="https"&&u.host==host&&u.userInfo==null }.getOrDefault(false) }.distinct().take(5)
        // Prefer candidates already present; avoid polling unrelated pages.
        if(results.isEmpty()) for(link in links) runCatching { results.addAll(parse(SourceHttp.get(link).body,link,query)) }
        return results.distinctBy { listOf(it.url,it.title,it.raw,it.unit) }.take(20)
    }
    fun parse(html:String,url:String,query:String):List<Candidate> {
        val doc=Jsoup.parse(html,url)
        val result=mutableListOf<Candidate>()
        fun add(title:String,price:Element,scope:Element,attribute:String="") {
            if(query.isNotBlank()&&!matches(title,query)) return
            val raw=if(attribute.isEmpty()) price.text() else price.attr(attribute)
            val numbers=Regex("[0-9۰-۹٠-٩][0-9۰-۹٠-٩,٬٫.]*").findAll(raw).toList()
            if(numbers.size!=1 || PriceExtraction.normalize(numbers[0].value).toBigDecimalOrNull()?.signum()!=1) return
            val local=scope.text();
            val currency=when { local.contains("تومان")->"تومان";local.contains("ریال")->"ریال";local.contains("USD")||local.contains("$")||local.contains("دلار")&& !title.contains("دلار")->"دلار";else->"" }
            var unit=currency
            if(unit.isEmpty()&&(URI(url).host=="tgju.org"||URI(url).host.orEmpty().endsWith(".tgju.org"))) {
                val slug=scope.attr("data-market-row")
                unit=when { slug in setOf("ons","silver","platinum","palladium")->"دلار / اونس";slug in setOf("price_dollar_rl","price_eur","geram18","mesghal","abshodeh","sekee","sekeb","crypto-tether-irr","gold_futures","gold_melted_transfer","silver_999","silver_925","geram24")->"ریال";else->"" }
            }
            val measure=when { title.contains("مثقال")||title.contains("آبشده")->"مثقال";scope.attr("data-market-row") in setOf("geram18","geram24","silver_999","silver_925")||title.contains("گرم")||title.contains("عیار")->"گرم";title.contains("اونس")||title.contains("انس")->"اونس";else->"" }
            if(unit.isNotEmpty()&&!unit.contains('/')&&measure.isNotEmpty()) unit+=" / $measure"
            if(title.length in 2..100) result.add(Candidate(title,url,price.cssSelector(),attribute,numbers[0].value,unit))
        }
        doc.select("tr").forEach { row->
            val title=row.selectFirst("th")?.text()?.takeIf { it.isNotBlank() } ?: row.selectFirst("td")?.text().orEmpty()
            val header=row.closest("table")?.selectFirst("tr")?.children()?.indexOfFirst { it.text().contains("قیمت")||it.text().lowercase().contains("price") } ?: -1
            val price= row.selectFirst("[data-field=p], [data-col*=PDrCotVal], [itemprop=price], .price, .nf") ?: if(header>=0) row.children().getOrNull(header) else null
            if(row.hasAttr("data-price")) add(title,row,row,"data-price")
            else if(price!=null) add(title,price,row,if(price.hasAttr("content")) "content" else "")
        }
        doc.select("[itemprop=price], [data-price], .price, .current-price, .last-price").toList().filter { it.closest("tr")==null }.forEach { price->
            val scope=price.closest("article,li,[itemscope],.product,.card") ?: price.parent() ?: price
            val title=scope.selectFirst("[itemprop=name],h1,h2,h3,h4")?.text() ?: doc.selectFirst("h1")?.text().orEmpty()
            add(title,price,scope,when { price.hasAttr("content")->"content";price.hasAttr("data-price")->"data-price";else->"" })
        }
        // Offer only bindings that can replay against the very document they came from.
        // Duplicate IDs and ambiguous scopes otherwise look valid but fail after saving.
        return result.distinctBy { it.title to it.raw }.filter { candidate ->
            runCatching { PriceExtraction.extract(html,candidate.config("verify",asset(candidate.title,candidate.unit.replace("ریال","تومان")))) }.isSuccess
        }.sortedBy { if(normalize(it.title)==normalize(query)) 0 else 1 }
    }
}
