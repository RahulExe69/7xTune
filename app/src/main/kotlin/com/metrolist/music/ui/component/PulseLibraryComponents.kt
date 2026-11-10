/**
 * Native 7xTune Library composition primitives.
 */

package com.metrolist.music.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.metrolist.music.R
import com.metrolist.music.ui.theme.SevenXTunePalette

@Composable
fun PulseLibraryControls(
    filterContent: @Composable () -> Unit,
    headerContent: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
    ) {
        PulseSectionHeader(
            eyebrow = stringResource(R.string.sevenx_library_browse_eyebrow),
            title = stringResource(R.string.sevenx_library_browse_title),
            modifier = Modifier.padding(top = 12.dp),
        )
        filterContent()
        Spacer(modifier = Modifier.height(8.dp))
        headerContent()
    }
}

@Composable
fun PulseLibraryHeader(
    modifier: Modifier = Modifier,
) {
    MidnightScreenHeading(
        eyebrow = stringResource(R.string.sevenx_library_kicker),
        title = stringResource(R.string.sevenx_library_title),
        subtitle = stringResource(R.string.sevenx_library_subtitle),
        modifier = modifier.padding(horizontal = 16.dp, vertical = 12.dp),
    )
}
