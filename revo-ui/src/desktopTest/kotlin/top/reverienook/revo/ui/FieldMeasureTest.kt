// SPDX-License-Identifier: GPL-3.0-or-later
package top.reverienook.revo.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalComposeUiApi::class)
class FieldMeasureTest {
    @Test
    fun labeledFieldsSupportMenuAndRowIntrinsicMeasurement() {
        for (intrinsic in IntrinsicSize.entries) {
            var size = IntSize.Zero
            val scene = ImageComposeScene(320, 160) {
                RevoTheme {
                    Column(Modifier.width(intrinsic).height(intrinsic)) {
                        RevoTextInput("Ink", {}, "Name", Modifier.onSizeChanged { size = it }, label = "Brush")
                    }
                }
            }
            try {
                scene.render().close()
                assertEquals(IntSize(280, 64), size, intrinsic.name)
            } finally {
                scene.close()
            }
        }
    }
}
