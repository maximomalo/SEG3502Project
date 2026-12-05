package stubs

import application.services.SourceSentiersCCN
import domain.trails.DonneesCCN

class SourceSentiersCCNStub : SourceSentiersCCN {
    var indisponible = false
    var nombreAppels = 0
        private set

    val donnees = mutableListOf<DonneesCCN>()

    override fun recupererSentiers(): List<DonneesCCN> {
        nombreAppels++

        check(!indisponible) {
            "La source CCN est indisponible."
        }

        return donnees.toList()
    }
}
