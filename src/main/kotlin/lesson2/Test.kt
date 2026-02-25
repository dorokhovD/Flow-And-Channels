package lesson2

import kotlin.random.Random
import kotlin.random.nextInt

fun main() {
    var filterCount = 0
    var mapCount = 0

    sequence<Int> {
        println("Start generation")
        yield(0)
        println("Generate random numbers")
        repeat(100) {
            yield(Random.nextInt(1000))
        }
    }.filter {
        println("Filter: $it")
        filterCount++
        it % 2 == 0
    }.map {
        println("Map: $it")
        mapCount++
        it * 10
    }.take(10).count()

    println("Filtered: $filterCount")
    println("Mapped: $mapCount")
}