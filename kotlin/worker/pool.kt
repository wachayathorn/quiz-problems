package worker

import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.ReceiveChannel
import kotlinx.coroutines.channels.SendChannel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch

// goroutine          -> launch
// unbuffered chan    -> Channel()
// jobs <- job        -> jobs.send(job)
// close(jobs)        -> jobs.close()
// for job := range   -> for (job in jobs)
// WaitGroup          -> joinAll()

private data class Job(
    val id: Int,
    val url: String,
)

private data class Result(
    val jobId: Int,
    val url: String,
    val statusCode: Int,
)

private val urls =
    listOf(
        "https://httpbin.org/status/200",
        "https://httpbin.org/status/404",
        "https://httpbin.org/status/500",
        "https://httpbin.org/status/500",
        "https://httpbin.org/delay/1",
        "https://httpbin.org/delay/1",
        "https://httpbin.org/status/200",
        "https://httpbin.org/status/200",
        "https://httpbin.org/status/404",
        "https://httpbin.org/status/500",
        "https://httpbin.org/delay/1",
        "https://httpbin.org/status/200",
        "https://httpbin.org/status/200",
        "https://httpbin.org/status/404",
        "https://httpbin.org/status/404",
    )

suspend fun runPool() =
    coroutineScope {
        val jobs = Channel<Job>()
        val results = Channel<Result>()

        val workers =
            List(3) {
                launch { poolWorker(jobs, results) }
            }

        launch {
            for ((index, url) in urls.withIndex()) {
                jobs.send(Job(id = index + 1, url = url))
            }
            jobs.close()
        }

        launch {
            workers.joinAll()
            results.close()
        }

        for (result in results) {
            println("job-${result.jobId} ${result.url} → ${result.statusCode}")
        }
    }

private suspend fun poolWorker(
    jobs: ReceiveChannel<Job>,
    results: SendChannel<Result>,
) {
    for (job in jobs) {
        val statusCode = job.url.substringAfterLast("/").toIntOrNull() ?: 0
        results.send(
            Result(
                jobId = job.id,
                url = job.url,
                statusCode = statusCode,
            ),
        )
    }
}
