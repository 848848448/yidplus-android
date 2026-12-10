package com.yidplus.app.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yidplus.app.data.Api
import com.yidplus.app.data.Res
import com.yidplus.app.data.objects
import com.yidplus.app.data.str
import com.yidplus.app.data.strOrNull
import org.json.JSONObject

// Removed video channels: the per-creator blocklist (/api/admin/blocked-creators).
// A creator removed from Channels -> Videos lands here; Unblock puts it back in
// the creators list and in Shorts. Non-admins never reach this page: it is only
// linked from the Admin hub.
class BlockedVideoChannelsPage : PageScreen() {
  override val perfName = "BlockedVideoChannels"
  override fun equals(other: Any?) = other is BlockedVideoChannelsPage
  override fun hashCode() = 419

  @Composable override fun Content() {
    val c = ctx()
    val scope = rememberCoroutineScope()
    val res = remember { Res("/api/admin/blocked-creators") { it } }
    AdminList("Removed video channels", sub = "Video channels removed from the list and Shorts", res = res, tick = 0) { d ->
      val hidden = d.optJSONArray("hidden").objects()
      if (hidden.isEmpty()) {
        item { Text("No video channels have been removed.", Modifier.padding(14.dp), color = MaterialTheme.colorScheme.onSurfaceVariant) }
      }
      items(hidden, key = { it.str("k") }) { o ->
        val key = o.str("k")
        val name = o.str("n").ifBlank { key }
        val avatar = o.strOrNull("a")
        val videos = o.optInt("v")
        Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
          SoThumb(avatar, name, 40.dp)
          Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
            Text(name, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface, maxLines = 1)
            Text(if (videos > 0) "$videos videos" else "Removed from the list and from Shorts", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
          }
          TextButton(onClick = {
            adminDo(c, scope, "Channel restored") {
              Api.post("/api/admin/blocked-creators", JSONObject().put("id", key).put("hidden", false))
              res.load(force = true)
            }
          }) { Text("Unblock", color = MaterialTheme.colorScheme.primary) }
        }
      }
    }
  }
}
