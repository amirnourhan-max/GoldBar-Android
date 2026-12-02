package com.amirnourhan.zarpulse.data
import org.junit.Test

/** Opt-in network observations; fixture tests remain deterministic/offline. */
class PublicDiscoveryProbeTest {
 @Test fun observePublicPages() {
  if(System.getenv("ZAR_PUBLIC_PROBE")!="true") return
  listOf("https://www.tgju.org/","https://www.tala.ir/","https://www.bonbast.com/","https://mesghal.site/","https://mesghal.com/").forEach { url->
   try {
    val response=SourceHttp.get(url)
    val multi=SiteDiscovery.parse(response.body,url);println("SITE_PROBE $url assets=${multi.map { it.config.asset }.filter { it in Assets.all }} total=${multi.size}")
    listOf("دلار","آبشده","نقره 999").forEach { query->
     val candidates=SourceDiscovery.parse(response.body,url,query)
     val valid=candidates.count { runCatching { PriceExtraction.extract(response.body,it.config("probe",SourceDiscovery.asset(it.title,it.unit.replace("ریال","تومان")))) }.isSuccess }
     println("PUBLIC_PROBE $url HTTP=${response.status} query=$query candidates=${candidates.size} replay=$valid units=${candidates.map { it.unit }.distinct()}")
    }
   } catch(e:Exception) { println("PUBLIC_PROBE $url unavailable: ${e.message}") }
  }
 }
}
