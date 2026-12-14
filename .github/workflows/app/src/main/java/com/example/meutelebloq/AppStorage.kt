package com.example.meutelebloq

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class RegistroBloqueio(
    val numero: String,
    val motivo: String,
    val dataHora: String
)

object AppStorage {
    private const val PREFS_NAME = "telebloq_prefs"
    private const val KEY_ATIVO = "bloqueio_ativo"
    private const val KEY_REPETIDAS = "permitir_repetidas"
    private const val KEY_LOGS = "historico_bloqueios"
    private const val KEY_ULTIMAS_CHAMADAS = "ultimas_chamadas_json"

    fun isBloqueioAtivo(context: Context): Boolean =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_ATIVO, true)

    fun setBloqueioAtivo(context: Context, ativo: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putBoolean(KEY_ATIVO, ativo).apply()
    }

    fun isPermitirRepetidas(context: Context): Boolean =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_REPETIDAS, true)

    fun setPermitirRepetidas(context: Context, permitir: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putBoolean(KEY_REPETIDAS, permitir).apply()
    }

    fun verificarERegistrarTentativa(context: Context, numero: String): Boolean {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val agora = System.currentTimeMillis()
        val janelaTempo = 3 * 60 * 1000L

        val jsonStr = prefs.getString(KEY_ULTIMAS_CHAMADAS, "{}") ?: "{}"
        val json = JSONObject(jsonStr)

        val ultimaVez = json.optLong(numero, 0L)
        val isRepetida = (ultimaVez > 0L) && ((agora - ultimaVez) <= janelaTempo)

        val novoJson = JSONObject()
        val keys = json.keys()
        while (keys.hasNext()) {
            val k = keys.next()
            val t = json.optLong(k, 0L)
            if ((agora - t) <= janelaTempo) {
                novoJson.put(k, t)
            }
        }
        novoJson.put(numero, agora)
        prefs.edit().putString(KEY_ULTIMAS_CHAMADAS, novoJson.toString()).apply()

        return isRepetida
    }

    fun adicionarLog(context: Context, numero: String, motivo: String) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val array = JSONArray(prefs.getString(KEY_LOGS, "[]"))

        val sdf = SimpleDateFormat("dd/MM HH:mm", Locale.getDefault())
        val item = JSONObject().apply {
            put("numero", numero)
            put("motivo", motivo)
            put("dataHora", sdf.format(Date()))
        }

        val novoArray = JSONArray()
        novoArray.put(item)
        for (i in 0 until minOf(array.length(), 49)) {
            novoArray.put(array.getJSONObject(i))
        }

        prefs.edit().putString(KEY_LOGS, novoArray.toString()).apply()
    }

    fun obterLogs(context: Context): List<RegistroBloqueio> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val array = JSONArray(prefs.getString(KEY_LOGS, "[]"))
        val lista = mutableListOf<RegistroBloqueio>()

        for (i in 0 until array.length()) {
            val obj = array.getJSONObject(i)
            lista.add(
                RegistroBloqueio(
                    numero = obj.optString("numero", "Desconhecido"),
                    motivo = obj.optString("motivo", "Fora da agenda"),
                    dataHora = obj.optString("dataHora", "")
                )
            )
        }
        return lista
    }

    fun limparLogs(context: Context) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().remove(KEY_LOGS).apply()
    }
}
