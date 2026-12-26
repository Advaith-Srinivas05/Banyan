package io.github.advaithsrinivas05.banyan.data.system

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.provider.CallLog.Calls
import android.provider.Telephony.Sms
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.advaithsrinivas05.banyan.domain.PhoneCall
import io.github.advaithsrinivas05.banyan.domain.PhoneText
import javax.inject.Inject

/** Reads the call log and who texted when. Message bodies are never queried. Returns nothing without the permission. */
class PhoneLogReader
@Inject
constructor(@ApplicationContext private val context: Context) {
    /** Whether this build can read the call log and texts at all (the play build can't). */
    val available = true

    fun callsAllowed() = granted(Manifest.permission.READ_CALL_LOG)

    fun textsAllowed() = granted(Manifest.permission.READ_SMS)

    private fun granted(permission: String) = context.checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED

    /** Every call the phone still keeps, blocked ones left out. */
    fun calls(): List<PhoneCall> {
        if (!callsAllowed()) return emptyList()
        val columns = arrayOf(Calls._ID, Calls.NUMBER, Calls.DATE, Calls.TYPE, Calls.DURATION)
        return context.contentResolver.query(Calls.CONTENT_URI, columns, "${Calls.TYPE} != ${Calls.BLOCKED_TYPE}", null, null)?.use { c ->
            buildList {
                while (c.moveToNext()) {
                    val number = c.getString(1) ?: continue
                    add(PhoneCall(c.getLong(0), number, c.getLong(2), c.getInt(3) == Calls.OUTGOING_TYPE, c.getInt(4)))
                }
            }
        }.orEmpty()
    }

    /** Sent and received texts: number, time and direction only. */
    fun texts(): List<PhoneText> {
        if (!textsAllowed()) return emptyList()
        val columns = arrayOf(Sms.ADDRESS, Sms.DATE, Sms.TYPE)
        val where = "${Sms.TYPE} IN (${Sms.MESSAGE_TYPE_INBOX}, ${Sms.MESSAGE_TYPE_SENT})"
        return context.contentResolver.query(Sms.CONTENT_URI, columns, where, null, null)?.use { c ->
            buildList {
                while (c.moveToNext()) {
                    val number = c.getString(0) ?: continue
                    add(PhoneText(number, c.getLong(1), c.getInt(2) == Sms.MESSAGE_TYPE_SENT))
                }
            }
        }.orEmpty()
    }
}
