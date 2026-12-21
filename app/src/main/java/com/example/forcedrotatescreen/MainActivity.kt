package com.example.forcedrotatescreen

import android.app.StatusBarManager
import android.content.ComponentName
import android.content.Intent
import android.graphics.drawable.Icon
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.forcedrotatescreen.ui.theme.ForcedRotateScreenTheme

class MainActivity : ComponentActivity() {

    private var canWrite by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ForcedRotateScreenTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    SetupScreen(
                        canWrite = canWrite,
                        canRequestTile = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU,
                        onGrant = ::openWriteSettings,
                        onAddTile = ::requestAddTile,
                        modifier = Modifier.padding(innerPadding)
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // 권한 화면에서 돌아왔을 때 상태를 다시 읽는다
        canWrite = RotationController.canWrite(this)
    }

    private fun openWriteSettings() {
        startActivity(
            Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, Uri.parse("package:$packageName"))
        )
    }

    private fun requestAddTile() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        val sbm = getSystemService(StatusBarManager::class.java)
        sbm.requestAddTileService(
            ComponentName(this, RotateTileService::class.java),
            getString(R.string.tile_label),
            Icon.createWithResource(this, R.drawable.ic_tile_landscape),
            mainExecutor
        ) { result ->
            val msgRes = when (result) {
                StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ADDED -> R.string.toast_tile_added
                StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ALREADY_ADDED -> R.string.toast_tile_already_added
                StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_NOT_ADDED -> R.string.toast_tile_not_added
                else -> R.string.toast_tile_failed
            }
            Toast.makeText(this, msgRes, Toast.LENGTH_SHORT).show()
        }
    }
}

@Composable
fun SetupScreen(
    canWrite: Boolean,
    canRequestTile: Boolean,
    onGrant: () -> Unit,
    onAddTile: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(stringResource(R.string.setup_title), style = MaterialTheme.typography.headlineSmall)

        Text(stringResource(R.string.step1_title))
        if (canWrite) {
            Text(stringResource(R.string.step1_granted), color = MaterialTheme.colorScheme.primary)
        } else {
            Text(stringResource(R.string.step1_desc))
            Button(onClick = onGrant, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.step1_button))
            }
        }

        Text(stringResource(R.string.step2_title))
        if (canRequestTile) {
            Button(onClick = onAddTile, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.step2_button))
            }
        } else {
            Text(stringResource(R.string.step2_manual))
        }

        Text(stringResource(R.string.step3_title))
        Text(stringResource(R.string.step3_desc))

        Text(
            stringResource(R.string.usage_note),
            style = MaterialTheme.typography.bodySmall
        )
    }
}
