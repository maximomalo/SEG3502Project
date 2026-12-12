package infrastructure.services

import application.services.ServiceMeteo
import com.fasterxml.jackson.databind.ObjectMapper
import domain.notifications.Previsions
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Component
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.time.Duration
import java.time.LocalDate

@Component
class OpenMeteoService(
    private val mapper: ObjectMapper,
    @Value("\${app.meteo.url}")
    private val url: String
) : ServiceMeteo {

    private val client = HttpClient.newBuilder()
        .connectTimeout(Duration.ofSeconds(3))
        .build()

    override fun previsions(
        point: String,
        date: LocalDate
    ): Previsions? {
        val coordonnees = point
            .substringAfterLast('(', "")
            .substringBeforeLast(')', "")
            .split(',')

        if (coordonnees.size != 2) {
            return null
        }

        val latitude = coordonnees[0].trim().toDoubleOrNull()
            ?.takeIf { it.isFinite() && it in -90.0..90.0 }
            ?: return null

        val longitude = coordonnees[1].trim().toDoubleOrNull()
            ?.takeIf { it.isFinite() && it in -180.0..180.0 }
            ?: return null

        return try {
            val adresse = URI.create(
                "$url?latitude=$latitude&longitude=$longitude" +
                    "&daily=rain_sum,showers_sum,snowfall_sum" +
                    "&timezone=America%2FToronto" +
                    "&start_date=$date&end_date=$date"
            )

            val request = HttpRequest.newBuilder(adresse)
                .timeout(Duration.ofSeconds(5))
                .header("Accept", "application/json")
                .GET()
                .build()

            val response = client.send(
                request,
                HttpResponse.BodyHandlers.ofString()
            )

            if (response.statusCode() != 200) {
                return null
            }

            val daily = mapper.readTree(response.body())
                .get("daily") ?: return null

            val pluie = daily.get("rain_sum")?.get(0)
                ?.takeIf { it.isNumber }?.asDouble()
                ?: return null

            val averses = daily.get("showers_sum")?.get(0)
                ?.takeIf { it.isNumber }?.asDouble()
                ?: return null

            val neige = daily.get("snowfall_sum")?.get(0)
                ?.takeIf { it.isNumber }?.asDouble()
                ?: return null

            Previsions(
                pluie = pluie + averses > 0,
                neige = neige > 0
            )
        } catch (exception: InterruptedException) {
            Thread.currentThread().interrupt()
            null
        } catch (exception: Exception) {
            null
        }
    }
}
