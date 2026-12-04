package domain.hikers

class CodeInvitation(
    val code: String,
    utiliseInitialement: Boolean = false
) {
    var utilise: Boolean = utiliseInitialement
        private set

    init {
        require(code.isNotBlank()) {
            "Le code d'invitation est obligatoire."
        }
    }

    fun marquerUtilise() {
        check(!utilise) {
            "Ce code d'invitation est déjà utilisé."
        }

        utilise = true
    }
}
