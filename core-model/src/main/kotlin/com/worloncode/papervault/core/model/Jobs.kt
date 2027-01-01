package com.worloncode.papervault.core.model

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong

enum class JobState { Running, Done, Failed, Cancelled }

data class AppJob(
    val id: Long,
    val title: String,
    val state: JobState = JobState.Running,
    val progress: Progress = Progress(0, 0),
    val message: String? = null,
)

/** Long work that goes on after its screen is left. Watch [jobs] for progress and results. */
class JobRunner(private val scope: CoroutineScope) {
    private val mutable = MutableStateFlow<List<AppJob>>(emptyList())
    val jobs: StateFlow<List<AppJob>> = mutable
    private val running = ConcurrentHashMap<Long, Job>()
    private val ids = AtomicLong()

    /** [work] returns the message to show when it is done. */
    fun start(title: String, work: suspend (report: (Progress) -> Unit) -> String?): Long {
        val id = ids.incrementAndGet()
        mutable.update { it + AppJob(id, title) }
        running[id] = scope.launch {
            try {
                val message = work { p -> change(id) { it.copy(progress = p) } }
                change(id) { it.copy(state = JobState.Done, message = message) }
            } catch (e: kotlinx.coroutines.CancellationException) {
                change(id) { it.copy(state = JobState.Cancelled) }
                throw e
            } catch (e: Exception) {
                change(id) { it.copy(state = JobState.Failed, message = e.message) }
            } finally {
                running.remove(id)
            }
        }
        return id
    }

    fun cancel(id: Long) { running[id]?.cancel() }

    fun clearFinished() = mutable.update { list -> list.filter { it.state == JobState.Running } }

    private fun change(id: Long, to: (AppJob) -> AppJob) =
        mutable.update { list -> list.map { if (it.id == id) to(it) else it } }
}
