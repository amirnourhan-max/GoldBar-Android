package com.amirnourhan.zarpulse
import android.appwidget.*
import android.content.*
import android.graphics.Bitmap
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.UiDevice
import com.amirnourhan.zarpulse.data.*
import com.amirnourhan.zarpulse.widget.*
import kotlinx.coroutines.runBlocking
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import java.io.File
import java.net.ServerSocket
import java.util.concurrent.atomic.AtomicInteger

@RunWith(AndroidJUnit4::class)
class DeviceAcceptanceTest {
 @get:Rule val compose=createAndroidComposeRule<MainActivity>()
 private val context get()=compose.activity.applicationContext
 private val device get()=UiDevice.getInstance(InstrumentationRegistry.getInstrumentation())
 private fun screenshot(name:String) { compose.waitForIdle();device.waitForIdle(2000);Thread.sleep(700);val dir=File(context.getExternalFilesDir(null),"qa").apply { mkdirs() };assertTrue(device.takeScreenshot(File(dir,"$name.png"))) }
 @After fun preserveScreenshots() {
  device.executeShellCommand("mkdir -p /data/local/tmp/zar-qa")
  device.executeShellCommand("cp -R /sdcard/Android/data/${context.packageName}/files/qa/. /data/local/tmp/zar-qa/")
 }
 @Before fun reset() {
  context.stopService(Intent(context,LiveRefreshService::class.java))
  listOf("source_settings","market_cache","settings","alerts","widget_render","encrypted_secrets").forEach { context.getSharedPreferences(it,0).edit().clear().commit() }
  SourceStore(context).refreshMode="MANUAL";PriceHistoryDb(context).use { it.clear() }
  device.executeShellCommand("pm grant ${context.packageName} android.permission.POST_NOTIFICATIONS")
 }
 @Test fun siteBatchAggregationUsesOneRequestPerPage() = runBlocking {
  FixtureServer().use { first->FixtureServer().use { second->
   first.price=100000;second.price=120000;val s=SourceStore(context);s.outlierEnabled=false;s.aggregationMethod="MEAN"
   listOf(first,second).forEachIndexed { i,server->val id="site$i";s.saveSite(SiteSource(id,id,server.url,listOf(
    SourceConfig("$id:usd",id,Assets.USD,server.url+"/multi",jsonPath="$.usd"),
    SourceConfig("$id:eur",id,Assets.EUR,server.url+"/multi",jsonPath="$.eur"),
    SourceConfig("$id:gold18",id,Assets.GOLD18,server.url+"/multi",jsonPath="$.usd")))) }
   val result=MarketRepository(context).refresh();assertEquals(110000L,result.usd.value);assertEquals(111000L,result.eur.value);assertEquals(110000L,result.gramTelegram.value);assertEquals(result.gold18.value,result.gramTelegram.value)
   assertEquals(1,first.requests.get());assertEquals(1,second.requests.get());assertEquals(2,result.usd.sourceIds.size)
   s.saveWidgetOptions(WidgetOptions(assets=listOf(Assets.USD,Assets.EUR),rows=2));assertEquals(result.usd.value,WidgetRenderer.quotes(context,s.widgetOptions()).first().value)
   s.deleteSite("site0");s.showCached=false;assertEquals(120000L,MarketStore(context).visible(s).usd.value)
   MarketRepository(context).refresh();assertEquals(120000L,MarketStore(context).visible(s).usd.value)
  } }
 }
 @Test fun directWebsiteSurvivesControlsAndUnrelatedSourceChanges() = runBlocking {
  FixtureServer().use { server->
   val s=SourceStore(context);val binding=SourceConfig("site:usd","Site",Assets.USD,server.url+"/multi",jsonPath="$.usd")
   val site=SiteSource("site","Site",server.url,listOf(binding),includeInAverage=false)
   s.saveSite(site);val quote=MarketRepository(context).refresh().usd
   assertEquals(server.price,quote.value);assertFalse(quote.cached)
   val checked=s.health(binding.id).checkedAt;val count=server.requests.get()
   s.saveSite(site.copy(weight=2.0,priority=3))
   s.talaEnabled=true;s.talaEnabled=false
   s.saveSite(site.copy(includeInAverage=true));s.saveSite(site.copy(includeInAverage=false))
   assertTrue(s.health(binding.id).ok);assertEquals(checked,s.health(binding.id).checkedAt)
   val visible=MarketStore(context).visible(s).usd
   assertEquals(quote.value,visible.value);assertEquals(quote.timestamp,visible.timestamp);assertFalse(visible.cached)
   assertEquals(count,server.requests.get()) // Manual controls cannot create a network request.
   s.saveWidgetOptions(WidgetOptions(assets=listOf(Assets.USD),rows=1));assertEquals(visible.value,WidgetRenderer.quotes(context,s.widgetOptions()).single().value)
   screenshot("13-direct-website-market")
   s.saveSite(site.copy(bindings=listOf(binding.copy(jsonPath="$.eur"))))
   assertFalse(s.health(binding.id).ok);assertNull(MarketStore(context).visible(s).usd.value)
   assertEquals(server.price+1000,MarketRepository(context).refresh().usd.value)
   s.deleteSite(site.id);assertNull(MarketStore(context).visible(s).usd.value)
  }
 }
 @Test fun editingOneBindingPreservesAnotherSourcesHealthAndQuote() = runBlocking {
  FixtureServer().use { server->
   val s=SourceStore(context);val usd=SourceConfig("usd-test","USD",Assets.USD,server.url+"/multi",jsonPath="$.usd")
   val eur=SourceConfig("eur-test","EUR",Assets.EUR,server.url+"/multi",jsonPath="$.eur")
   s.saveSources(listOf(usd,eur));MarketRepository(context).refresh();val previous=s.health(eur.id)
   s.upsert(usd.copy(jsonPath="$.missing"))
   assertEquals(previous,s.health(eur.id));assertEquals(server.price+1000,MarketStore(context).visible(s).eur.value)
   assertNull(MarketStore(context).visible(s).usd.value)
  }
 }
 @Test fun unsafeLegacyCacheIsQuarantinedEvenWithOptIn() {
  val old=SourceConfig("unsafe","مثقال",Assets.GOLD18,"https://example.org",regex="([0-9]+)")
  SecretStore(context).put("sources",org.json.JSONArray().put(old.json()).toString())
  MarketStore(context).save(MarketSnapshot(gold18=Quote("طلای ۱۸",2026120211L,source="مثقال",timestamp=System.currentTimeMillis(),sourceIds=setOf("unsafe"))))
  context.getSharedPreferences("source_settings",0).edit().remove("binding_migration").putBoolean("show_cached",true).commit()
  val s=SourceStore(context);assertTrue(s.loadManualSources().single().needsReview);assertFalse(s.hasAnyActiveSource());assertNull(MarketStore(context).visible(s).gold18.value)
 }
 @Test fun reopeningAutomaticModeRestartsStoppedService() {
  FixtureServer().use { server->val s=SourceStore(context);s.upsert(SourceConfig("resume","Resume",Assets.USD,server.url+"/price",jsonPath="$.price"));s.refreshMode="INTERVAL";s.refreshSeconds=20
   compose.activityRule.scenario.moveToState(androidx.lifecycle.Lifecycle.State.CREATED)
   compose.activityRule.scenario.moveToState(androidx.lifecycle.Lifecycle.State.RESUMED)
   val deadline=System.currentTimeMillis()+10000;while(server.requests.get()==0&&System.currentTimeMillis()<deadline) Thread.sleep(100)
   assertTrue(server.requests.get()>0);assertTrue(LiveRefreshService.running)
   s.refreshMode="MANUAL";compose.runOnUiThread { RefreshController.apply(compose.activity) }
  }
 }
 @Test fun cleanInstallAndAllScreens() {
  compose.onNodeWithText("هیچ منبع فعالی تعریف نشده است").assertExists();compose.onNodeWithText("آبشده",useUnmergedTree=true).assertExists();screenshot("01-market-empty")
  listOf("نمودار" to "02-chart-empty","هشدارها" to "03-alerts-empty","محاسبه" to "04-calculator","تنظیمات" to "05-sources").forEach { (t,n)->compose.onNodeWithContentDescription(t).performClick();screenshot(n) }
  compose.onNodeWithText("ویجت",useUnmergedTree=true).performClick();screenshot("06-widget-studio")
 }
 @Test fun discoveryEditorAndResponsiveWidgets() {
  compose.onNodeWithContentDescription("تنظیمات").performClick()
  compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("افزودن منبع"))
  compose.onNodeWithText("افزودن منبع").performClick()
  compose.onNodeWithText("شناسایی خودکار قیمت‌ها").assertExists();screenshot("12-auto-source-editor")
  val dir=File(context.getExternalFilesDir(null),"qa").apply { mkdirs() }
  val quotes=listOf(Quote("آبشده",82600000,unit="تومان / مثقال",source="QA fixture",timestamp=System.currentTimeMillis(),changePercent=.81,direction=1),Quote("طلای ۱۸",null),Quote("دلار",105600,source="QA fixture",timestamp=System.currentTimeMillis(),cached=true))
  listOf(720 to 360,720 to 540,360 to 360).forEach { (w,h)->
   val b=WidgetRenderer.render(context,WidgetOptions(assets=listOf(Assets.ABSHODEH,Assets.GOLD18,Assets.USD),rows=3),quotes,w,h)
   File(dir,"widget-responsive-${w}x${h}.png").outputStream().use { b.compress(Bitmap.CompressFormat.PNG,100,it) }
  }
 }
 @Test fun customAssetPersistsAndHonorsCachePolicy() {
  val s=SourceStore(context);val asset=Assets.custom("نقره ۹۹۹","تومان / گرم")
  s.upsert(SourceConfig("silver","نقره",asset,"https://example.org",cssSelector=".price"))
  val q=Quote(Assets.label(asset),350125,unit=Assets.unit(asset),source="QA fixture",timestamp=System.currentTimeMillis(),sourceIds=setOf("silver"),decimals=2)
  val m=MarketStore(context);m.save(MarketSnapshot().withQuote(asset,q));assertEquals(q,m.visible(s).quoteFor(asset))
  s.delete("silver");assertNull(m.visible(s).quoteFor(asset).value);s.showCached=true;assertTrue(m.visible(s).quoteFor(asset).cached)
 }
 @Test fun cacheUpgradeAndSecretsMigration() {
  context.getSharedPreferences("source_settings",0).edit().putString("custom_sources","""[{"id":"secret","name":"Test","asset":"usd","url":"https://example.com","password":"secret-pass","apiKey":"secret-api"}]""").commit()
  context.getSharedPreferences("settings",0).edit().putString("tala_api_key","legacy-tala").commit()
  val s=SourceStore(context);val m=MarketStore(context)
  assertEquals("secret-pass",s.loadSources().single().password);assertEquals("legacy-tala",m.talaApiKey)
  assertFalse(context.getSharedPreferences("source_settings",0).contains("custom_sources"));assertFalse(context.getSharedPreferences("settings",0).contains("tala_api_key"))
  val encrypted=context.getSharedPreferences("encrypted_secrets",0).all.toString();assertFalse(encrypted.contains("secret-pass"));assertFalse(encrypted.contains("secret-api"))
  m.save(MarketSnapshot(abshodeh=Quote("آبشده",100,timestamp=System.currentTimeMillis())))
  assertNull(m.visible(s).abshodeh.value);s.showCached=true;assertTrue(m.visible(s).abshodeh.cached);m.clear();assertNull(m.load().abshodeh.value)
 }
 @Test fun realHttpCustomInvalidOfflineAndJustSwitch() = runBlocking {
  FixtureServer().use { server->val s=SourceStore(context);val cfg=SourceConfig("fixture","Fixture",Assets.USD,server.url+"/price",jsonPath="$.price");s.upsert(cfg)
   val good=SourceTester(context).test(cfg);assertTrue(good.ok);assertEquals(200,good.httpStatus);assertEquals(123400L,good.lastValue)
   val bad=SourceTester(context).test(cfg.copy(url=server.url+"/broken"));assertFalse(bad.ok);assertEquals(500,bad.httpStatus)
   MarketRepository(context).refresh();assertEquals(123400L,MarketStore(context).visible(s).usd.value)
   s.showCached=true;server.failing=true;MarketRepository(context).refresh();assertEquals(123400L,MarketStore(context).load().usd.value);assertTrue(MarketStore(context).visible(s).usd.cached)
   server.failing=false;s.delete(cfg.id);s.justUrl=server.url+"/telegram";s.justEnabled=true;MarketRepository(context).refresh();assertEquals(82600000L,MarketStore(context).visible(s).abshodeh.value)
   s.justEnabled=false;s.showCached=false;assertNull(MarketStore(context).visible(s).abshodeh.value)
   s.talaEnabled=true;assertFalse(SourceTester(context).tala(server.url+"/price","").ok)
  }
 }
 @Test fun manualAppAndWidgetEventsNeverFetch() { FixtureServer().use { server->val s=SourceStore(context);s.upsert(SourceConfig("fixture","Fixture",Assets.USD,server.url+"/price",jsonPath="$.price"));s.refreshMode="MANUAL"
  MarketWidgetReceiver().onUpdate(context,AppWidgetManager.getInstance(context),intArrayOf());RefreshController.apply(context,true);BootReceiver().onReceive(context,Intent(Intent.ACTION_BOOT_COMPLETED));assertEquals(0,server.requests.get())
  runBlocking { MarketRepository(context).refresh() };assertEquals(1,server.requests.get())
 } }
 @Test fun widgetThemesAndAllAppearanceOptionsRender() {
  val q=listOf(Quote("آبشده",82600000,source="QA fixture",timestamp=System.currentTimeMillis(),changePercent=.81,direction=1));val dir=File(context.getExternalFilesDir(null),"qa").apply { mkdirs() }
  listOf("AMOLED","DARK","LIGHT").forEach { theme->val o=WidgetOptions(assets=listOf(Assets.ABSHODEH),theme=theme,rows=1);val b=WidgetRenderer.render(context,o,q,720,360);File(dir,"widget-$theme.png").outputStream().use { b.compress(Bitmap.CompressFormat.PNG,100,it) };assertTrue(android.graphics.Color.alpha(b.getPixel(300,80))>0) }
  val transparent=WidgetRenderer.render(context,WidgetOptions(opacity=0,showHeader=false,showLive=false,showTime=false),emptyList(),720,360);assertEquals(0,android.graphics.Color.alpha(transparent.getPixel(300,80)))
  val b=WidgetRenderer.render(context,WidgetOptions(fontSize=24,accent="#53A4FF",text="#FFFFFF",background="#152F42",opacity=55,padding=24,radius=35),q,720,440);File(dir,"widget-custom.png").outputStream().use { b.compress(Bitmap.CompressFormat.PNG,100,it) }
 }
 @Test fun marketAndChartWithExplicitQaFixtures() {
  val s=SourceStore(context);s.justEnabled=true;val now=System.currentTimeMillis();var snapshot=MarketSnapshot(updatedAt=now)
  mapOf(Assets.ABSHODEH to 82600000L,Assets.GOLD18 to 19068725L,Assets.GRAM to 19068725L,Assets.COIN_CASH to 187200000L,Assets.USD to 105600L,Assets.EUR to 122400L,Assets.USDT to 106100L,Assets.OUNCE to 417075L).forEach { (a,v)->snapshot=snapshot.withQuote(a,Quote(Assets.label(a),v,source="QA fixture",timestamp=now,changePercent=.81,direction=1,sourceIds=setOf("JUST"),decimals=if(a==Assets.OUNCE) 2 else 0)) }
  MarketStore(context).save(snapshot);PriceHistoryDb(context).use { db->Assets.all.forEach { a->val q=snapshot.quoteFor(a);q.value?.let { value->repeat(60) { i->db.record(a,q.copy(value=value-(60-i)*maxOf(1,value/10000)),now-(60-i)*60000) } } } }
  screenshot("07-market-qa-fixture");compose.onNodeWithContentDescription("نمودار").performClick();screenshot("08-chart-qa-fixture")
  compose.onNodeWithContentDescription("محاسبه").performClick();compose.onAllNodes(hasSetTextAction())[0].performTextInput("12.5");compose.runOnUiThread { (compose.activity.getSystemService(android.content.Context.INPUT_METHOD_SERVICE) as android.view.inputmethod.InputMethodManager).hideSoftInputFromWindow(compose.activity.window.decorView.windowToken,0) };device.waitForIdle(2000);Thread.sleep(700);if(device.hasObject(androidx.test.uiautomator.By.pkg("com.google.android.inputmethod.latin"))) device.pressBack();screenshot("09-calculator-qa-fixture")
  compose.onNodeWithContentDescription("هشدارها").performClick();compose.onNodeWithText("هشدار جدید").performClick();screenshot("11-alert-editor")
 }
 @Test fun bootDoesNotStartAndroid15ForegroundService() { val s=SourceStore(context);s.justEnabled=true;s.refreshMode="INTERVAL";s.refreshSeconds=20;BootReceiver().onReceive(context,Intent(Intent.ACTION_BOOT_COMPLETED));assertTrue(s.livePaused);assertTrue(s.refreshError.isNotBlank()) }
 @Test fun launcherWidgetOnlyRendersOnPriceChange() = runBlocking {
  device.executeShellCommand("appwidget grantbind --package ${context.packageName} --user 0");val host=AppWidgetHost(context,731);val id=host.allocateAppWidgetId();val manager=AppWidgetManager.getInstance(context);assertTrue(manager.bindAppWidgetIdIfAllowed(id,ComponentName(context,MarketWidgetReceiver::class.java)))
  manager.updateAppWidgetOptions(id,android.os.Bundle().apply { putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH,360);putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH,360);putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT,200);putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT,200) })
  try { FixtureServer().use { server->val s=SourceStore(context);s.upsert(SourceConfig("fixture","Fixture",Assets.USD,server.url+"/price",jsonPath="$.price"));s.saveWidgetOptions(WidgetOptions(assets=listOf(Assets.USD),rows=1));s.refreshMode="CHANGE"
   MarketRepository(context).refresh();val prefs=context.getSharedPreferences("widget_render",0);val first=prefs.getLong("render_$id",0);assertTrue(first>0);MarketRepository(context).refresh();assertEquals(first,prefs.getLong("render_$id",0))
   compose.runOnUiThread { host.startListening();val view=host.createView(compose.activity,id,manager.getAppWidgetInfo(id));val frame=android.widget.FrameLayout(compose.activity);frame.contentDescription="Widget acceptance host";frame.setBackgroundColor(android.graphics.Color.DKGRAY);frame.addView(view,android.widget.FrameLayout.LayoutParams(android.view.ViewGroup.LayoutParams.MATCH_PARENT,(200*context.resources.displayMetrics.density).toInt()).apply { topMargin=(120*context.resources.displayMetrics.density).toInt() });compose.activity.setContentView(frame) }
   assertTrue(device.wait(androidx.test.uiautomator.Until.hasObject(androidx.test.uiautomator.By.desc("Widget acceptance host")),5000));device.waitForIdle(2000);Thread.sleep(700);val dir=File(context.getExternalFilesDir(null),"qa").apply { mkdirs() };assertTrue(device.takeScreenshot(File(dir,"10-launcher-remoteviews.png")))
  } } finally { host.stopListening();host.deleteAppWidgetId(id) }
 }
 @Test fun twentySecondForegroundPollingStopsWhenDisabled() { FixtureServer().use { server->val s=SourceStore(context);s.upsert(SourceConfig("fixture","Fixture",Assets.USD,server.url+"/price",jsonPath="$.price"));s.refreshMode="INTERVAL";s.refreshSeconds=20
  compose.runOnUiThread { RefreshController.apply(compose.activity,true) };device.pressHome();val deadline=System.currentTimeMillis()+65000;while(server.requests.get()<2&&System.currentTimeMillis()<deadline) Thread.sleep(250);assertTrue("Service must poll twice",server.requests.get()>=2)
  s.refreshMode="MANUAL";compose.runOnUiThread { RefreshController.apply(compose.activity) };assertFalse(s.livePaused)
 } }
 @Test fun android15TimeoutStopsWithoutCrash() { org.junit.Assume.assumeTrue(android.os.Build.VERSION.SDK_INT>=35)
  FixtureServer().use { server->val s=SourceStore(context);s.upsert(SourceConfig("fixture","Fixture",Assets.USD,server.url+"/price",jsonPath="$.price"));s.refreshMode="INTERVAL";s.refreshSeconds=20;device.executeShellCommand("device_config put activity_manager data_sync_fgs_timeout_duration 3000")
   try { compose.runOnUiThread { RefreshController.apply(compose.activity,true) };device.pressHome();val deadline=System.currentTimeMillis()+45000;while(!s.livePaused&&System.currentTimeMillis()<deadline) Thread.sleep(250);assertTrue("Timeout must pause live service",s.livePaused);assertTrue(s.refreshError.isNotBlank()) }
   finally { device.executeShellCommand("device_config delete activity_manager data_sync_fgs_timeout_duration") }
  }
 }
 private class FixtureServer:AutoCloseable {
  private val server=ServerSocket(0);val requests=AtomicInteger(0);@Volatile var failing=false;@Volatile var price=123400L;val url="http://127.0.0.1:${server.localPort}"
  private val thread=Thread { while(!server.isClosed) try { server.accept().use { socket->socket.soTimeout=3000;val input=socket.getInputStream().bufferedReader();val path=input.readLine().orEmpty();var line=input.readLine();while(!line.isNullOrEmpty()) line=input.readLine();requests.incrementAndGet();val bad=failing||path.contains("broken")
   val body=if(path.contains("telegram")) "<div class='tgme_widget_message_text'>#ابشده حواله 82,600,000<br>#گرم طلا 19,068,725</div>" else if(path.contains("multi")) """{"usd":$price,"eur":${price+1000}}""" else """{"price":$price}""";val bytes=body.toByteArray();socket.getOutputStream().apply { write("HTTP/1.1 ${if(bad) "500 Error" else "200 OK"}\r\nContent-Length: ${bytes.size}\r\nConnection: close\r\n\r\n".toByteArray());write(bytes);flush() }
  } } catch(e:Exception) { if(!server.isClosed) throw e } }.apply { isDaemon=true;start() }
  override fun close() { server.close();thread.join(1000) }
 }
}
