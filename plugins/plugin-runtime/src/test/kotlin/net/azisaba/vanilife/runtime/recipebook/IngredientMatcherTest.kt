package net.azisaba.vanilife.runtime.recipebook

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class IngredientMatcherTest {
    private fun exactly(name: String): (String) -> Boolean = { it == name }

    @Test
    fun satisfiedWhenEveryIngredientIsPresent() {
        val requirements = listOf(exactly("rice"), exactly("eel"))
        assertTrue(IngredientMatcher.canSatisfy(requirements, listOf("eel" to 1, "rice" to 3)))
    }

    @Test
    fun notSatisfiedWhenAnIngredientIsMissing() {
        val requirements = listOf(exactly("rice"), exactly("eel"))
        assertFalse(IngredientMatcher.canSatisfy(requirements, listOf("rice" to 5, "stick" to 64)))
    }

    @Test
    fun notSatisfiedWhenTheSameItemIsNeededMoreTimesThanHeld() {
        val requirements = List(4) { exactly("frozen_coal") }
        assertFalse(IngredientMatcher.canSatisfy(requirements, listOf("frozen_coal" to 3)))
        assertTrue(IngredientMatcher.canSatisfy(requirements, listOf("frozen_coal" to 2, "frozen_coal" to 2)))
    }

    @Test
    fun flexibleRequirementDoesNotStealTheOnlyItemOfAStrictOne() {
        val anyFish: (String) -> Boolean = { it == "eel" || it == "tuna" }
        val requirements = listOf(anyFish, exactly("eel"))
        assertTrue(IngredientMatcher.canSatisfy(requirements, listOf("eel" to 1, "tuna" to 1)))
    }

    @Test
    fun emptyStacksAreIgnored() {
        assertFalse(IngredientMatcher.canSatisfy(listOf(exactly("rice")), listOf("rice" to 0)))
    }

    @Test
    fun manyIdenticalRequirementsFailQuickly() {
        val requirements = List(9) { exactly("frozen_diamond") }
        val pool = List(36) { "frozen_diamond" to if (it == 0) 8 else 0 } + List(36) { "stick" to 64 }
        assertFalse(IngredientMatcher.canSatisfy(requirements, pool))
    }
}
