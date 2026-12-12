package infrastructure

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.runApplication

@SpringBootApplication
class CairnApplication

fun main(args: Array<String>) {
    runApplication<CairnApplication>(*args)
}
