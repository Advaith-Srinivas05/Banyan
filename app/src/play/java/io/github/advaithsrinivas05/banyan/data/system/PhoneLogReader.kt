package io.github.advaithsrinivas05.banyan.data.system

import io.github.advaithsrinivas05.banyan.domain.PhoneCall
import io.github.advaithsrinivas05.banyan.domain.PhoneText
import javax.inject.Inject

/** Google Play only lets default dialer and SMS apps read these, so this build logs catch-ups by hand only. */
class PhoneLogReader
@Inject
constructor() {
    val available = false

    fun callsAllowed() = false

    fun textsAllowed() = false

    fun calls(): List<PhoneCall> = emptyList()

    fun texts(): List<PhoneText> = emptyList()
}
