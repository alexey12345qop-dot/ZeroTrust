package com.zerotrust

import android.net.Uri
import android.provider.ContactsContract
import android.telecom.Call
import android.telecom.CallScreeningService

class CallBlockerService : CallScreeningService() {

    override fun onScreenCall(callDetails: Call.Details) {

        if (callDetails.callDirection != Call.Details.DIRECTION_INCOMING) {
            return
        }

        val enabled = getSharedPreferences(
            MainActivity.PREFS_NAME,
            MODE_PRIVATE
        ).getBoolean(
            MainActivity.BLOCKER_ENABLED,
            false
        )

        // Если блокировщик выключен, пропускаем все звонки.
        if (!enabled) {
            respondToCall(
                callDetails,
                CallResponse.Builder()
                    .setDisallowCall(false)
                    .setRejectCall(false)
                    .setSkipCallLog(false)
                    .setSkipNotification(false)
                    .build()
            )
            return
        }

        val number: String? = callDetails.handle
            ?.takeIf { it.scheme == "tel" }
            ?.schemeSpecificPart

        val allowed = number != null && isContact(number)

        val response = CallResponse.Builder()
            .setDisallowCall(!allowed)
            .setRejectCall(!allowed)
            .setSkipCallLog(!allowed)
            .setSkipNotification(!allowed)
            .build()

        respondToCall(callDetails, response)
    }

    private fun isContact(number: String): Boolean {

        val lookupUri = Uri.withAppendedPath(
            ContactsContract.PhoneLookup.CONTENT_FILTER_URI,
            Uri.encode(number)
        )

        return try {
            contentResolver.query(
                lookupUri,
                arrayOf(ContactsContract.PhoneLookup._ID),
                null,
                null,
                null
            )?.use { cursor ->
                cursor.moveToFirst()
            } ?: false

        } catch (e: SecurityException) {
            false
        }
    }
}
