package com.prioritycall.app

import android.content.Intent
import android.os.Build
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.Log

class WhatsAppNotificationListener : NotificationListenerService() {

    companion object {

        private const val TAG =
            "PRIORITY_CALL"

        private const val PREFS_NAME =
            "PriorityCallPrefs"

        private const val PREF_PRIORITY_CONTACTS =
            "priority_contacts"

        private const val WHATSAPP_PACKAGE =
            "com.whatsapp"

        private const val WHATSAPP_BUSINESS_PACKAGE =
            "com.whatsapp.w4b"
    }


    // =========================================================
    // CONTROLE DA CHAMADA
    // =========================================================

    private var activeCallNotificationKey:
            String? = null



    // =========================================================
    // NOTIFICAÇÃO RECEBIDA
    // =========================================================

    override fun onNotificationPosted(
        sbn: StatusBarNotification
    ) {


        // =====================================================
        // ACEITAR WHATSAPP NORMAL E BUSINESS
        // =====================================================

        if (

            sbn.packageName != WHATSAPP_PACKAGE &&

            sbn.packageName != WHATSAPP_BUSINESS_PACKAGE

        ) {

            return

        }



        val notification =
            sbn.notification


        val extras =
            notification.extras



        // =====================================================
        // OBTER TÍTULO
        // =====================================================

        val title =

            extras.getString(
                "android.title"
            ) ?: ""



        // =====================================================
        // OBTER TEXTO
        // =====================================================

        val text =

            extras.getCharSequence(
                "android.text"
            )?.toString()

                ?: ""



        // =====================================================
        // CHAVE DA NOTIFICAÇÃO
        // =====================================================

        val notificationKey =
            sbn.key



        // =====================================================
        // DEBUG
        // =====================================================

        Log.d(
            TAG,
            "================================"
        )

        Log.d(
            TAG,
            "📱 WHATSAPP DETECTADO"
        )

        Log.d(
            TAG,
            "📦 Pacote: ${sbn.packageName}"
        )

        Log.d(
            TAG,
            "🔑 Chave: $notificationKey"
        )

        Log.d(
            TAG,
            "👤 Título: $title"
        )

        Log.d(
            TAG,
            "📝 Texto: $text"
        )

        Log.d(
            TAG,
            "================================"
        )



        // =====================================================
        // IDENTIFICA TIPO DE CHAMADA
        // =====================================================

        val isIncomingCall =

            text.contains(
                "chamada",
                ignoreCase = true
            )

                    ||

                    text.contains(
                        "ligação",
                        ignoreCase = true
                    )

                    ||

                    text.contains(
                        "call",
                        ignoreCase = true
                    )



        val isVideoCall =

            text.contains(
                "vídeo",
                ignoreCase = true
            )

                    ||

                    text.contains(
                        "video",
                        ignoreCase = true
                    )



        val isVoiceCall =

            isIncomingCall && !isVideoCall



        Log.d(
            TAG,
            "📞 É chamada: $isIncomingCall"
        )

        Log.d(
            TAG,
            "🎥 É vídeo: $isVideoCall"
        )

        Log.d(
            TAG,
            "☎️ É voz: $isVoiceCall"
        )



        // =====================================================
        // PROCESSAR CHAMADA RECEBIDA
        // =====================================================

        if (
            isIncomingCall
        ) {

            processIncomingCall(

                contactName =
                    title,

                notificationKey =
                    notificationKey

            )

        }        // =====================================================
        // IDENTIFICAR CHAMADA PERDIDA
        // =====================================================

        val isMissedCall =

            text.contains(
                "perdida",
                ignoreCase = true
            )

                    ||

                    text.contains(
                        "missed",
                        ignoreCase = true
                    )


        if (
            isMissedCall
        ) {

            processMissedCall(

                contactName =
                    title,

                notificationKey =
                    notificationKey

            )

        }

    }



    // =========================================================
    // PROCESSAR CHAMADA RECEBIDA
    // =========================================================

