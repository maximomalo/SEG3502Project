package domain.trails

import java.time.LocalDate

data class PeriodeOuverture(
    val debut: LocalDate,
    val fin: LocalDate
) {
    init {
        require(!fin.isBefore(debut)) {
            "La fin de la période ne peut pas précéder son début."
        }
    }
}
