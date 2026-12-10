package com.yidplus.app.ui

import android.net.Uri
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.yidplus.app.data.Api
import com.yidplus.app.data.Session
import com.yidplus.app.data.objects
import com.yidplus.app.data.str
import com.yidplus.app.data.strOrNull
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.json.JSONObject

/**
 * Native admin screens (2.31.2): App settings, App updates and Ads control.
 *
 * They use the same endpoints as the web admin panel, and no server endpoint
 * was changed or added for them:
 * - Settings: GET /api/settings and PUT /api/settings {key, value}
 * - App updates: GET/POST /api/admin/app-update, tester search
 *   GET /api/admin/users?search=<q>&limit=10
 * - Ads control: GET/POST /api/admin/ads-control {settings: {...}}
 * The server still enforces admin/owner access on every one of these calls;
 * the screens are only linked from the admin area, and the owner-only ones
 * are only linked for the owner (and co-owner where the server allows it).
 */
internal fun adminSettingOn(value: String?, defaultOn: Boolean = false): Boolean = when (value?.lowercase()) { "1", "true", "on", "yes" -> true; "0", "false", "off", "no" -> false; else -> defaultOn }
  

private fun adminSettingIsBool(value: String?): Boolean =
  value == "1" || value == "0" || value.equals("true", ignoreCase = true) ||
    value.equals("false", ignoreCase = true) || value == "on" || value == "off" ||
    value == "yes" || value == "no"

private fun adminIsOwnerOrCoOwner(): Boolean =
  adminIsOwner || Session.me?.role == "co-owner"

private fun adminPrettyKey(key: String): String =
  key.split("_").joinToString(" ") { it.replaceFirstChar { c -> c.uppercaseChar() } }

@Composable
private fun AdminNoAccess(text: String) {
  SettingsPage("Admin", sub = "YID PLUS control center") {
    Text(text, modifier = Modifier.padding(16.dp))
  }
}

@Composable
private fun AdminBuildInfo(build: JSONObject?) {
  if (build == null || build.optInt("versionCode") == 0) {
    Text("No build yet", modifier = Modifier.padding(16.dp, 8.dp))
    return
  }
  val name = build.strOrNull("versionName") ?: "?"
  val code = build.optInt("versionCode")
  Text("Version $name ($code)", modifier = Modifier.padding(16.dp, 8.dp))
  build.strOrNull("notes")?.takeIf { it.isNotBlank() }?.let {
    Text(it, modifier = Modifier.padding(16.dp, 4.dp))
  }
  build.strOrNull("apk")?.let {
    Text("APK: $it", modifier = Modifier.padding(16.dp, 4.dp))
  }
  build.strOrNull("sha256")?.let {
    Text("SHA-256: ${it.take(16)}...", modifier = Modifier.padding(16.dp, 4.dp))
  }
  build.strOrNull("loaded_at")?.let {
    Text("Loaded: $it", modifier = Modifier.padding(16.dp, 4.dp))
  }
}

/**
 * App settings: the same toggles and fields the web admin Settings section has,
 * read and written through GET /api/settings and PUT /api/settings {key, value}.
 * Feature toggles (feat_*) already live on the Admin page, and the ads_* keys
 * are handled by [AdminAdsControlPage], so they are not repeated here.
 */
class AdminSettingsPage : PageScreen() {
  override fun equals(other: Any?) = other is AdminSettingsPage
  override fun hashCode() = 401

