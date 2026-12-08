package worker

import kotlinx.coroutines.runBlocking

fun main() =
    runBlocking {
        println("== pool ==")
        runPool()
        println("== pool with timeout ==")
        runPoolWithContext()
    }
