package compose.project.tutorapp.domain.validation

object AuthValidator {
    const val ALLOWED_DOMAIN = "@s.ubaguio.edu"

    fun isValidStudentEmail(email: String?): Boolean {
        if (email.isNullOrBlank()) return false
        val trimmed = email.trim().lowercase()
        return trimmed.contains("@") && 
               trimmed.endsWith(ALLOWED_DOMAIN) && 
               trimmed.indexOf('@') > 0 &&
               trimmed.length > ALLOWED_DOMAIN.length
    }

    fun validateStudentEmail(email: String?) {
        require(isValidStudentEmail(email)) {
            "Access Denied ! Must use university of Baguio student email."
        }
    }
}
