package br.com.nexustv

import android.app.Application
import android.net.Uri
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.AtomicFile
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

private class LocalStore(app: Application) {
    private val file = AtomicFile(File(app.noBackupFilesDir, "library-v1"))
    private val alias = "nexus-library-v1"

    private fun key(): SecretKey {
        val keys = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (keys.getKey(alias, null) as? SecretKey)?.let { return it }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        val spec = KeyGenParameterSpec.Builder(alias, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .build()
        generator.init(spec)
        return generator.generateKey()
    }

    fun load(): Library {
        if (!file.baseFile.exists() && !File(file.baseFile.path + ".bak").exists()) return Library()
        val bytes = file.readFully()
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(128, bytes.copyOfRange(0, 12)))
        val rows = JSONArray(String(cipher.doFinal(bytes, 12, bytes.size - 12), Charsets.UTF_8))
        val favorites = mutableSetOf<String>()
        val stations = List(rows.length()) { index ->
            val row = rows.getJSONObject(index)
            val url = row.getString("url")
            if (row.getBoolean("favorite")) favorites.add(url)
            Station(row.getString("title"), url, row.getString("group"), row.optBoolean("tuned", false),
                row.optString("art"),row.optLong("start"),row.optLong("end"),row.optString("source"),row.optString("desc"))
        }
        return Library(stations, favorites)
    }

    fun save(library: Library) {
        val rows = JSONArray()
        library.stations.forEach {
            rows.put(JSONObject().put("title", it.title).put("url", it.url)
                .put("art",it.cover).put("start",it.start).put("end",it.end).put("source",it.source).put("desc",it.synopsis)
                .put("group", it.group).put("tuned", it.tuned).put("favorite", it.url in library.favorites))
        }
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key())
        val payload = cipher.iv + cipher.doFinal(rows.toString().toByteArray())
        val output = file.startWrite()
        try {
            output.write(payload)
            file.finishWrite(output)
        } catch (error: Exception) {
            file.failWrite(output)
            throw error
        }
    }

    fun clear() {
        file.delete()
        check(!file.baseFile.exists() && !File(file.baseFile.path + ".bak").exists())
    }
}

data class LibraryState(
    val library: Library = Library(),
    val busy: Boolean = false,
    val locked: Boolean = false,
    val message: String = ""
)

class LibraryModel(private val application: Application) : AndroidViewModel(application) {
    private val storage = LocalStore(application)
    private val current = MutableStateFlow(LibraryState())
    val state = current.asStateFlow()

    init { reload() }

    private fun transact(loading: Boolean = false, task: (Library) -> LibraryState) {
        val before = current.value
        if (before.busy) return
        current.value = before.copy(busy = true, message = "")
        viewModelScope.launch {
            current.value = try {
                withContext(Dispatchers.IO) { task(before.library) }
            } catch (error: Exception) {
                val message = when {
                    loading -> "Falha ao abrir os dados locais. Tente novamente antes de apagá-los."
                    error is IllegalArgumentException && error.message?.startsWith("Para HLS") == true ->
                        "Para HLS, cole o endereço HTTPS do manifesto."
                    else -> "Operação não concluída. Confira a lista e o espaço disponível."
                }
                before.copy(locked = loading || before.locked, message = message)
            }
        }
    }

    fun reload() = transact(loading = true) { LibraryState(storage.load()) }

    fun importList(text: String = "", uri: Uri? = null) = transact { before ->
        if (current.value.locked) error("locked")
        val raw = if (uri == null) text else
            requireNotNull(application.contentResolver.openInputStream(uri)).use { Playlist.read(it) }
        val items = Playlist.parse(raw)
        if (items.isEmpty()) return@transact LibraryState(before, message = "Nenhum item HTTPS válido. Lista mantida.")
        val library = before.merge(items)
        storage.save(library)
        LibraryState(library, message = "Importação concluída. Itens HTTPS processados: " + items.size)
    }

    fun subscribe(address:String) = transact { before ->
        require(!current.value.locked && address.startsWith("https://") && address.length<=2048)
        val items=Playlist.parse(downloadList(address)).map { it.copy(source=address) }
        val next=before.copy(stations=before.stations.filterNot { it.source==address }).merge(items)
        storage.save(next)
        LibraryState(next,message="Lista atualizada • "+items.size+" itens")
    }

    suspend fun refreshLists() {
        val sources=state.first { !it.busy }.library.stations.map { it.source }.distinct().filter { it.isNotEmpty() }
        for(address in sources){
            if(state.first { !it.busy }.library.stations.any { it.source==address }) subscribe(address)
        }
    }

    suspend fun recordSignals(signals: List<Station>, complete: Boolean): Boolean {
        val before = state.first { !it.busy }
        if (before.locked || signals.isEmpty()) return false
        val result = before.library.withSignals(signals, complete)
        if (result == before.library) return true
        transact { storage.save(result); LibraryState(result) }
        return state.first { !it.busy }.library == result
    }

    fun toggle(station: Station) = transact { before ->
        val updated = before.toggle(station.url)
        storage.save(updated)
        LibraryState(updated)
    }

    fun clear() = transact {
        storage.clear()
        LibraryState(message = "Lista e favoritos removidos deste dispositivo.")
    }
}
