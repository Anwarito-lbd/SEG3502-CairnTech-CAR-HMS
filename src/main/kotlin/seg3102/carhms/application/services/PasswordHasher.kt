package seg3102.carhms.application.services

/** Hachage des mots de passe (implémenté par l'infrastructure de sécurité, p. ex. BCrypt). */
interface PasswordHasher {
    fun hash(rawPassword: String): String
    fun matches(rawPassword: String, hash: String): Boolean
}
