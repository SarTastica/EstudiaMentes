package com.example.estudiamentes.ui.screens

import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.estudiamentes.data.CatalogoEducativoRepository
import com.example.estudiamentes.data.buscarGrupoPorCodigo
import com.example.estudiamentes.data.unirseAGrupo
import com.example.estudiamentes.model.SalaModel
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

data class CompaneroItem(
    val uid: String = "",
    val nombre: String = "",
    val username: String = "",
    val centro: String = "",
    val rama: String = "",
    val asignaturas: List<String> = emptyList()
)

@Composable
fun SearchSalaScreen(
    onBack: () -> Unit = {},
    onSalaUnida: (String) -> Unit = {},
    onEntrarSala: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val db = remember { FirebaseFirestore.getInstance() }
    val currentUid = remember { FirebaseAuth.getInstance().currentUser?.uid ?: "" }
    val prefsUnidas = remember { context.getSharedPreferences("salas_unidas", Context.MODE_PRIVATE) }

    var tabSeleccionada by remember { mutableIntStateOf(0) } // 0 = Salas públicas, 1 = Compañeros
    var queryBusqueda by remember { mutableStateOf("") }
    var codigoSalaPrivada by remember { mutableStateOf("") }

    var miCentro by remember { mutableStateOf("") }
    var misAsignaturas by remember { mutableStateOf<List<String>>(emptyList()) }

    var salasPublicas by remember { mutableStateOf<List<SalaModel>>(emptyList()) }
    var todosLosUsuarios by remember { mutableStateOf<List<CompaneroItem>>(emptyList()) }
    var cargandoSalas by remember { mutableStateOf(true) }
    var procesandoUnion by remember { mutableStateOf(false) }

    LaunchedEffect(currentUid) {
        if (currentUid.isNotBlank()) {
            db.collection("users").document(currentUid).get()
                .addOnSuccessListener { doc ->
                    miCentro = doc.getString("centro") ?: ""
                    misAsignaturas = (doc.get("asignaturas") as? List<*>)
                        ?.filterIsInstance<String>() ?: emptyList()
                }
        }
    }

    DisposableEffect(Unit) {
        val listenerSalas = db.collection("groups")
            .addSnapshotListener { snapshot, error ->
                cargandoSalas = false
                if (error != null || snapshot == null) return@addSnapshotListener

                salasPublicas = snapshot.documents.mapNotNull { doc ->
                    doc.toObject(SalaModel::class.java)?.copy(id = doc.id)
                }.filter { !it.privado }
            }

        val listenerUsers = db.collection("users")
            .addSnapshotListener { snapshot, _ ->
                if (snapshot == null) return@addSnapshotListener
                todosLosUsuarios = snapshot.documents.mapNotNull { doc ->
                    if (doc.id == currentUid) return@mapNotNull null
                    val username = doc.getString("username") ?: return@mapNotNull null
                    if (username.isBlank()) return@mapNotNull null
                    CompaneroItem(
                        uid = doc.id,
                        nombre = doc.getString("nombre") ?: doc.getString("name") ?: "",
                        username = username,
                        centro = doc.getString("centro") ?: "",
                        rama = doc.getString("rama") ?: "",
                        asignaturas = (doc.get("asignaturas") as? List<*>)
                            ?.filterIsInstance<String>() ?: emptyList()
                    )
                }
            }

        onDispose {
            listenerSalas.remove()
            listenerUsers.remove()
        }
    }

    val salasFiltradas = remember(queryBusqueda, salasPublicas) {
        val filtro = CatalogoEducativoRepository.normalizarTexto(queryBusqueda)
        if (filtro.isEmpty()) {
            salasPublicas
        } else {
            salasPublicas.filter { sala ->
                CatalogoEducativoRepository.normalizarTexto(sala.name).contains(filtro) ||
                        sala.etiquetas.any {
                            CatalogoEducativoRepository.normalizarTexto(it).contains(filtro)
                        }
            }
        }
    }

    val companerosFiltrados = remember(queryBusqueda, todosLosUsuarios) {
        val filtro = CatalogoEducativoRepository.normalizarTexto(queryBusqueda)
        if (filtro.isEmpty()) {
            todosLosUsuarios
        } else {
            todosLosUsuarios.filter { user ->
                CatalogoEducativoRepository.normalizarTexto(user.centro).contains(filtro) ||
                        CatalogoEducativoRepository.normalizarTexto(user.rama).contains(filtro) ||
                        CatalogoEducativoRepository.normalizarTexto(user.username).contains(filtro) ||
                        CatalogoEducativoRepository.normalizarTexto(user.nombre).contains(filtro) ||
                        user.asignaturas.any {
                            CatalogoEducativoRepository.normalizarTexto(it).contains(filtro)
                        }
            }
        }
    }

    fun registrarYEntrar(groupId: String) {
        val actuales = prefsUnidas.getStringSet("joined_ids", emptySet())?.toMutableSet() ?: mutableSetOf()
        actuales.add(groupId)
        prefsUnidas.edit().putStringSet("joined_ids", actuales).apply()
        onSalaUnida(groupId)
        onEntrarSala(groupId)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF5F7FA))
            .padding(horizontal = 20.dp, vertical = 16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Volver",
                    tint = BluePrimary
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "Explorar",
                fontSize = 28.sp,
                fontWeight = FontWeight.ExtraBold,
                color = BluePrimary
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Unirse con código privado
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = null,
                        tint = BluePrimary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Unirse a sala privada",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextDark
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = codigoSalaPrivada,
                        onValueChange = { nuevo ->
                            if (nuevo.length <= 6 && nuevo.all { it.isDigit() }) {
                                codigoSalaPrivada = nuevo
                            }
                        },
                        placeholder = { Text("Código de 6 dígitos", fontSize = 13.sp, color = TextGray) },
                        singleLine = true,
                        enabled = !procesandoUnion,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = BluePrimary,
                            unfocusedBorderColor = Color(0xFFD1DDF2)
                        )
                    )

                    Button(
                        onClick = {
                            if (procesandoUnion) return@Button
                            procesandoUnion = true
                            buscarGrupoPorCodigo(
                                codigo = codigoSalaPrivada,
                                onSuccess = { grupo ->
                                    unirseAGrupo(
                                        groupId = grupo.groupId,
                                        onSuccess = {
                                            procesandoUnion = false
                                            Toast.makeText(
                                                context,
                                                "¡Te has unido a ${grupo.nombre}!",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                            registrarYEntrar(grupo.groupId)
                                        },
                                        onError = { error ->
                                            procesandoUnion = false
                                            Toast.makeText(
                                                context,
                                                error.message ?: "No se pudo unir a la sala",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                    )
                                },
                                onError = { error ->
                                    procesandoUnion = false
                                    Toast.makeText(
                                        context,
                                        error.message ?: "Código no válido",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            )
                        },
                        enabled = codigoSalaPrivada.length == 6 && !procesandoUnion,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = BluePrimary),
                        modifier = Modifier.height(52.dp)
                    ) {
                        Text("Unirse", fontWeight = FontWeight.Bold, color = Color.White)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Buscador por centro de Canarias, asignatura o código
        OutlinedTextField(
            value = queryBusqueda,
            onValueChange = { queryBusqueda = it },
            placeholder = { Text("Centro de Canarias, asignatura o código...", color = TextGray, fontSize = 14.sp) },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = TextDark) },
            trailingIcon = {
                if (queryBusqueda.isNotEmpty()) {
                    IconButton(onClick = { queryBusqueda = "" }) {
                        Icon(Icons.Default.Close, contentDescription = "Limpiar")
                    }
                }
            },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(50),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = BluePrimary,
                unfocusedBorderColor = Color(0xFFD1DDF2),
                focusedContainerColor = Color.White,
                unfocusedContainerColor = Color.White
            )
        )

        // Filtros rápidos personalizados (Tu centro y tus asignaturas)
        val filtrosRapidos = remember(miCentro, misAsignaturas) {
            buildList {
                if (miCentro.isNotBlank()) add(miCentro)
                addAll(misAsignaturas)
            }.distinct()
        }

        if (filtrosRapidos.isNotEmpty()) {
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                filtrosRapidos.forEach { filtro ->
                    val activo = queryBusqueda.equals(filtro, ignoreCase = true)
                    FilterChip(
                        selected = activo,
                        onClick = {
                            queryBusqueda = if (activo) "" else filtro
                        },
                        leadingIcon = if (filtro == miCentro) {
                            { Icon(Icons.Default.School, contentDescription = null, modifier = Modifier.size(16.dp)) }
                        } else null,
                        label = { Text(filtro, fontSize = 12.sp) }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Selector Salas vs Compañeros
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            listOf("Salas públicas (${salasFiltradas.size})", "Compañeros (${companerosFiltrados.size})").forEachIndexed { index, title ->
                SegmentedButton(
                    selected = tabSeleccionada == index,
                    onClick = { tabSeleccionada = index },
                    shape = SegmentedButtonDefaults.itemShape(index = index, count = 2),
                    colors = SegmentedButtonDefaults.colors(
                        activeContainerColor = BluePrimary,
                        activeContentColor = Color.White,
                        inactiveContainerColor = Color.White,
                        inactiveContentColor = TextDark
                    )
                ) {
                    Text(text = title, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (tabSeleccionada == 0) {
            when {
                cargandoSalas -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = BluePrimary)
                    }
                }
                salasFiltradas.isEmpty() -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No se encontraron salas públicas con ese filtro.",
                            color = TextGray,
                            fontSize = 15.sp
                        )
                    }
                }
                else -> {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(bottom = 16.dp)
                    ) {
                        items(salasFiltradas, key = { it.id }) { sala ->
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = Color.White),
                                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .background(BlueLight, RoundedCornerShape(12.dp)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Public,
                                            contentDescription = null,
                                            tint = BluePrimary
                                        )
                                    }

                                    Spacer(modifier = Modifier.width(12.dp))

                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = sala.name.ifEmpty { "Sala sin nombre" },
                                            fontSize = 16.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = TextDark
                                        )
                                        val tagsTexto = if (sala.etiquetas.isNotEmpty()) {
                                            sala.etiquetas.joinToString(" • ")
                                        } else {
                                            "General"
                                        }
                                        val ocupacion = "${sala.memberIds.size.coerceAtLeast(1)}/${if (sala.maxMembers > 0) sala.maxMembers else 8}"
                                        Text(
                                            text = "$tagsTexto  ($ocupacion)",
                                            fontSize = 12.sp,
                                            color = TextGray
                                        )
                                    }

                                    Button(
                                        onClick = {
                                            if (procesandoUnion) return@Button
                                            procesandoUnion = true
                                            unirseAGrupo(
                                                groupId = sala.id,
                                                onSuccess = {
                                                    procesandoUnion = false
                                                    registrarYEntrar(sala.id)
                                                },
                                                onError = { error ->
                                                    procesandoUnion = false
                                                    Toast.makeText(
                                                        context,
                                                        error.message ?: "No se pudo entrar",
                                                        Toast.LENGTH_SHORT
                                                    ).show()
                                                }
                                            )
                                        },
                                        enabled = !procesandoUnion,
                                        shape = RoundedCornerShape(50),
                                        colors = ButtonDefaults.buttonColors(containerColor = BluePrimary),
                                        modifier = Modifier.height(36.dp)
                                    ) {
                                        Text("Entrar", fontSize = 13.sp, color = Color.White)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            // Pestaña de Compañeros de Canarias
            if (companerosFiltrados.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No se encontraron estudiantes con ese centro o asignatura.",
                        color = TextGray,
                        fontSize = 15.sp
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 16.dp)
                ) {
                    items(companerosFiltrados, key = { it.uid }) { user ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = Color.White),
                            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(BlueLight),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = user.username.firstOrNull()?.uppercase() ?: "U",
                                        fontWeight = FontWeight.Bold,
                                        color = BluePrimary,
                                        fontSize = 18.sp
                                    )
                                }

                                Spacer(modifier = Modifier.width(12.dp))

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (user.nombre.isNotBlank()) "${user.nombre} (@${user.username})" else "@${user.username}",
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = TextDark
                                    )
                                    if (user.centro.isNotBlank()) {
                                        Text(
                                            text = "🏫 ${user.centro}",
                                            fontSize = 12.sp,
                                            color = BluePrimary,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                    if (user.rama.isNotBlank() || user.asignaturas.isNotEmpty()) {
                                        val detalle = buildList {
                                            if (user.rama.isNotBlank()) add(user.rama)
                                            addAll(user.asignaturas.take(2))
                                        }.joinToString(" • ")
                                        Text(
                                            text = detalle,
                                            fontSize = 11.sp,
                                            color = TextGray
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}