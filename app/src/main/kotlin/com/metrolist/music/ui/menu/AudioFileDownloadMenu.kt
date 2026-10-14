/**
 * 7xTune Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.music.ui.menu

import android.widget.Toast
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.metrolist.innertube.utils.parseCookieString
import com.metrolist.music.LocalDownloadUtil
import com.metrolist.music.R
import com.metrolist.music.constants.InnerTubeCookieKey
import com.metrolist.music.models.MediaMetadata
import com.metrolist.music.ui.component.Material3MenuItemData
import com.metrolist.music.utils.rememberPreference

/**
 * A distinct account-gated action for exporting a regular audio file. The existing
 * "Save offline" action continues to mean in-app offline playback.
 */
@Composable
internal fun AudioFileDownloadMenuItem(
    mediaMetadata: MediaMetadata,
    onDismiss: () -> Unit,
): Material3MenuItemData {
    val context = LocalContext.current
    val downloadUtil = LocalDownloadUtil.current
    val (innerTubeCookie) = rememberPreference(InnerTubeCookieKey, "")
    val isLoggedIn = remember(innerTubeCookie) {
        "SAPISID" in parseCookieString(innerTubeCookie)
    }

    return Material3MenuItemData(
        title = { Text(text = stringResource(R.string.download_audio_file)) },
        description = {
            Text(
                text = stringResource(
                    if (isLoggedIn) R.string.download_file_desc else R.string.download_file_sign_in_required,
                ),
            )
        },
        icon = {
            Icon(
                painter = painterResource(R.drawable.download),
                contentDescription = null,
            )
        },
        onClick = {
            if (isLoggedIn) {
                downloadUtil.downloadAudioFile(mediaMetadata)
            } else {
                Toast.makeText(context, R.string.download_file_sign_in_required, Toast.LENGTH_LONG).show()
            }
            onDismiss()
        },
    )
}
