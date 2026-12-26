package io.github.advaithsrinivas05.banyan.domain

/** A web link for a social handle, or null when the platform has no known profile URL. A pasted link is used as is. */
fun socialUrl(platform: String, handle: String): String? {
    val h = handle.trim()
    if (h.startsWith("http://") || h.startsWith("https://")) return h
    val name = h.removePrefix("@")
    if (name.isEmpty()) return null
    return when (platform.trim().lowercase()) {
        "instagram" -> "https://instagram.com/$name"
        "x", "twitter" -> "https://x.com/$name"
        "facebook" -> "https://facebook.com/$name"
        "linkedin" -> "https://linkedin.com/in/$name"
        "snapchat" -> "https://snapchat.com/add/$name"
        "telegram" -> "https://t.me/$name"
        "whatsapp" -> whatsAppUrl(name)
        else -> null
    }
}

/** wa.me needs the number with country code and digits only. */
fun whatsAppUrl(number: String): String? = number.filter(Char::isDigit).takeIf { it.length >= 7 }?.let { "https://wa.me/$it" }
