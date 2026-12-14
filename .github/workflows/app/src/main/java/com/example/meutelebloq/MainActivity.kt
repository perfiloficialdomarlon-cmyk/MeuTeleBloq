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
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Warning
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
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = Color(0xFF101418)
                ) {
                    TelaPrincipal()
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TelaPrincipal() {
    val context = LocalContext.current

    var temPermissaoContatos by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) ==
                    PackageManager.PERMISSION_GRANTED
        )
    }

    val roleManager = remember { context.getSystemService(Context.ROLE_SERVICE) as RoleManager }
    var temPapelBloqueador by remember {
        mutableStateOf(roleManager.isRoleHeld(RoleManager.ROLE_CALL_SCREENING))
    }

    var bloqueioAtivo by remember { mutableStateOf(AppStorage.isBloqueioAtivo(context)) }
    var permitirRepetidas by remember { mutableStateOf(AppStorage.isPermitirRepetidas(context)) }
    var logs by remember { mutableStateOf(AppStorage.obterLogs(context)) }

    val launcherContatos = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { concedido ->
        temPermissaoContatos = concedido
    }

    val launcherRole = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        temPapelBloqueador = roleManager.isRoleHeld(RoleManager.ROLE_CALL_SCREENING)
    }

    val tudoConfigurado = temPermissaoContatos && temPapelBloqueador

    Scaffold(
        containerColor = Color(0xFF101418),
        topBar = {
            TopAppBar(
                title = { Text("Meu TeleBloq", fontWeight = FontWeight.Bold) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color(0xFF181E24),
                    titleContentColor = Color.White
                ),
                actions = {
                    IconButton(onClick = { logs = AppStorage.obterLogs(context) }) {
                        Icon(Icons.Default.Refresh, contentDescription = "Atualizar", tint = Color.White)
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (!tudoConfigurado) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF4A2511)),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Warning, contentDescription = null, tint = Color(0xFFFFB74D))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                "Configuração Necessária",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        if (!temPermissaoContatos) {
                            Button(
                                onClick = { launcherContatos.launch(Manifest.permission.READ_CONTACTS) },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("1. Permitir Acesso à Agenda")
                            }
                        }
                        if (!temPapelBloqueador) {
                            Spacer(Modifier.height(6.dp))
                            Button(
                                onClick = {
                                    val intent = roleManager.createRequestRoleIntent(RoleManager.ROLE_CALL_SCREENING)
                                    launcherRole.launch(intent)
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("2. Definir como Bloqueador Padrão")
                            }
                        }
                    }
                }
            }

            Card(
                colors = CardDefaults.cardColors(
                    containerColor = if (bloqueioAtivo && tudoConfigurado) Color(0xFF133A2A) else Color(0xFF1E242B)
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .padding(20.dp)
                        .fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(
                            Icons.Default.Shield,
                            contentDescription = null,
                            tint = if (bloqueioAtivo && tudoConfigurado) Color(0xFF4ADE80) else Color.Gray,
                            modifier = Modifier.size(36.dp)
                        )
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(
                                text = if (bloqueioAtivo && tudoConfigurado) "Proteção Ativa" else "Proteção Pausada",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp
                            )
                            Text(
                                text = "Só toca quem está na sua agenda",
                                color = Color.LightGray,
                                fontSize = 13.sp
                            )
                        }
                    }
                    Switch(
                        checked = bloqueioAtivo,
                        onCheckedChange = {
                            bloqueioAtivo = it
                            AppStorage.setBloqueioAtivo(context, it)
                        }
                    )
                }
            }

            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF181E24)),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .padding(16.dp)
                        .fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text(
                            "Permitir chamadas repetidas",
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 15.sp
                        )
                        Text(
                            "Se o mesmo número ligar 2x em 3 minutos, a segunda chamada toca (útil para entregas).",
                            color = Color.Gray,
                            fontSize = 12.sp
                        )
                    }
                    Switch(
                        checked = permitirRepetidas,
                        onCheckedChange = {
                            permitirRepetidas = it
                            AppStorage.setPermitirRepetidas(context, it)
                        }
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                  
