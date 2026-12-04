package stubs

import application.services.ServiceHachage

class ServiceHachageStub : ServiceHachage {
    override fun hacher(motDePasse: String): String {
        return "TEST-HASH:$motDePasse"
    }

    override fun verifier(motDePasse: String, hash: String): Boolean {
        return hash == hacher(motDePasse)
    }
}
