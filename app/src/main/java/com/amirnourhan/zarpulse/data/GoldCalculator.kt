package com.amirnourhan.zarpulse.data
import java.math.BigDecimal
import java.math.RoundingMode
object GoldCalculator {
 data class Result(val value:BigDecimal,val equivalent18:BigDecimal,val grams:BigDecimal)
 fun calculate(weight:String,purity:String,price18:String,mithqal:Boolean=false):Result?=runCatching {
  val w=PriceExtraction.normalize(weight).toBigDecimal();val p=PriceExtraction.normalize(purity).toBigDecimal();val price=PriceExtraction.normalize(price18).toBigDecimal()
  require(w>=BigDecimal.ZERO&&price>=BigDecimal.ZERO&&p>BigDecimal.ZERO&&p<=BigDecimal(1000))
  val fraction=if(p<=BigDecimal(24)) p.divide(BigDecimal(24),12,RoundingMode.HALF_UP) else p.divide(BigDecimal(1000))
  val grams=w.multiply(if(mithqal) BigDecimal("4.6083") else BigDecimal.ONE);val eq=grams.multiply(fraction).divide(BigDecimal("0.75"),12,RoundingMode.HALF_UP)
  Result(eq.multiply(price).setScale(0,RoundingMode.HALF_UP),eq,grams)
 }.getOrNull()
}
