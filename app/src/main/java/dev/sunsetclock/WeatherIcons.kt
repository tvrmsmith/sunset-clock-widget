package dev.sunsetclock

/** Maps WMO weather codes (used by Open-Meteo) to the widget's vector icons. */
object WeatherIcons {
    fun forCode(code: Int, isDay: Boolean): Int = when (code) {
        0 -> if (isDay) R.drawable.ic_wx_sun else R.drawable.ic_wx_moon
        1, 2 -> if (isDay) R.drawable.ic_wx_sun_cloud else R.drawable.ic_wx_moon_cloud
        3 -> R.drawable.ic_wx_cloud
        45, 48 -> R.drawable.ic_wx_fog
        in 51..57, in 61..67, in 80..82 -> R.drawable.ic_wx_rain
        in 71..77, 85, 86 -> R.drawable.ic_wx_snow
        95, 96, 99 -> R.drawable.ic_wx_storm
        else -> R.drawable.ic_wx_cloud
    }
}
