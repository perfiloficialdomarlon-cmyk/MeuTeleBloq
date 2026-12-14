package com.example.meutelebloq

import android.Manifest
import android.app.role.RoleManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme()) {
                Surface(Modifier.fillMaxSize(), color = Color(0xFF101418)) { TelaPrincipal() }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TelaPrincipal() {
    val ctx = LocalContext.current
    var okContatos by remember { mutableStateOf(ContextCompat.checkSelfPermission(ctx, Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED) }
    val roleMgr = remember { ctx.getSystemService(Context.ROLE_SERVICE) as RoleManager }
    var okRole by remember { mutableStateOf(roleMgr.isRoleHeld(RoleManager.ROLE_CALL_SCREENING)) }
    var ativo by remember { mutableStateOf(AppStorage.isBloqueioAtivo(ctx)) }
    var repetidas by remember { mutableStateOf(AppStorage.isPermitirRepetidas(ctx)) }
    var logs by remember { mutableStateOf(AppStorage.obterLogs(ctx)) }

    val askContatos = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { okContatos = it }
    val askRole = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { okRole = roleMgr.isRoleHeld(RoleManager.ROLE_CALL_SCREENING) }
    val pronto = okContatos && okRole

    Scaffold(
        containerColor = Color(0xFF101418),
        topBar = {
            TopAppBar(
                title = { Text("Meu TeleBloq", fontWeight = FontWeight.Bold) },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color(0xFF181E24), titleContentColor = Color.White),
                actions = { IconButton(onClick = { logs = AppStorage.obterLogs(ctx) }) { Icon(Icons.Default.Refresh, null, tint = Color.White) } }
            )
        }
    ) { pad ->
        Column(Modifier.fillMaxSize().padding(pad).padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            if (!pronto) {
                Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF4A2511)), shape = RoundedCornerShape(16.dp)) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Configuração Necessária", color = Color.White, fontWeight = FontWeight.Bold)
                        if (!okContatos) Button(onClick = { askContatos.launch(Manifest.permission.READ_CONTACTS) }, modifier = Modifier.fillMaxWidth()) { Text("1. Permitir Acesso à Agenda") }
                        if (!okRole) Button(onClick = { askRole.launch(roleMgr.createRequestRoleIntent(RoleManager.ROLE_CALL_SCREENING)) }, modifier = Modifier.fillMaxWidth()) { Text("2. Definir como Bloqueador Padrão") }
                    }
                }
            }

            Card(colors = CardDefaults.cardColors(containerColor = if (ativo && pronto) Color(0xFF133A2A) else Color(0xFF1E242B)), shape = RoundedCornerShape(16.dp)) {
                Row(Modifier.padding(18.dp).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.Shield, null, tint = if (ativo && pronto) Color(0xFF4ADE80) else Color.Gray, modifier = Modifier.size(34.dp))
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(if (ativo && pronto) "Proteção Ativa" else "Proteção Pausada", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                            Text("Só toca quem está na agenda", color = Color.LightGray, fontSize = 13.sp)
                        }
                    }
                    Switch(checked = ativo, onCheckedChange = { ativo = it; AppStorage.setBloqueioAtivo(ctx, it) })
                }
            }

            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF181E24)), shape = RoundedCornerShape(16.dp)) {
                Row(Modifier.padding(16.dp).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(Modifier.weight(1f).padding(end = 8.dp)) {
                        Text("Permitir chamadas repetidas", color = Color.White, fontWeight = FontWeight.SemiBold)
                        Text("Libera se ligar 2x em 3 min (entregas)", color = Color.Gray, fontSize = 12.sp)
                    }
                    Switch(checked = repetidas, onCheckedChange = { repetidas = it; AppStorage.setPermitirRepetidas(ctx, it) })
                }
            }

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Histórico (${logs.size})", color = Color.White, fontWeight = FontWeight.Bold)
                if (logs.isNotEmpty()) {
                    TextButton(onClick = { AppStorage.limparLogs(ctx); logs = emptyList() }) { Text("Limpar") }
                }
            }

            if (logs.isEmpty()) {
                Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) { Text("Nenhuma chamada bloqueada.", color = Color.Gray) }
            } else {
                LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(logs) { item ->
                        Row(Modifier.fillMaxWidth().background(Color(0xFF181E24), RoundedCornerShape(12.dp)).padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Block, null, tint = Color(0xFFF87171), modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text(item.numero, color = Color.White, fontWeight = FontWeight.SemiBold)
                                    Text(item.motivo, color = Color.Gray, fontSize = 12.sp)
                                }
                            }
                            Text(item.dataHora, color = Color.LightGray, fontSize = 12.sp)
                        }
                    }
                }
            }
        }
    }
}
