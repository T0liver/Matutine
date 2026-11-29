package hu.toliver.matutine

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import hu.toliver.matutine.edition.Edition
import hu.toliver.matutine.edition.EditionTask
import hu.toliver.matutine.edition.EditionTranscript
import hu.toliver.matutine.edition.LightEditField
import hu.toliver.matutine.edition.applyLightEdit
import hu.toliver.matutine.edition.decodeEdition
import hu.toliver.matutine.edition.encodeEdition
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

class WebEditionModel(
    private val token: String,
    initial: Edition,
    private val scope: CoroutineScope,
) {
    var edition by mutableStateOf(initial)
        private set
    var lightEditSaved by mutableStateOf(false)
        private set
    var lightEditError by mutableStateOf<String?>(null)
        private set
    var lightEditResetKey by mutableIntStateOf(0)
        private set

    private var confirmed = initial
    private var saveGeneration = 0
    private var desired: Edition? = null
    private var saveJob: Job? = null

    fun commit(field: LightEditField, value: String) {
        val updated = applyLightEdit(edition, field, value)
        if (updated == edition) {
            if (edition == confirmed) lightEditError = null
            return
        }
        putEdition(updated)
    }

    fun toggleTask(index: Int) {
        val tasks = edition.tasks.toMutableList()
        if (index !in tasks.indices) return
        val task = tasks[index]
        tasks[index] = task.copy(completed = !task.completed)
        putEdition(edition.copy(tasks = tasks))
    }

    fun addTask(title: String) {
        val trimmed = title.trim()
        if (trimmed.isEmpty()) return
        putEdition(edition.copy(tasks = edition.tasks + EditionTask(title = trimmed)))
    }

    fun discardLightEdit() {
        saveGeneration += 1
        lightEditError = null
        edition = confirmed
        lightEditResetKey += 1
        desired = if (saveJob?.isActive == true) confirmed else null
    }

    fun replaceEdition(next: Edition) {
        val inFlight = saveJob?.isActive == true
        saveGeneration += 1
        edition = next
        confirmed = next
        lightEditError = null
        lightEditSaved = false
        desired = if (inFlight) next else null
    }

    private fun putEdition(updated: Edition) {
        edition = updated
        desired = updated
        if (saveJob?.isActive == true) return
        saveJob = scope.launch { drainSaves() }
    }

    private suspend fun drainSaves() {
        while (true) {
            val body = desired ?: return
            desired = null
            val generation = saveGeneration
            val saved = try {
                val response = apiPut("/editions/by-id", token, encodeEdition(body))
                if (response.status == 200) decodeEdition(response.body) else null
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Throwable) {
                null
            }
            if (desired != null) continue
            if (generation != saveGeneration) return
            if (saved == null) {
                lightEditError = EditionTranscript.SAVE_FAILED
                return
            }
            edition = saved
            confirmed = saved
            lightEditError = null
            lightEditSaved = true
        }
    }
}
