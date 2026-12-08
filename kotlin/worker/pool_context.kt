package worker

import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.ReceiveChannel
import kotlinx.coroutines.channels.SendChannel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

// context.WithTimeout -> withTimeoutOrNull
// select { ctx.Done(); jobs <- job } -> send/receive ที่ถูก cancel ได้
// buffered chan -> Channel(capacity)

private data class Job(
    val id: Int,
)

private data class JobResult(
    val jobId: Int,
    val isSuccess: Boolean,
)

suspend fun runPoolWithContext() =
    coroutineScope {
        val numJobs = 100
        val numWorkers = 5
        val jobs = Channel<Job>(capacity = numJobs)
        val results = Channel<JobResult>(capacity = numJobs)

        val work =
            launch {
                withTimeoutOrNull(10_000) {
                    coroutineScope {
                        val workers =
                            List(numWorkers) {
                                launch { contextWorker(jobs, results) }
                            }
                        launch {
                            try {
                                for (id in 1..numJobs) {
                                    if (!isActive) return@launch
                                    jobs.send(Job(id))
                                }
                            } finally {
                                jobs.close()
                            }
                        }
                        workers.joinAll()
                    }
                }
                results.close()
            }

        for (result in results) {
            if (!result.isSuccess) {
                println("job ${result.jobId} failed")
                continue
            }
            println("job ${result.jobId} success")
        }
        work.join()
    }

private suspend fun contextWorker(
    jobs: ReceiveChannel<Job>,
    results: SendChannel<JobResult>,
) {
    for (job in jobs) {
        results.send(executeJob(job))
    }
}

private suspend fun executeJob(job: Job): JobResult {
    val finished =
        withTimeoutOrNull(1_000) {
            delay(10)
            true
        } ?: false
    return JobResult(jobId = job.id, isSuccess = finished)
}
