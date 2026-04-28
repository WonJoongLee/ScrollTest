package com.isaac.scrolltest

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.isaac.scrolltest.ui.theme.ScrollTestTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        logFlingDiagnostics(this)
        setContent {
            ScrollTestTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    MainScreen(modifier = Modifier.padding(innerPadding))
                }
            }
        }
    }
}

@Composable
private fun MainScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Button(
            onClick = {
                context.startActivity(Intent(context, XmlListActivity::class.java))
            },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(text = "XML Activity")
        }
        Button(
            onClick = {
                context.startActivity(Intent(context, ComposeListActivity::class.java))
            },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(text = "Compose Activity")
        }
        Button(
            onClick = {
                context.startActivity(Intent(context, ComposeListTunedActivity::class.java))
            },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(text = "Compose Activity (Tuned)")
        }
        Button(
            onClick = {
                context.startActivity(Intent(context, ComposeListOverScrollerActivity::class.java))
            },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(text = "Compose Activity (OverScroller)")
        }
        Button(
            onClick = {
                context.startActivity(Intent(context, ComposeListSamsungLikeActivity::class.java))
            },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(text = "Compose Activity (SamsungLike)")
        }
        Button(
            onClick = {
                context.startActivity(Intent(context, ComposeListExponentialActivity::class.java))
            },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(text = "Compose Activity (Exponential)")
        }
    }
}
