package com.sc.app.ui

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.result.contract.ActivityResultContract

/**
 * `ACTION_CREATE_DOCUMENT`, который просит **переживающую перезапуск** передачу
 * прав на URI.
 *
 * Штатный `ActivityResultContracts.CreateDocument` отправляет голый intent. Без
 * [Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION] система выдаёт разрешение,
 * которое умирает вместе с процессом, и `takePersistableUriPermission` бросает
 * `SecurityException`. Именно этот флаг позволяет предоставлению пережить
 * перезапуск — а в этом и смысл запоминания документа: при следующей выгрузке
 * файл пишется заново, без пикера.
 *
 * `CreateDocument` не умеет перезаписывать существующий документ — система
 * дописывает к имени `(1)`. Вот почему приложение запоминает созданный документ
 * и потом пишет в него напрямую.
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
