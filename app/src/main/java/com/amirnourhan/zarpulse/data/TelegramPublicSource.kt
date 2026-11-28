package com.amirnourhan.zarpulse.data
import org.jsoup.Jsoup
class TelegramPublicSource {
 fun fetch(url:String="https://t.me/s/abshdh"):TelegramParser.Parsed {
  val doc=Jsoup.parse(SourceHttp.get(url).body);val blocks=doc.select(".tgme_widget_message_text")
  return TelegramParser.parse(if(blocks.isEmpty()) doc.wholeText() else blocks.joinToString("\n") { it.wholeText() }).also { require(it.hasAnyQuote()) { "صفحه دریافت شد؛ قیمت پیدا نشد" } }
 }
}
