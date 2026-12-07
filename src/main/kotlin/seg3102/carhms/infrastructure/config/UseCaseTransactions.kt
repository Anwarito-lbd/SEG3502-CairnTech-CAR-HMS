package seg3102.carhms.infrastructure.config

import org.springframework.transaction.PlatformTransactionManager
import org.springframework.transaction.support.TransactionTemplate
import java.lang.reflect.InvocationHandler
import java.lang.reflect.InvocationTargetException
import java.lang.reflect.Proxy
import java.lang.reflect.UndeclaredThrowableException

/**
 * Enveloppe chaque commande applicative dans une transaction (TransactionTemplate) sans annoter
 * la couche application avec Spring : la couche application reste indépendante de l'infrastructure.
 */
object UseCaseTransactions {
    fun <T : Any> proxy(type: Class<T>, target: T, manager: PlatformTransactionManager): T {
        val template = TransactionTemplate(manager)
        val handler = InvocationHandler { _, method, args ->
            if (method.declaringClass == Any::class.java) {
                method.invoke(target, *(args ?: emptyArray()))
            } else {
                try {
                    template.execute<Any?> { method.invoke(target, *(args ?: emptyArray())) }
                } catch (error: Throwable) {
                    throw unwrap(error)
                }
            }
        }
        return type.cast(Proxy.newProxyInstance(type.classLoader, arrayOf(type), handler))
    }

    private fun unwrap(error: Throwable): Throwable {
        var current = error
        while (current is UndeclaredThrowableException || current is InvocationTargetException) {
            current = current.cause ?: return current
        }
        return current
    }
}
