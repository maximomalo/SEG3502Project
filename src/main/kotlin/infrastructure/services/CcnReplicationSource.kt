package infrastructure.services

import application.services.SourceSentiersCCN
import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.ObjectMapper
import domain.trails.*
import org.springframework.core.io.ClassPathResource
import org.springframework.stereotype.Component
import java.time.OffsetDateTime
import java.time.ZoneId
import java.util.Locale
import java.util.UUID

@Component
class CcnReplicationSource(
    private val mapper: ObjectMapper
) : SourceSentiersCCN {

    override fun recupererSentiers(): List<DonneesCCN> {
        val document = ClassPathResource("ccn/sentiers.json")
            .inputStream.use {
                mapper.readTree(it)
            }

        val dateCopie = OffsetDateTime.parse(
            document.path("downloadedAt").asText()
        ).atZoneSameInstant(ZoneId.of("America/Toronto"))

        return document.path("features").mapNotNull { feature ->
            convertir(feature, dateCopie)
        }.take(40)
    }

    private fun convertir(
        feature: JsonNode,
        dateCopie: java.time.ZonedDateTime
    ): DonneesCCN? {
        val attributs = feature.path("attributes")

        if (
            attributs.path("HIKING").asText() != "Y" ||
            attributs.path("WINTER_WAL").asText() != "Y"
        ) {
            return null
        }

        val identifiant = attributs.path("OBJECTID").asText()
        if (identifiant.isBlank()) {
            return null
        }

        val difficulteSource = attributs.path("DIFFICULTY")
            .asText()
            .lowercase(Locale.ROOT)

        val difficulte = when {
            difficulteSource.startsWith("easy") ->
                Difficulte.FACILE

            difficulteSource.startsWith("most") ||
                difficulteSource.contains("très difficile") ->
                Difficulte.TRES_DIFFICILE

            difficulteSource.startsWith("difficult") ->
                Difficulte.DIFFICILE

            else -> return null
        }

        val saisonSource = attributs.path("SEASON").asText()

        val saisons = when {
            saisonSource.startsWith("Year-Round") ->
                Saison.entries.toSet()

            saisonSource.startsWith("Winter") ->
                setOf(Saison.HIVER)

            else -> return null
        }

        val coordonnees = feature.path("geometry")
            .path("paths")
            .path(0)
            .path(0)

        if (
            !coordonnees.path(0).isNumber ||
            !coordonnees.path(1).isNumber
        ) {
            return null
        }

        val longitude = coordonnees.path(0).asDouble()
        val latitude = coordonnees.path(1).asDouble()

        val nomFrancais = attributs.path("TRAIL_NAME_FR").asText()
        val nomAnglais = attributs.path("TRAIL_NAME").asText()

        val nom = listOf(nomFrancais, nomAnglais).firstOrNull {
            it.isNotBlank() && it != "N/A" && it != "null"
        } ?: "Sentier CCN"

        return DonneesCCN(
            id = UUID.nameUUIDFromBytes(
                "ccn-arcgis-$identifiant".toByteArray(Charsets.UTF_8)
            ),
            identifiantCCN = "CCN-$identifiant",
            nom = "$nom — segment $identifiant",
            difficulte = difficulte,
            randonneePermise = true,
            saisonsOuverture = saisons,
            derniereActualisation = dateCopie,
            pointDepart = PointDepart(
                nom = "Point de rencontre — segment CCN $identifiant",
                latitude = latitude,
                longitude = longitude
            ),
            periodesOuverture = listOf(
                PeriodeOuverture(
                    debut = dateCopie.toLocalDate(),
                    fin = dateCopie.toLocalDate().plusYears(1)
                )
            )
        )
    }
}
