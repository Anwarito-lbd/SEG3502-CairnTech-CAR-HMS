package seg3102.carhms.contracts.steps

import io.cucumber.java.fr.Alors
import org.junit.jupiter.api.Assertions.assertTrue

class CommonSteps(private val world: ContractWorld) {

    @Alors("un événement de domaine {string} est émis")
    fun eventEmitted(eventName: String) {
        val names = world.eventPublisher.events.map { it::class.simpleName }
        assertTrue(
            names.contains(eventName),
            "Événement attendu '$eventName' non trouvé. Événements émis : $names"
        )
    }
}