    private fun processIncomingCall(

        contactName: String,

        notificationKey: String

    ) {


        Log.d(
            TAG,
            "📞 CHAMADA RECEBIDA DETECTADA!"
        )


        Log.d(
            TAG,
            "👤 CONTATO: $contactName"
        )


        Log.d(
            TAG,
            "🔑 NOTIFICAÇÃO: $notificationKey"
        )



        // =====================================================
        // CARREGAR CONTATOS PRIORITÁRIOS
        // =====================================================

        val preferences =

            getSharedPreferences(

                PREFS_NAME,

                MODE_PRIVATE

            )



        val priorityContacts =

            preferences.getStringSet(

                PREF_PRIORITY_CONTACTS,

                emptySet()

            )?.toSet()

                ?: emptySet()



        Log.d(
            TAG,
            "⭐ CONTATOS PRIORITÁRIOS: $priorityContacts"
        )



        if (
            priorityContacts.isEmpty()
        ) {


            Log.d(
                TAG,
                "⚠️ Nenhum contato prioritário configurado"
            )


            return

        }



        // =====================================================
        // COMPARAR CONTATO
        // =====================================================

        val isPriorityContact =

            priorityContacts.any {

                    priorityContact ->


                contactName.trim()

                    .equals(

                        priorityContact.trim(),

                        ignoreCase = true

                    )

            }



        if (
            !isPriorityContact
        ) {


            Log.d(
                TAG,
                "🔕 Contato não prioritário"
            )


            return

        }



        // =====================================================
        // CONTATO PRIORITÁRIO CONFIRMADO
        // =====================================================


        Log.d(
            TAG,
            "⭐ CONTATO PRIORITÁRIO CONFIRMADO"
        )



        if (

            activeCallNotificationKey !=

            notificationKey

        ) {


            Log.d(
                TAG,
                "📞 Nova chamada prioritária"
            )


            activeCallNotificationKey =

                notificationKey


        } else {


            Log.d(
                TAG,
                "🔄 Atualização da chamada prioritária"
            )


        }



        // =====================================================
        // INICIAR ALERTA
        // =====================================================


        startPriorityAlertService()



        Log.d(
            TAG,
            "🔊 ALERTA PRIORITÁRIO ENVIADO"
        )



        sendPriorityNotification(

            contactName

        )

    }



    // =========================================================
    // PROCESSAR CHAMADA PERDIDA
    // =========================================================

    private fun processMissedCall(

        contactName: String,

        notificationKey: String

    ) {


        Log.d(
            TAG,
            "📵 CHAMADA PERDIDA"
        )


        Log.d(
            TAG,
            "👤 CONTATO: $contactName"
        )


        stopPriorityAlertService()



        activeCallNotificationKey =
            null



        Log.d(
            TAG,
            "🔇 ALERTA ENCERRADO"
        )

    }    // =========================================================
    // INICIAR ALERTA
    // =========================================================

    private fun startPriorityAlertService() {

        try {

            Log.d(
                TAG,
                "🔊 Iniciando PriorityCallAlertService"
            )


            val alertIntent =

                Intent(

                    this,

                    PriorityCallAlertService::class.java

                )


            alertIntent.action =

                PriorityCallAlertService.ACTION_START



            if (

                Build.VERSION.SDK_INT >=

                Build.VERSION_CODES.O

            ) {


                startForegroundService(

                    alertIntent

                )


            } else {


                startService(

                    alertIntent

                )

            }



            Log.d(
                TAG,
                "✅ ACTION_START enviado"
            )


        } catch (

            e: Exception

        ) {


            Log.e(

                TAG,

                "❌ Erro ao iniciar alerta",

                e

            )

        }

    }





    // =========================================================
    // PARAR ALERTA
    // =========================================================

    private fun stopPriorityAlertService() {


        try {


            Log.d(
                TAG,
                "🔇 Parando alerta prioritário"
            )



            val stopIntent =

                Intent(

                    this,

                    PriorityCallAlertService::class.java

                )



            stopIntent.action =

                PriorityCallAlertService.ACTION_STOP



            startService(

                stopIntent

            )



            Log.d(
                TAG,
                "✅ ACTION_STOP enviado"
            )



        } catch (

            e: Exception

        ) {


            Log.e(

                TAG,

                "❌ Erro ao parar alerta",

                e

            )

        }

    }





    // =========================================================
    // NOTIFICAÇÃO VISUAL
    // =========================================================

    private fun sendPriorityNotification(

        contactName: String

    ) {


        try {


            Log.d(

                TAG,

                "📢 Notificação visual preparada: $contactName"

            )


            // Aqui futuramente entra a nova interface
            // da versão 2.0 do Priority Call.



        } catch (

            e: Exception

        ) {


            Log.e(

                TAG,

                "❌ Erro na notificação visual",

                e

            )

        }

    }

}