  @Composable
  override fun Content() {
    if (!adminIsOwner) {
      AdminNoAccess("Only the owner can change app settings.")
      return
    }
    val c = ctx()
    val scope = rememberCoroutineScope()
    var settings by remember { mutableStateOf<JSONObject?>(null) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var editKey by remember { mutableStateOf<String?>(null) }
    var editNumeric by remember { mutableStateOf(false) }
    var editMulti by remember { mutableStateOf(false) }
    var draft by remember { mutableStateOf("") }

    fun load() {
      scope.launch {
        loading = true
        error = null
        runCatching { Api.get("/api/settings") }.onSuccess { j ->
          settings = j.optJSONObject("settings") ?: JSONObject()
          loading = false
        }.onFailure { e ->
          error = Api.friendly(e)
          loading = false
        }
      }
    }
    LaunchedEffect(Unit) { load() }

    fun saveSetting(key: String, value: String) {
      adminDo(c, scope, "Saved") {
        Api.put("/api/settings", JSONObject().put("key", key).put("value", value))
        load()
      }
    }

    // The toggles the web admin Settings section offers (js/admin.js).
    val toggles = listOf(
      Triple("registration_open", "Registration", "Let new people sign up"),
      Triple("welcome_enabled", "Welcome message", "Show the welcome message to new members"),
      Triple("support_chat_enabled", "Support chat", "Let members message support from the app"),
      Triple("support_chat_sound_enabled", "Support chat sound", "Play a sound for new support messages")
    )
    // The plain fields the web admin Settings section offers.
    val fields = listOf(
      Triple("app_title", "App title", "Name shown in the app"),
      Triple("welcome_message", "Welcome message text", "Message shown to new members"),
      Triple("register_rate_max", "Sign-up rate limit", "Max sign-ups per hour"),
      Triple("email_from_name", "Email sender name", "Name on emails sent to members"),
      Triple("email_verify_subject", "Verification email subject", "Subject of the verification email"),
      Triple("email_verify_intro", "Verification email intro", "First line of the verification email")
    )

    SettingsPage("App settings", sub = "Site settings, same as the web admin panel", scrollState = AdminScroll.adminSettings) {
      if (loading) {
        Text("Loading...", modifier = Modifier.padding(16.dp))
      } else if (error != null) {
        Text(error!!, modifier = Modifier.padding(16.dp))
        PrimaryButton("Try again", { load() })
      } else {
        val s = settings ?: JSONObject()
        SettingsCard("Toggles") {
          toggles.forEachIndexed { i, (key, label, sub) ->
            if (i > 0) RowDivider()
            val on = adminSettingOn(s.strOrNull(key), defaultOn = key != "welcome_enabled")
            SettingRow(Sym.Settings, label, sub, value = if (on) "On" else "Off") {
              saveSetting(key, adminSettingWrite(!on, s.strOrNull(key)))
            }
          }
          val known = (toggles.map { it.first } + fields.map { it.first }).toSet()
          val extraKeys = mutableListOf<String>()
          val keys = s.keys()
          while (keys.hasNext()) {
            val k = keys.next()
            if (k !in known && !k.startsWith("feat_") && !k.startsWith("ads_") &&
              adminSettingIsBool(s.strOrNull(k))
            ) extraKeys.add(k)
          }
          extraKeys.sorted().forEach { key ->
            RowDivider()
            val on = adminSettingOn(s.strOrNull(key))
            SettingRow(Sym.Settings, adminPrettyKey(key), null, value = if (on) "On" else "Off") {
              saveSetting(key, adminSettingWrite(!on, s.strOrNull(key)))
            }
          }
        }
        SettingsCard("Details") {
          fields.forEachIndexed { i, (key, label, sub) ->
            if (i > 0) RowDivider()
            val current = s.strOrNull(key) ?: "Not set"
            SettingRow(Sym.Settings, label, sub, value = current.take(40)) {
              editKey = key
              editNumeric = key == "register_rate_max"
              editMulti = key == "welcome_message" || key == "email_verify_intro"
              draft = s.strOrNull(key) ?: ""
            }
          }
        }
      }
    }
    if (editKey != null) {
      AlertDialog(
        onDismissRequest = { editKey = null },
        title = { Text(adminPrettyKey(editKey!!)) },
        text = {
          OutlinedTextField(
            value = draft,
            onValueChange = { draft = it },
            modifier = Modifier.fillMaxWidth(),
            singleLine = !editMulti,
            maxLines = if (editMulti) 5 else 1,
            keyboardOptions = KeyboardOptions(
              keyboardType = if (editNumeric) KeyboardType.Number else KeyboardType.Text
            )
          )
        },
        confirmButton = {
          TextButton(onClick = {
            val key = editKey!!
            if (editNumeric && draft.toIntOrNull() == null) {
              toast(c, "Enter a whole number")
              return@TextButton
            }
            editKey = null
            saveSetting(key, draft)
          }) { Text("Save") }
        },
        dismissButton = {
          TextButton(onClick = { editKey = null }) { Text("Cancel") }
        }
      )
    }
  }
}

/**
 * App updates: mirrors the web admin App Update panel exactly.
 * GET /api/admin/app-update {test, stable, testers}, POST with
 * action load_latest / promote / set_tester. Tester search uses
 * GET /api/admin/users?search=<q>&limit=10. Owner/co-owner only,
 * as enforced by the server.
 */
class AdminAppUpdatesPage : PageScreen() {
  override fun equals(other: Any?) = other is AdminAppUpdatesPage
  override fun hashCode() = 402

