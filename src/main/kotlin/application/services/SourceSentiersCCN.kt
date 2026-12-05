package application.services

import domain.trails.DonneesCCN

interface SourceSentiersCCN {
    fun recupererSentiers(): List<DonneesCCN>
}
