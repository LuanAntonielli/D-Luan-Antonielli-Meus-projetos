package com.prioritycall.app

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.util.Log
import androidx.core.app.NotificationCompat


class PriorityCallAlertService : Service() {


    private var mediaPlayer: MediaPlayer? = null

    private var alertActive = false

    private val alertHandler = Handler()

    private var alertStopRunnable: Runnable? = null


    private var currentCallType = "VOICE"



    companion object {


        private const val TAG =
            "PRIORITY_CALL"


        private const val CHANNEL_ID =
            "priority_call_audio_service"


        private const val SERVICE_NOTIFICATION_ID =
            2001


        private const val PREFS_NAME =
            "PriorityCallPrefs"


        private const val PREF_SELECTED_SOUND =
            "selected_sound"


        private const val PREF_REPEAT_ALERT =
            "repeat_alert"


        private const val PREF_ALERT_DURATION =
            "alert_duration"


        const val EXTRA_CALL_TYPE =
            "call_type"


        const val CALL_TYPE_VOICE =
            "VOICE"


        const val CALL_TYPE_VIDEO =
            "VIDEO"


        const val ACTION_START =
            "com.prioritycall.app.START_ALERT"


        const val ACTION_STOP =
            "com.prioritycall.app.STOP_ALERT"

    }



    override fun onCreate() {

        super.onCreate()

        Log.d(
            TAG,
            "🔊 PriorityCallAlertService iniciado"
        )

        createServiceNotificationChannel()

    }



    override fun onStartCommand(
        intent: Intent?,
        flags: Int,
        startId: Int
    ): Int {


        when(intent?.action) {


            ACTION_START -> {


                Log.d(
                    TAG,
                    "🔊 ACTION_START recebido"
                )


                currentCallType =

                    intent.getStringExtra(
                        EXTRA_CALL_TYPE
                    )
                        ?: CALL_TYPE_VOICE


                alertActive = true


                alertStopRunnable?.let {

                    alertHandler.removeCallbacks(it)

                }



                val preferences =

                    getSharedPreferences(
                        PREFS_NAME,
                        Context.MODE_PRIVATE
                    )


                val duration =

                    preferences.getInt(
                        PREF_ALERT_DURATION,
                        30000
                    )



                alertStopRunnable = Runnable {


                    Log.d(
                        TAG,
                        "⏱ Tempo limite atingido"
                    )


                    alertActive = false

                    stopAlert()

                    removeForegroundNotification()

                }



                alertHandler.postDelayed(

                    alertStopRunnable!!,

                    duration.toLong()

                )



                releaseMediaPlayer()


                startAlert()

            }



            ACTION_STOP -> {


                alertActive = false


                alertStopRunnable?.let {

                    alertHandler.removeCallbacks(it)

                }


                stopAlert()


                removeForegroundNotification()

            }

        }


        return START_NOT_STICKY

    }






    private fun startAlert() {


        try {


            val preferences =

                getSharedPreferences(
                    PREFS_NAME,
                    Context.MODE_PRIVATE
                )


            val selectedSound =

                preferences.getString(
                    PREF_SELECTED_SOUND,
                    "priority_alert"
                )
                    ?: "priority_alert"



            val repeatAlert =

                preferences.getBoolean(
                    PREF_REPEAT_ALERT,
                    false
                )



            val soundResourceId =

                when(selectedSound) {


                    "priority_alert",
                    "Alerta padrão" ->

                        R.raw.priority_alert


                    "priority_alert_2",
                    "Alerta alternativo 1" ->

                        R.raw.priority_alert_2


                    "priority_alert_3",
                    "Alerta alternativo 2" ->

                        R.raw.priority_alert_3


                    else ->

                        R.raw.priority_alert

                }



            val player = MediaPlayer()


            mediaPlayer = player



            player.setAudioAttributes(

                AudioAttributes.Builder()

                    .setUsage(
                        AudioAttributes.USAGE_ALARM
                    )

                    .setContentType(
                        AudioAttributes.CONTENT_TYPE_SONIFICATION
                    )

                    .build()

            )



            val descriptor =

                resources.openRawResourceFd(
                    soundResourceId
                )



            player.setDataSource(

                descriptor.fileDescriptor,

                descriptor.startOffset,

                descriptor.length

            )


            descriptor.close()


            player.prepare()


            player.setOnCompletionListener {


                releaseMediaPlayer()



                if(

                    alertActive &&

                    repeatAlert

                ) {


                    Handler(
                        mainLooper
                    ).postDelayed({


                        if(alertActive){

                            startAlert()

                        }


                    },200)


                }


            }



            startForeground(

                SERVICE_NOTIFICATION_ID,

                createServiceNotification()

            )


            player.start()



        } catch(e: Exception) {


            Log.e(
                TAG,
                "Erro ao iniciar alerta",
                e
            )


            releaseMediaPlayer()


        }

    }    private fun stopAlert() {


        val player = mediaPlayer



        if(player == null){

            return

        }



        try {


            if(player.isPlaying){

                player.stop()

            }


        } catch(e: Exception){


            Log.w(
                TAG,
                "Erro ao parar áudio",
                e
            )


        } finally {


            try {

                player.release()


            } catch(e: Exception){


                Log.w(
                    TAG,
                    "Erro ao liberar player",
                    e
                )

            }



            mediaPlayer = null


        }

    }





    private fun releaseMediaPlayer(){


        val player = mediaPlayer



        if(player == null){

            return

        }



        try {


            player.release()


        } catch(e: Exception){


            Log.w(
                TAG,
                "Erro ao liberar MediaPlayer",
                e
            )


        } finally {


            mediaPlayer = null

        }


    }





    private fun removeForegroundNotification(){


        try {


            if(

                Build.VERSION.SDK_INT >=

                Build.VERSION_CODES.N

            ){


                stopForeground(
                    STOP_FOREGROUND_REMOVE
                )


            } else {


                @Suppress("DEPRECATION")

                stopForeground(true)

            }


        } catch(e: Exception){


            Log.e(
                TAG,
                "Erro removendo notificação",
                e
            )

        }


    }





    private fun createServiceNotificationChannel(){


        if(

            Build.VERSION.SDK_INT >=

            Build.VERSION_CODES.O

        ){


            val channel = NotificationChannel(

                CHANNEL_ID,

                "Priority Call - Serviço de alerta",

                NotificationManager.IMPORTANCE_LOW

            )



            channel.setSound(
                null,
                null
            )



            val manager =

                getSystemService(
                    NotificationManager::class.java
                )


            manager.createNotificationChannel(
                channel
            )


        }


    }





    private fun createServiceNotification():

            Notification {


        return NotificationCompat.Builder(

            this,

            CHANNEL_ID

        )

            .setSmallIcon(
                android.R.drawable.ic_dialog_info
            )

            .setContentTitle(
                "Priority Call"
            )

            .setContentText(
                "Alerta prioritário ativo"
            )

            .setPriority(
                NotificationCompat.PRIORITY_LOW
            )

            .setOngoing(true)

            .build()

    }





    override fun onBind(
        intent: Intent?
    ): IBinder? {


        return null

    }





    override fun onDestroy(){


        alertActive = false



        alertStopRunnable?.let {

            alertHandler.removeCallbacks(it)

        }



        stopAlert()



        super.onDestroy()

    }


}