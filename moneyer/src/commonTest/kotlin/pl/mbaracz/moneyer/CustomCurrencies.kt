package pl.mbaracz.moneyer

import kotlinx.serialization.Serializable

@Serializable(with = PointsSerializer::class) object Points : Currency<Points>("PTS", 0)

object PointsSerializer : CurrencySerializer<Points>(Points)

@Serializable(with = UnitPriceUsdSerializer::class)
object UnitPriceUsd : Currency<UnitPriceUsd>("USD", 4)

object UnitPriceUsdSerializer : CurrencySerializer<UnitPriceUsd>(UnitPriceUsd)

object Bitcoin : Currency<Bitcoin>("BTC", 8)

object Wei : Currency<Wei>("ETH", 18)
