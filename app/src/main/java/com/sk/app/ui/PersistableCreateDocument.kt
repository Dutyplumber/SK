package com.sk.app.ui

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.result.contract.ActivityResultContract

/**
 * `ACTION_CREATE_DOCUMENT` that asks for a **persistable** URI grant.
 *
 * The stock `ActivityResultContracts.CreateDocument` sends a bare intent.
 * Without [Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION] the system hands out a
 * permission that dies with the process, and `takePersistableUriPermission`
 * throws `SecurityException`. The flag is what makes the grant survive a
 * restart — which is the point of remembering the document: the file is
 * written to again on the next export, without the picker.
 *
 * `CreateDocument` cannot overwrite an existing document — the system appends
 * `(1)` to the name instead. That is why the app remembers the created document
 * and writes to it directly afterwards.
 */
class PersistableCreateDocument : ActivityResultContract<String, Uri?>() {

    override fun createIntent(context: Context, input: String): Intent =
        Intent(Intent.ACTION_CREATE_DOCUMENT)
            .addCategory(Intent.CATEGORY_OPENABLE)
            .setType("*/*")
            .putExtra(Intent.EXTRA_TITLE, input)
            .addFlags(PERSISTABLE_GRANT_FLAGS)

    override fun parseResult(resultCode: Int, intent: Intent?): Uri? =
        intent?.takeIf { resultCode == Activity.RESULT_OK }?.data
}

private const val PERSISTABLE_GRANT_FLAGS =
    Intent.FLAG_GRANT_READ_URI_PERMISSION or
        Intent.FLAG_GRANT_WRITE_URI_PERMISSION or
        Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION
