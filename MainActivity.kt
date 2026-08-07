package com.prioritycall.app

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.ContactsContract
import android.provider.Settings
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.prioritycall.app.ui.theme.PriorityCallTheme
import com.prioritycall.app.ui.theme.BlackBackground
import com.prioritycall.app.ui.theme.DarkCard
import com.prioritycall.app.ui.theme.DarkCard2
import com.prioritycall.app.ui.theme.Gold
import com.prioritycall.app.ui.theme.Gray
import com.prioritycall.app.ui.theme.White

private const val PREFS_NAME = "PriorityCallPrefs"

private const val PREF_REPEAT_ALERT = "repeat_alert"

private const val PREF_ALERT_DURATION = "alert_duration"

private const val PREF_SELECTED_SOUND = "selected_sound"

private const val DEFAULT_ALERT_DURATION = 10

private const val DEFAULT_SOUND = "Alerta padrão"


class MainActivity : ComponentActivity() {

    private val contactPickerLauncher =
        registerForActivityResult(
            ActivityResultContracts.PickContact()
        ) { contactUri: Uri? ->

            if (contactUri != null) {

                Log.d(
                    "PRIORITY_CALL",
                    "Contato selecionado: $contactUri"
                )

                readContactName(contactUri)

            } else {

                Log.d(
                    "PRIORITY_CALL",
                    "Nenhum contato selecionado"
                )
            }
        }


    override fun onCreate(
        savedInstanceState: Bundle?
    ) {

        super.onCreate(
            savedInstanceState
        )

        enableEdgeToEdge()

        setContent {

            PriorityCallTheme {

                PriorityCallScreen(

                    onSelectContact = {

                        openContacts()

                    }

                )

            }

        }

    }


    private fun openContacts() {

        Log.d(
            "PRIORITY_CALL",
            "Abrindo lista de contatos"
        )

        contactPickerLauncher.launch(
            null
        )

    }


    private fun readContactName(
        contactUri: Uri
    ) {

        val projection =
            arrayOf(
                ContactsContract.Contacts.DISPLAY_NAME
            )


        contentResolver.query(

            contactUri,

            projection,

            null,

            null,

            null

        )?.use { cursor ->

            if (
                cursor.moveToFirst()
            ) {

                val nameIndex =
                    cursor.getColumnIndex(
                        ContactsContract.Contacts.DISPLAY_NAME
                    )


                if (
                    nameIndex >= 0
                ) {

                    val contactName =
                        cursor.getString(
                            nameIndex
                        )


                    if (
                        contactName.isNullOrBlank()
                    ) {

                        Log.d(
                            "PRIORITY_CALL",
                            "Nome do contato inválido"
                        )

                        return@use

                    }


                    val preferences =
                        getSharedPreferences(
                            PREFS_NAME,
                            MODE_PRIVATE
                        )


                    val currentContacts =
                        preferences.getStringSet(
                            "priority_contacts",
                            emptySet()
                        )?.toMutableSet()
                            ?: mutableSetOf()


                    if (
                        currentContacts.add(
                            contactName
                        )
                    ) {

                        preferences
                            .edit()
                            .putStringSet(
                                "priority_contacts",
                                currentContacts
                            )
                            .apply()


                        Log.d(
                            "PRIORITY_CALL",
                            "⭐ CONTATO PRIORITÁRIO ADICIONADO: $contactName"
                        )

                    } else {

                        Log.d(
                            "PRIORITY_CALL",
                            "⚠️ CONTATO JÁ ESTAVA NA LISTA"
                        )

                    }

                }

            }

        }

    }

}


@Composable
fun PriorityCallScreen(
    onSelectContact: () -> Unit
) {

    val context =
        androidx.compose.ui.platform.LocalContext.current


    val lifecycleOwner =
        LocalLifecycleOwner.current


    var notificationsEnabled by remember {

        mutableStateOf(

            isNotificationListenerEnabled(
                context
            )

        )

    }


    val selectedContacts =
        remember {

            mutableStateListOf<String>().apply {

                addAll(

                    loadPriorityContacts(
                        context
                    )

                )

            }

        }


    var selectedTab by remember {

        mutableStateOf(0)

    }


    var repeatAlert by remember {

        mutableStateOf(

            loadRepeatAlert(
                context
            )

        )

    }


    var alertDuration by remember {

        mutableStateOf(

            loadAlertDuration(
                context
            )

        )

    }


    var selectedSound by remember {

        mutableStateOf(

            loadSelectedSound(
                context
            )

        )

    }


    var showDurationDialog by remember {

        mutableStateOf(false)

    }


    var showSoundDialog by remember {

        mutableStateOf(false)

    }


    LaunchedEffect(
        lifecycleOwner
    ) {

        val observer =

            LifecycleEventObserver { _, event ->

                if (
                    event ==
                    Lifecycle.Event.ON_RESUME
                ) {

                    notificationsEnabled =

                        isNotificationListenerEnabled(
                            context
                        )


                    val updatedContacts =

                        loadPriorityContacts(
                            context
                        )


                    selectedContacts.clear()


                    selectedContacts.addAll(
                        updatedContacts
                    )

                    /*
                     * Atualiza também o som selecionado
                     * quando a tela volta a ficar ativa.
                     */

                    selectedSound =
                        loadSelectedSound(
                            context
                        )

                }

            }


        lifecycleOwner
            .lifecycle
            .addObserver(
                observer
            )

    }


    Scaffold(

        modifier =
            Modifier.fillMaxSize()

    ) { innerPadding ->


        Column(

            modifier =

                Modifier
                    .fillMaxSize()
                    .padding(
                        innerPadding
                    )

        ) {


            Header()


            TabRow(

                selectedTabIndex =
                    selectedTab

            ) {

                Tab(

                    selected =
                        selectedTab == 0,

                    onClick = {
                        selectedTab = 0
                    },

                    text = {
                        Text(
                            "Início"
                        )
                    }

                )


                Tab(

                    selected =
                        selectedTab == 1,

                    onClick = {
                        selectedTab = 1
                    },

                    text = {
                        Text(
                            "Configurações"
                        )
                    }

                )


                Tab(

                    selected =
                        selectedTab == 2,

                    onClick = {
                        selectedTab = 2
                    },

                    text = {
                        Text(
                            "Guia"
                        )
                    }

                )

            }


            when (
                selectedTab
            ) {

                0 -> {

                    HomeTab(

                        notificationsEnabled =
                            notificationsEnabled,

                        selectedContacts =
                            selectedContacts,

                        onOpenNotificationSettings = {

                            context.startActivity(

                                Intent(

                                    Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS

                                )

                            )

                        },

                        onRefreshStatus = {

                            notificationsEnabled =

                                isNotificationListenerEnabled(
                                    context
                                )

                        },

                        onSelectContact =
                            onSelectContact,

                        onRemoveContact = {

                            removePriorityContact(

                                context,

                                it

                            )


                            selectedContacts.remove(
                                it
                            )

                        }

                    )

                }


                1 -> {

                    SettingsTab(

                        repeatAlert =
                            repeatAlert,

                        alertDuration =
                            alertDuration,

                        selectedSound =
                            selectedSound,

                        onRepeatChanged = {

                            repeatAlert = it


                            saveRepeatAlert(

                                context,

                                it

                            )

                        },

                        onDurationClick = {

                            showDurationDialog =
                                true

                        },

                        onSoundClick = {

                            showSoundDialog =
                                true

                        }

                    )

                }


                2 -> {

                    GuideTab()

                }

            }

        }

    }


    if (
        showDurationDialog
    ) {

        DurationDialog(

            currentDuration =
                alertDuration,

            onDismiss = {

                showDurationDialog =
                    false

            },

            onConfirm = {

                alertDuration = it


                saveAlertDuration(

                    context,

                    it

                )


                showDurationDialog =
                    false

            }

        )

    }


    if (
        showSoundDialog
    ) {

        SoundDialog(

            currentSound =
                selectedSound,

            onDismiss = {

                showSoundDialog =
                    false

            },

            onConfirm = {

                selectedSound = it


                saveSelectedSound(

                    context,

                    it

                )


                Log.d(
                    "PRIORITY_CALL",
                    "🎵 Novo som selecionado: $it"
                )


                showSoundDialog =
                    false

            }

        )

    }

}


@Composable
private fun Header() {

    Surface(

        modifier =
            Modifier.fillMaxWidth(),

        color =
            BlackBackground

    ) {

        Column(

            modifier =
                Modifier.padding(
                    24.dp
                ),

            horizontalAlignment =
                Alignment.CenterHorizontally

        ) {

            Text(

                text =
                    "Priority Call",

                style =
                    MaterialTheme.typography.headlineMedium,

                fontWeight =
                    FontWeight.Bold,

                color =
                    White

            )


            Spacer(
                modifier =
                    Modifier.height(
                        4.dp
                    )
            )


            Text(

                text =
                    "Alertas prioritários para chamadas importantes",

                textAlign =
                    TextAlign.Center,

                color =
                    White

            )

        }

    }

}


@Composable
private fun HomeTab(

    notificationsEnabled: Boolean,

    selectedContacts:
    List<String>,

    onOpenNotificationSettings:
        () -> Unit,

    onRefreshStatus:
        () -> Unit,

    onSelectContact:
        () -> Unit,

    onRemoveContact:
        (String) -> Unit

) {

    Column(

        modifier =

            Modifier
                .fillMaxSize()
                .verticalScroll(
                    rememberScrollState()
                )
                .padding(
                    20.dp
                )

    ) {


        StatusCard(

            enabled =
                notificationsEnabled,

            onConfigure =
                onOpenNotificationSettings,

            onRefresh =
                onRefreshStatus

        )


        Spacer(
            modifier =
                Modifier.height(
                    20.dp
                )
        )


        Text(

            text =
                "Contatos prioritários",

            style =
                MaterialTheme.typography.titleLarge,

            fontWeight =
                FontWeight.Bold

        )


        Spacer(
            modifier =
                Modifier.height(
                    8.dp
                )
        )


        Text(

            text =
                "Quando um desses contatos realizar uma chamada de voz pelo WhatsApp, o Priority Call emitirá o alerta configurado.",

            style =
                MaterialTheme.typography.bodyMedium

        )


        Spacer(
            modifier =
                Modifier.height(
                    16.dp
                )
        )


        if (
            selectedContacts.isEmpty()
        ) {

            Card(

                modifier =
                    Modifier.fillMaxWidth(),

                colors =
                    CardDefaults.cardColors(

                        containerColor =
                            DarkCard2

                    )

            ) {

                Text(

                    text =
                        "Nenhum contato prioritário cadastrado.",

                    modifier =
                        Modifier.padding(
                            20.dp
                        )

                )

            }

        } else {

            selectedContacts.forEach { contactName ->

                ContactCard(

                    contactName =
                        contactName,

                    onRemove = {

                        onRemoveContact(
                            contactName
                        )

                    }

                )


                Spacer(
                    modifier =
                        Modifier.height(
                            8.dp
                        )
                )

            }

        }


        Spacer(
            modifier =
                Modifier.height(
                    12.dp
                )
        )


        Button(

            onClick =
                onSelectContact,

            modifier =
                Modifier.fillMaxWidth()

        ) {

            Text(
                "Adicionar contato prioritário"
            )

        }


        Spacer(
            modifier =
                Modifier.height(
                    24.dp
                )
        )


        Card(

            modifier =
                Modifier.fillMaxWidth(),

            colors =
                CardDefaults.cardColors(

                    containerColor =
                        BlackBackgroundContainer

                )

        ) {

            Column(

                modifier =
                    Modifier.padding(
                        18.dp
                    )

            ) {

                Text(

                    text =
                        "Como funciona?",

                    fontWeight =
                        FontWeight.Bold

                )


                Spacer(
                    modifier =
                        Modifier.height(
                            8.dp
                        )
                )


                Text(

                    text =
                        "1. Ative o acesso às notificações.\n\n2. Adicione os contatos importantes.\n\n3. Configure o alerta desejado.\n\n4. Quando uma chamada prioritária for detectada, o Priority Call emitirá o alerta."

                )

            }

        }

    }

}


@Composable
private fun StatusCard(

    enabled: Boolean,

    onConfigure: () -> Unit,

    onRefresh: () -> Unit

) {

    Card(

        modifier =
            Modifier.fillMaxWidth(),

        colors = CardDefaults.cardColors(

            containerColor =

                if (
                    enabled
                ) {

                    Color(
                        0xFFE8F5E9
                    )

                } else {

                    Color(
                        0xFFFFF3E0
                    )

                }

        )

    ) {

        Column(

            modifier =
                Modifier.padding(
                    18.dp
                )

        ) {

            Text(

                text =

                    if (
                        enabled
                    ) {

                        "Monitoramento ativado"

                    } else {

                        "Monitoramento ainda não ativado"

                    },

                fontWeight =
                    FontWeight.Bold

            )


            Spacer(
                modifier =
                    Modifier.height(
                        8.dp
                    )
            )


            Text(

                text =

                    if (
                        enabled
                    ) {

                        "O Priority Call está autorizado a observar as notificações do WhatsApp."

                    } else {

                        "É necessário permitir o acesso às notificações para que o aplicativo consiga identificar chamadas prioritárias."

                    }

            )


            Spacer(
                modifier =
                    Modifier.height(
                        14.dp
                    )
            )


            Button(

                onClick =
                    onConfigure,

                modifier =
                    Modifier.fillMaxWidth()

            ) {

                Text(

                    if (
                        enabled
                    ) {

                        "Abrir configurações"

                    } else {

                        "Ativar acesso"

                    }

                )

            }


            Spacer(
                modifier =
                    Modifier.height(
                        8.dp
                    )
            )


            OutlinedButton(

                onClick =
                    onRefresh,

                modifier =
                    Modifier.fillMaxWidth()

            ) {

                Text(
                    "Verificar status novamente"
                )

            }

        }

    }

}


@Composable
private fun ContactCard(

    contactName: String,

    onRemove: () -> Unit

) {

    Card(

        modifier =
            Modifier.fillMaxWidth()

    ) {

        Row(

            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(
                        16.dp
                    ),

            verticalAlignment =
                Alignment.CenterVertically

        ) {

            Column(

                modifier =
                    Modifier.weight(
                        1f
                    )

            ) {

                Text(

                    text =
                        contactName,

                    fontWeight =
                        FontWeight.Bold

                )


                Text(

                    text =
                        "Contato prioritário",

                    style =
                        MaterialTheme.typography.bodySmall

                )

            }


            TextButton(

                onClick =
                    onRemove

            ) {

                Text(
                    "Remover"
                )

            }

        }

    }

}


@Composable
private fun SettingsTab(

    repeatAlert: Boolean,

    alertDuration: Int,

    selectedSound: String,

    onRepeatChanged:
        (Boolean) -> Unit,

    onDurationClick:
        () -> Unit,

    onSoundClick:
        () -> Unit

) {

    Column(

        modifier =

            Modifier
                .fillMaxSize()
                .verticalScroll(
                    rememberScrollState()
                )
                .padding(
                    20.dp
                )

    ) {

        Text(

            text =
                "Configurações do alerta",

            style =
                MaterialTheme.typography.headlineSmall,

            fontWeight =
                FontWeight.Bold

        )


        Spacer(
            modifier =
                Modifier.height(
                    20.dp
                )
        )


        Card(

            modifier =
                Modifier.fillMaxWidth()

        ) {

            Column(

                modifier =
                    Modifier.padding(
                        18.dp
                    )

            ) {

                Text(

                    text =
                        "Repetir alerta",

                    fontWeight =
                        FontWeight.Bold

                )


                Spacer(
                    modifier =
                        Modifier.height(
                            6.dp
                        )
                )


                Text(

                    text =
                        "Mantém o alerta sendo repetido até que a chamada seja encerrada."

                )


                Spacer(
                    modifier =
                        Modifier.height(
                            12.dp
                        )
                )


                FilterChip(

                    selected =
                        repeatAlert,

                    onClick = {

                        onRepeatChanged(
                            !repeatAlert
                        )

                    },

                    label = {

                        Text(

                            if (
                                repeatAlert
                            ) {

                                "Repetição ativada"

                            } else {

                                "Repetição desativada"

                            }

                        )

                    }

                )

            }

        }


        Spacer(
            modifier =
                Modifier.height(
                    14.dp
                )
        )


        SettingCard(

            title =
                "Duração do alerta",

            description =
                "Tempo de reprodução antes de o alerta terminar automaticamente.",

            value =
                "$alertDuration segundos",

            onClick =
                onDurationClick

        )


        Spacer(
            modifier =
                Modifier.height(
                    14.dp
                )
        )


        SettingCard(

            title =
                "Toque do alerta",

            description =
                "Escolha o som utilizado pelo Priority Call.",

            value =
                selectedSound,

            onClick =
                onSoundClick

        )


        Spacer(
            modifier =
                Modifier.height(
                    24.dp
                )
        )


        Card(

            modifier =
                Modifier.fillMaxWidth(),

            colors =
                CardDefaults.cardColors(

                    containerColor =
                        MaterialTheme.colorScheme.secondaryContainer

                )

        ) {

            Text(

                text =
                    "Importante: o Priority Call foi configurado para tentar emitir o alerta mesmo quando o aparelho está no modo silencioso ou vibração. O comportamento pode variar de acordo com o fabricante e a versão do Android.",

                modifier =
                    Modifier.padding(
                        18.dp
                    )

            )

        }

    }

}


@Composable
private fun SettingCard(

    title: String,

    description: String,

    value: String,

    onClick: () -> Unit

) {

    Card(

        modifier =

            Modifier
                .fillMaxWidth()

    ) {

        Column(

            modifier =
                Modifier.padding(
                    18.dp
                )

        ) {

            Text(

                text =
                    title,

                fontWeight =
                    FontWeight.Bold

            )


            Spacer(
                modifier =
                    Modifier.height(
                        5.dp
                    )
            )


            Text(
                text =
                    description
            )


            Spacer(
                modifier =
                    Modifier.height(
                        10.dp
                    )
            )


            Text(

                text =
                    "Atual: $value",

                color =
                    BlackBackground,

                fontWeight =
                    FontWeight.Bold

            )


            Spacer(
                modifier =
                    Modifier.height(
                        12.dp
                    )
            )


            OutlinedButton(

                onClick =
                    onClick,

                modifier =
                    Modifier.fillMaxWidth()

            ) {

                Text(
                    "Alterar"
                )

            }

        }

    }

}


@Composable
private fun GuideTab() {

    Column(

        modifier =

            Modifier
                .fillMaxSize()
                .verticalScroll(
                    rememberScrollState()
                )
                .padding(
                    20.dp
                )

    ) {

        Text(

            text =
                "Guia e dúvidas",

            style =
                MaterialTheme.typography.headlineSmall,

            fontWeight =
                FontWeight.Bold

        )


        Spacer(
            modifier =
                Modifier.height(
                    20.dp
                )
        )


        GuideCard(

            question =
                "O Priority Call lê minhas mensagens?",

            answer =
                "Não. O aplicativo utiliza o acesso às notificações do Android para identificar notificações relacionadas às chamadas do WhatsApp. Ele não precisa ler o conteúdo das suas conversas."

        )


        GuideCard(

            question =
                "Por que preciso ativar o acesso às notificações?",

            answer =
                "Esse acesso permite que o aplicativo receba informações sobre as notificações geradas pelo WhatsApp e identifique quando uma chamada prioritária é recebida."

        )


        GuideCard(

            question =
                "O alerta funciona no modo silencioso?",

            answer =
                "O Priority Call utiliza reprodução direta de áudio em um serviço de primeiro plano. Em muitos aparelhos isso permite emitir o alerta mesmo no modo silencioso ou vibração, embora fabricantes possam aplicar restrições próprias."

        )


        GuideCard(

            question =
                "Por que devo adicionar contatos prioritários?",

            answer =
                "Somente chamadas de contatos cadastrados como prioritários devem disparar o alerta especial. Isso evita que qualquer chamada do WhatsApp gere um alerta."

        )


        GuideCard(

            question =
                "O que acontece quando uma chamada termina?",

            answer =
                "A chamada perdida ou encerrada libera o sistema para que uma nova chamada prioritária possa gerar outro alerta."

        )


        GuideCard(

            question =
                "O aplicativo precisa ficar aberto?",

            answer =
                "Não é necessário manter a tela do aplicativo aberta. O monitoramento é realizado pelo serviço de notificações do Android."

        )


        Spacer(
            modifier =
                Modifier.height(
                    20.dp
                )
        )


        Card(

            modifier =
                Modifier.fillMaxWidth(),

            colors =
                CardDefaults.cardColors(

                    containerColor =
                        BlackBackgroundContainer

                )

        ) {

            Column(

                modifier =
                    Modifier.padding(
                        18.dp
                    )

            ) {

                Text(

                    text =
                        "Dica",

                    fontWeight =
                        FontWeight.Bold

                )


                Spacer(
                    modifier =
                        Modifier.height(
                            8.dp
                        )
                )


                Text(

                    text =
                        "Depois de configurar o aplicativo, faça um teste real com outro telefone para confirmar se a notificação do WhatsApp está sendo identificada corretamente no seu aparelho."

                )

            }

        }

    }

}


@Composable
private fun GuideCard(

    question: String,

    answer: String

) {

    Card(

        modifier =

            Modifier
                .fillMaxWidth()
                .padding(
                    bottom = 12.dp
                )

    ) {

        Column(

            modifier =
                Modifier.padding(
                    18.dp
                )

        ) {

            Text(

                text =
                    question,

                fontWeight =
                    FontWeight.Bold

            )


            Spacer(
                modifier =
                    Modifier.height(
                        8.dp
                    )
            )


            Text(
                text =
                    answer
            )

        }

    }

}


@Composable
private fun DurationDialog(

    currentDuration: Int,

    onDismiss: () -> Unit,

    onConfirm: (Int) -> Unit

) {

    var value by remember {

        mutableStateOf(
            currentDuration.toString()
        )

    }


    AlertDialog(

        onDismissRequest =
            onDismiss,

        title = {

            Text(
                "Duração do alerta"
            )

        },

        text = {

            OutlinedTextField(

                value =
                    value,

                onValueChange = {

                    if (
                        it.all(
                            Char::isDigit
                        )
                    ) {

                        value = it

                    }

                },

                label = {

                    Text(
                        "Segundos"
                    )

                }

            )

        },

        confirmButton = {

            TextButton(

                onClick = {

                    val duration =

                        value
                            .toIntOrNull()
                            ?.coerceIn(
                                1,
                                300
                            )
                            ?: DEFAULT_ALERT_DURATION


                    onConfirm(
                        duration
                    )

                }

            ) {

                Text(
                    "Salvar"
                )

            }

        },

        dismissButton = {

            TextButton(

                onClick =
                    onDismiss

            ) {

                Text(
                    "Cancelar"
                )

            }

        }

    )

}


@Composable
private fun SoundDialog(

    currentSound: String,

    onDismiss: () -> Unit,

    onConfirm: (String) -> Unit

) {

    /*
     * Estes são os nomes exibidos para o usuário.
     *
     * A correspondência com os arquivos reais está
     * no PriorityCallAlertService:
     *
     * Alerta padrão       -> priority_alert.mp3
     * Alerta alternativo 1 -> priority_alert_2.mp3
     * Alerta alternativo 2 -> priority_alert_3.mp3
     */

    val sounds = listOf(

        "Alerta padrão",

        "Alerta alternativo 1",

        "Alerta alternativo 2"

    )


    var selected by remember {

        mutableStateOf(

            if (
                currentSound in sounds
            ) {

                currentSound

            } else {

                DEFAULT_SOUND

            }

        )

    }


    AlertDialog(

        onDismissRequest =
            onDismiss,

        title = {

            Text(
                "Escolher toque"
            )

        },

        text = {

            Column {

                sounds.forEach { sound ->

                    FilterChip(

                        selected =
                            selected == sound,

                        onClick = {

                            selected =
                                sound

                        },

                        label = {

                            Text(
                                sound
                            )

                        },

                        modifier =
                            Modifier.padding(
                                bottom = 8.dp
                            )

                    )

                }

            }

        },

        confirmButton = {

            TextButton(

                onClick = {

                    onConfirm(
                        selected
                    )

                }

            ) {

                Text(
                    "Salvar"
                )

            }

        },

        dismissButton = {

            TextButton(

                onClick =
                    onDismiss

            ) {

                Text(
                    "Cancelar"
                )

            }

        }

    )

}


