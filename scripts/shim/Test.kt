// Sustituto mínimo de kotlin.test.Test para correr las pruebas sin JUnit.
package kotlin.test

@Target(AnnotationTarget.FUNCTION)
@Retention(AnnotationRetention.RUNTIME)
annotation class Test
