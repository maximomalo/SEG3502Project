package contracts.steps

import io.cucumber.java.en.Given
import io.cucumber.java.en.Then
import org.junit.Assert.assertNotNull

class EtapesCommunes(
    private val etat: EtatRandonneeScenario,
    private val resultat: ResultatCommandeScenario
) {
    @Given("la date limite est maintenant atteinte")
    fun atteindreDateLimite() {
        etat.dateLimiteAtteinte = true
    }

    @Then("la demande est refusée")
    fun verifierRefus() {
        assertNotNull(
            "La commande aurait dû être refusée.",
            resultat.erreur
        )
    }
}