fun loadPriorityContacts(
    context: Context
): Set<String> {

    val preferences =

        context.getSharedPreferences(

            PREFS_NAME,

            Context.MODE_PRIVATE

        )


    return preferences.getStringSet(

        "priority_contacts",

        emptySet()

    )?.toSet()

        ?: emptySet()

}


fun removePriorityContact(

    context: Context,

    contactName: String

) {

    val preferences =

        context.getSharedPreferences(

            PREFS_NAME,

            Context.MODE_PRIVATE

        )


    val currentContacts =

        preferences.getStringSet(

            "priority_contacts",

            emptySet()

        )?.toMutableSet()

            ?: mutableSetOf()


    currentContacts.remove(

        contactName

    )


    preferences

        .edit()

        .putStringSet(

            "priority_contacts",

            currentContacts

        )

        .apply()


    Log.d(

        "PRIORITY_CALL",

        "⭐ CONTATO PRIORITÁRIO REMOVIDO: $contactName"

    )

}


fun isNotificationListenerEnabled(

    context: Context

): Boolean {

    val packageName =
        context.packageName


    val enabledListeners =

        Settings.Secure.getString(

            context.contentResolver,

            "enabled_notification_listeners"

        )


    if (
        !enabledListeners.isNullOrEmpty()
    ) {

        val listeners =

            enabledListeners.split(":")


        for (
        listener in listeners
        ) {

            val componentName =

                ComponentName.unflattenFromString(

                    listener

                )


            if (

                componentName != null &&

                componentName.packageName ==
                packageName

            ) {

                return true

            }

        }

    }


    return false

}


fun loadRepeatAlert(
    context: Context
): Boolean {

    return context

        .getSharedPreferences(

            PREFS_NAME,

            Context.MODE_PRIVATE

        )

        .getBoolean(

            PREF_REPEAT_ALERT,

            false

        )

}


fun saveRepeatAlert(

    context: Context,

    value: Boolean

) {

    context

        .getSharedPreferences(

            PREFS_NAME,

            Context.MODE_PRIVATE

        )

        .edit()

        .putBoolean(

            PREF_REPEAT_ALERT,

            value

        )

        .apply()

}


fun loadAlertDuration(
    context: Context
): Int {

    return context

        .getSharedPreferences(

            PREFS_NAME,

            Context.MODE_PRIVATE

        )

        .getInt(

            PREF_ALERT_DURATION,

            DEFAULT_ALERT_DURATION

        )

}


fun saveAlertDuration(

    context: Context,

    value: Int

) {

    context

        .getSharedPreferences(

            PREFS_NAME,

            Context.MODE_PRIVATE

        )

        .edit()

        .putInt(

            PREF_ALERT_DURATION,

            value

        )

        .apply()

}


fun loadSelectedSound(
    context: Context
): String {

    val savedSound =

        context

            .getSharedPreferences(

                PREFS_NAME,

                Context.MODE_PRIVATE

            )

            .getString(

                PREF_SELECTED_SOUND,

                DEFAULT_SOUND

            )
            ?: DEFAULT_SOUND


    /*
     * Corrige automaticamente uma configuração antiga
     * que tenha sido salva nas versões anteriores.
     */

    return when (savedSound) {

        "priority_alert" -> {

            "Alerta padrão"

        }

        "Alerta padrão" -> {

            "Alerta padrão"

        }

        "Alerta prolongado" -> {

            "Alerta alternativo 2"

        }

        "Alerta alternativo 1" -> {

            "Alerta alternativo 1"

        }

        "Alerta alternativo 2" -> {

            "Alerta alternativo 2"

        }

        else -> {

            DEFAULT_SOUND

        }

    }

}


fun saveSelectedSound(

    context: Context,

    value: String

) {

    context

        .getSharedPreferences(

            PREFS_NAME,

            Context.MODE_PRIVATE

        )

        .edit()

        .putString(

            PREF_SELECTED_SOUND,

            value

        )

        .apply()


    Log.d(

        "PRIORITY_CALL",

        "💾 Som salvo nas preferências: $value"

    )

}