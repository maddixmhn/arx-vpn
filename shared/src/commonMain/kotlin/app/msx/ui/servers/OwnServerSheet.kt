package app.msx.ui.servers

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.msx.core.ServerSetup
import app.msx.domain.config.SshProfile
import app.msx.shared.resources.*
import app.msx.shared.resources.Res
import app.msx.ui.glass.GlassIcons
import app.msx.ui.noir.Noir
import app.msx.ui.noir.NoirButton
import app.msx.ui.noir.NoirButtonKind
import app.msx.ui.noir.NoirSheet
import app.msx.ui.noir.NoirSpinner
import app.msx.ui.noir.NoirType
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

/** Address and password in, a working private server out. The password is used once and never stored. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun OwnServerSheet(onDismiss: () -> Unit, onLink: (String) -> Unit) {
    val c = Noir.colors
    val scope = rememberCoroutineScope()
    var host by remember { mutableStateOf("") }
    var port by remember { mutableStateOf("22") }
    var user by remember { mutableStateOf("root") }
    var password by remember { mutableStateOf("") }
    var step by remember { mutableStateOf<ServerSetup.Step?>(null) }
    var failure by remember { mutableStateOf<String?>(null) }
    val busy = step != null
    NoirSheet(onDismiss = { if (!busy) onDismiss() }, title = stringResource(Res.string.own_server_title)) {
        Column(
            Modifier.fillMaxWidth().imePadding().padding(horizontal = 22.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(stringResource(Res.string.own_server_body), style = NoirType.body(15.sp), color = c.text2)
            if (busy) {
                ServerSetup.Step.entries.forEach { each ->
                    val done = each.ordinal < step!!.ordinal
                    val now = each == step
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        when {
                            now -> NoirSpinner(size = 18.dp, color = c.accent)
                            else -> Icon(GlassIcons.Check, null, tint = if (done) c.good else c.line2, modifier = Modifier.size(18.dp))
                        }
                        Text(
                            stringResource(
                                when (each) {
                                    ServerSetup.Step.Login -> Res.string.own_server_step_login
                                    ServerSetup.Step.check -> Res.string.own_server_step_check
                                    ServerSetup.Step.download -> Res.string.own_server_step_download
                                    ServerSetup.Step.keys -> Res.string.own_server_step_keys
                                    ServerSetup.Step.start -> Res.string.own_server_step_start
                                },
                            ),
                            style = NoirType.label(15.sp),
                            color = if (now) c.text else if (done) c.text2 else c.text3,
                        )
                    }
                }
            } else {
                OutlinedTextField(
                    value = host,
                    onValueChange = { host = it.trim() },
                    label = { Text(stringResource(Res.string.own_server_address)) },
                    placeholder = { Text("203.0.113.7") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = user,
                        onValueChange = { user = it.trim() },
                        label = { Text(stringResource(Res.string.ssh_username)) },
                        singleLine = true,
                        modifier = Modifier.weight(1.6f),
                    )
                    OutlinedTextField(
                        value = port,
                        onValueChange = { v -> port = v.filter { it.isDigit() }.take(5) },
                        label = { Text(stringResource(Res.string.ssh_port)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                    )
                }
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text(stringResource(Res.string.manual_password)) },
                    supportingText = { Text(stringResource(Res.string.own_server_password_note)) },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    modifier = Modifier.fillMaxWidth(),
                )
                failure?.let { Text(it, style = NoirType.body(14.sp), color = c.bad) }
                val problems = mapOf(
                    "root" to stringResource(Res.string.own_server_fail_root),
                    "system" to stringResource(Res.string.own_server_fail_system),
                    "port" to stringResource(Res.string.own_server_fail_port),
                    "download" to stringResource(Res.string.own_server_fail_download),
                    "site" to stringResource(Res.string.own_server_fail_download),
                )
                val login = stringResource(Res.string.own_server_fail_login)
                val other = stringResource(Res.string.own_server_fail_other)
                NoirButton(
                    text = stringResource(Res.string.own_server_action),
                    kind = NoirButtonKind.Accent,
                    enabled = ServerSetup.validAddress(host) && user.isNotEmpty() && password.isNotEmpty() && (port.toIntOrNull() ?: 0) in 1..65535,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        failure = null
                        step = ServerSetup.Step.Login
                        scope.launch {
                            try {
                                onLink(ServerSetup.build(SshProfile(host, port.toInt(), user, password = password)) { step = it })
                            } catch (e: CancellationException) {
                                throw e
                            } catch (e: ServerSetup.Failed) {
                                failure = problems[e.reason] ?: other
                            } catch (e: Exception) {
                                failure = if (step == ServerSetup.Step.Login) login else other
                            }
                            step = null
                        }
                    },
                )
            }
        }
    }
}
