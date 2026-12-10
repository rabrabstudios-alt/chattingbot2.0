package com.example.data

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.ContactsContract

data class PickedPhoneContact(
    val name: String,
    val phoneNumber: String,
)

object ContactIntentHelper {

    fun buildPickPhoneContactIntent(): Intent =
        Intent(Intent.ACTION_PICK, ContactsContract.CommonDataKinds.Phone.CONTENT_URI)

    fun readPickedPhoneContact(context: Context, data: Intent?): PickedPhoneContact? {
        val contactUri = data?.data ?: return null
        val projection = arrayOf(
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
            ContactsContract.CommonDataKinds.Phone.NUMBER,
        )
        return runCatching {
            context.contentResolver.query(contactUri, projection, null, null, null)?.use { cursor ->
                if (!cursor.moveToFirst()) return null
                val nameIndex = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
                val numberIndex = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
                val rawName = if (nameIndex >= 0) cursor.getString(nameIndex).orEmpty() else ""
                val rawNumber = if (numberIndex >= 0) cursor.getString(numberIndex).orEmpty() else ""
                val cleanNumber = sanitizePhoneNumber(rawNumber)
                if (cleanNumber.length < 3) return null
                PickedPhoneContact(
                    name = rawName.trim().ifBlank { cleanNumber }.take(60),
                    phoneNumber = cleanNumber.take(32),
                )
            }
        }.getOrNull()
    }

    fun dialContactNumber(context: Context, phoneNumber: String): Result<Unit> {
        val clean = sanitizePhoneNumber(phoneNumber)
        if (clean.length < 3) {
            return Result.failure(IllegalArgumentException("Enter a valid phone number to call."))
        }
        val intent = Intent(Intent.ACTION_DIAL, Uri.fromParts("tel", clean, null)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            context.startActivity(intent)
            Result.success(Unit)
        } catch (_: ActivityNotFoundException) {
            Result.failure(IllegalStateException("No phone dialer app is available on this device."))
        }
    }

    fun openSmsComposer(context: Context, phoneNumber: String, messageBody: String): Result<Unit> {
        val clean = sanitizePhoneNumber(phoneNumber)
        if (clean.length < 3) {
            return Result.failure(IllegalArgumentException("Enter a valid phone number to message."))
        }
        val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:${Uri.encode(clean)}")).apply {
            putExtra("sms_body", messageBody.trim())
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            context.startActivity(intent)
            Result.success(Unit)
        } catch (_: ActivityNotFoundException) {
            Result.failure(IllegalStateException("No messaging app is available on this device."))
        }
    }

    fun sanitizePhoneNumber(raw: String): String =
        raw.trim().filterIndexed { idx, ch ->
            ch.isDigit() || (ch == '+' && idx == 0) || ch == '-' || ch == ' ' || ch == '(' || ch == ')'
        }.trim()
}