  @Composable
  override fun Content() {
    if (!adminIsOwnerOrCoOwner()) {
      AdminNoAccess("Only the owner can manage app updates.")
      return
    }
    val c = ctx()
    val scope = rememberCoroutineScope()
    var data by remember { mutableStateOf<JSONObject?>(null) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var q by remember { mutableStateOf("") }
    var results by remember { mutableStateOf<List<JSONObject>>(emptyList()) }
    var confirmLoad by remember { mutableStateOf(false) }
    var confirmPromote by remember { mutableStateOf(false) }

    fun load() {
      scope.launch {
        loading = true
        error = null
        runCatching { Api.get("/api/admin/app-update") }.onSuccess { j ->
          data = j
          loading = false
        }.onFailure { e ->
          error = Api.friendly(e)
          loading = false
        }
      }
    }
    LaunchedEffect(Unit) { load() }
    LaunchedEffect(q) {
      if (q.length < 2) {
        results = emptyList()
        return@LaunchedEffect
      }
      delay(300)
      runCatching {
        Api.get("/api/admin/users?search=" + Uri.encode(q) + "&limit=10")
      }.onSuccess { j ->
        results = (j.optJSONArray("users") ?: j.optJSONArray("data")).objects()
      }
    }

    fun setTester(userId: String, on: Boolean, done: String) {
      adminDo(c, scope, done) {
        Api.post(
          "/api/admin/app-update",
          JSONObject().put("action", "set_tester").put("user_id", userId).put("on", on)
        )
        q = ""
        results = emptyList()
        load()
      }
    }

    val test = data?.optJSONObject("test")
    val stable = data?.optJSONObject("stable")
    val testCode = test?.optInt("versionCode") ?: 0
    val stableCode = stable?.optInt("versionCode") ?: 0
    // Release is only possible when the test build is newer than stable.
    val canPromote = testCode > stableCode && testCode > 0
    val testName = test?.strOrNull("versionName") ?: "?"

    SettingsPage("App updates", sub = "Test builds and releases", scrollState = AdminScroll.appUpdates) {
      if (loading) {
        Text("Loading...", modifier = Modifier.padding(16.dp))
      } else if (error != null) {
        Text(error!!, modifier = Modifier.padding(16.dp))
        PrimaryButton("Try again", { load() })
      } else {
        SettingsCard("Test build") { AdminBuildInfo(test) }
        SettingsCard("Stable build") { AdminBuildInfo(stable) }
        PrimaryButton("Load latest build", { confirmLoad = true })
        Spacer(Modifier.height(8.dp))
        PrimaryButton("Release to everyone", { confirmPromote = true }, enabled = canPromote)
        if (!canPromote) {
          Text(
            "Release is available once the test build is newer than the stable build.",
            modifier = Modifier.padding(16.dp, 8.dp)
          )
        }
        SettingsCard("Testers") {
          val testers = data?.optJSONArray("testers").objects()
          if (testers.isEmpty()) {
            Text("No testers yet", modifier = Modifier.padding(16.dp, 8.dp))
          }
          testers.forEachIndexed { i, u ->
            if (i > 0) RowDivider()
            val name = u.strOrNull("name") ?: u.str("nickname")
            val email = u.strOrNull("email") ?: ""
            Row(
              modifier = Modifier.fillMaxWidth().padding(16.dp, 4.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              Column(Modifier.weight(1f)) {
                Text(name)
                if (email.isNotBlank()) Text(email)
              }
              TextButton(onClick = { setTester(u.str("id"), false, "Tester removed") }) {
                Text("Remove")
              }
            }
          }
        }
        SettingsCard("Add tester") {
          AdminSearchField(q, { q = it }, "Search by name or email")
          results.forEach { u ->
            AdminUserRow(u) { setTester(u.str("id"), true, "Tester added") }
          }
        }
      }
    }
    if (confirmLoad) {
      AlertDialog(
        onDismissRequest = { confirmLoad = false },
        title = { Text("Load latest build") },
        text = { Text("Load the latest release build as the test build? Only testers will get it.") },
        confirmButton = {
          TextButton(onClick = {
            confirmLoad = false
            adminDo(c, scope, "Test build updated") {
              Api.post("/api/admin/app-update", JSONObject().put("action", "load_latest"))
              load()
            }
          }) { Text("Load") }
        },
        dismissButton = {
          TextButton(onClick = { confirmLoad = false }) { Text("Cancel") }
        }
      )
    }
    if (confirmPromote) {
      AlertDialog(
        onDismissRequest = { confirmPromote = false },
        title = { Text("Release to everyone") },
        text = {
          Text("Release test build $testName ($testCode) to everyone? This replaces the stable build.")
        },
        confirmButton = {
          TextButton(onClick = {
            confirmPromote = false
            adminDo(c, scope, "Released to everyone") {
              Api.post("/api/admin/app-update", JSONObject().put("action", "promote"))
              load()
            }
          }) { Text("Release") }
        },
        dismissButton = {
          TextButton(onClick = { confirmPromote = false }) { Text("Cancel") }
        }
      )
    }
  }
}

/**
 * Ads control: the switches and caps from the web admin Ads panel,
 * through GET/POST /api/admin/ads-control {settings: {...}}.
 * Switches are written as "1"/"0" and caps as numbers, like the web panel.
 * Individual ads themselves are managed on the existing Ads page
 * (GET/POST/PUT/DELETE /api/admin/ads), not here.
 */
class AdminAdsControlPage : PageScreen() {
  override fun equals(other: Any?) = other is AdminAdsControlPage
  override fun hashCode() = 403

  @Composable
  override fun Content() {
    if (!adminIsOwnerOrCoOwner()) {
      AdminNoAccess("Only the owner can control ads.")
      return
    }
    val c = ctx()
    val scope = rememberCoroutineScope()
    var settings by remember { mutableStateOf<JSONObject?>(null) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var editCap by remember { mutableStateOf<String?>(null) }
    var draft by remember { mutableStateOf("") }

    fun load() {
      scope.launch {
        loading = true
        error = null
        runCatching { Api.get("/api/admin/ads-control") }.onSuccess { j ->
          settings = j.optJSONObject("settings") ?: j
          loading = false
        }.onFailure { e ->
          error = Api.friendly(e)
          loading = false
        }
      }
    }
    LaunchedEffect(Unit) { load() }

    fun saveAds(key: String, value: Any) {
      adminDo(c, scope, "Saved") {
        Api.post(
          "/api/admin/ads-control",
          JSONObject().put("settings", JSONObject().put(key, value))
        )
        load()
      }
    }

    val switches = listOf(
      Triple("ads_enabled", "Ads", "Master switch for all ads"),
      Triple("ads_place_overlay", "Overlay ads", "Ads over the player"),
      Triple("ads_place_banner", "Banner ads", "Ads in the banner slot"),
      Triple("ads_place_shorts", "Shorts ads", "Ads between Shorts"),
      Triple("ads_place_channels", "Channels ads", "Ads in channels"),
      Triple("ads_house_enabled", "House ads", "Ads for YID PLUS itself"),
      Triple("ads_selfserve_enabled", "Self-serve ads", "Let advertisers buy ads themselves"),
      Triple("ads_reports_enabled", "Ads reports", "Let advertisers see reports")
    )
    val caps = listOf(
      Triple("ads_cap_minutes", "Overlay gap", "Minutes between overlay ads"),
      Triple("ads_cap_per_day", "Overlay ads per day", "Max overlay ads per person per day")
    )
    

    SettingsPage("Ads control", sub = "Switches and caps, same as the web admin panel", scrollState = AdminScroll.adsControl) {
      if (loading) {
        Text("Loading...", modifier = Modifier.padding(16.dp))
      } else if (error != null) {
        Text(error!!, modifier = Modifier.padding(16.dp))
        PrimaryButton("Try again", { load() })
      } else {
        val s = settings ?: JSONObject()
        SettingsCard("Ads") {
          switches.forEachIndexed { i, (key, label, sub) ->
            if (i > 0) RowDivider()
            val on = adminSettingOn(s.strOrNull(key))
            SettingRow(Sym.Sell, label, sub, value = if (on) "On" else "Off") {
              saveAds(key, if (on) "0" else "1")
            }
          }
        }
        SettingsCard("Overlay caps") {
          caps.forEachIndexed { i, (key, label, sub) ->
            if (i > 0) RowDivider()
            val current = s.strOrNull(key) ?: "Not set"
            SettingRow(Sym.Sell, label, sub, value = current) {
              editCap = key
              draft = current.takeIf { it != "Not set" } ?: ""
            }
          }
        }
        Text(
          "Individual ads are managed on the Ads page.",
          modifier = Modifier.padding(16.dp, 8.dp)
        )
      }
    }
    if (editCap != null) {
      AlertDialog(
        onDismissRequest = { editCap = null },
        title = { Text(adminPrettyKey(editCap!!)) },
        text = {
          OutlinedTextField(
            value = draft,
            onValueChange = { draft = it },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
          )
        },
        confirmButton = {
          TextButton(onClick = {
            val key = editCap!!
            val number = draft.toIntOrNull()
            if (number == null) {
              toast(c, "Enter a whole number")
              return@TextButton
            }
            editCap = null
            saveAds(key, number)
          }) { Text("Save") }
        },
        dismissButton = {
          TextButton(onClick = { editCap = null }) { Text("Cancel") }
        }
      )
    }
  }
}

/** Write a bool setting in the vocabulary the key already uses ("on"/"off", "1"/"0" or "true"/"false"), so the web admin reads back what the app wrote. */
internal fun adminSettingWrite(on: Boolean, current: String?): String = when (current?.lowercase()) { "on", "off" -> if (on) "on" else "off"; "1", "0" -> if (on) "1" else "0"; else -> if (on) "true" else "false" }
