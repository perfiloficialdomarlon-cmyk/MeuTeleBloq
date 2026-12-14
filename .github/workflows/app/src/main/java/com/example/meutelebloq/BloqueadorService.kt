package com.example.meutelebloq

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.ContactsContract
import android.telecom.Call
import android.telecom.CallScreeningService
import androidx.core.content.ContextCompat

class BloqueadorService : CallScreeningService() {

    override fun onScreenCall(callDetails: Call.Details) {
        if (!AppStorage.isBloqueioAtivo(this)) {
            permitirChamada(callDetails)
            return
        }

        val numeroRecebido = callDetails.handle?.schemeSpecificPart

        if (numeroRecebido.isNullOrBlank()) {
            AppStorage.adicionarLog(this, "Número Oculto", "Sem identificação")
            rejeitarChamada(callDetails)
            return
        }

        if (verificarSeContatoExiste(numeroRecebido)) {
            permitirChamada(callDetails)
            return
        }

        if (AppStorage.isPermitirRepetidas(this)) {
            val ligouRecentemente = AppStorage.verificarERegistrarTentativa(this, numeroRecebido)
            if (ligouRecentemente) {
                permitirChamada(callDetails)
                return
            }
        }

        AppStorage.adicionarLog(this, numeroRecebido, "Fora da agenda")
        rejeitarChamada(callDetails)
    }

    private fun permitirChamada(callDetails: Call.Details) {
        val resposta = CallResponse.Builder()
            .setDisallowCall(false)
            .build()
        respondToCall(callDetails, resposta)
    }

    private fun rejeitarChamada(callDetails: Call.Details) {
        val resposta = CallResponse.Builder()
            .setDisallowCall(true)
            .setRejectCall(true)
            .setSkipCallLog(false)
            .setSkipNotification(true)
            .build()
        respondToCall(callDetails, resposta)
    }

    private fun verificarSeContatoExiste(numero: String): Boolean {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_CONTACTS)
            != PackageManager.PERMISSION_GRANTED
        ) {
            return true
        }

        return try {
            val uri = Uri.withAppendedPath(
                ContactsContract.PhoneLookup.CONTENT_FILTER_URI,
                Uri.encode(numero)
            )
            val projection = arrayOf(ContactsContract.PhoneLookup._ID)
            contentResolver.query(uri, projection, null, null, null)?.use { cursor ->
                cursor.moveToFirst()
            } ?: false
        } catch (e: Exception) {
            false
        }
    }
}
