package com.example.moneymate.model

import com.example.moneymate.data.CategoryRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CategoryTest {

    @Test
    fun eachProfileHasItsOwnList() {
        val student = DefaultCategories.forProfile(ProfileType.STUDENT)
        val general = DefaultCategories.forProfile(ProfileType.GENERAL)

        assertTrue(student.any { it.name == "Kos" })
        assertTrue(general.any { it.name == "Tagihan" })
        assertNotEquals(student, general)
        listOf(student, general).forEach { list ->
            assertTrue(list.any { it.kind == TransactionType.INCOME })
            assertTrue(list.any { it.kind == TransactionType.EXPENSE })
        }
    }

    @Test
    fun defaultIdsAreUnique() {
        val all = ProfileType.entries.flatMap(DefaultCategories::forProfile)

        assertEquals(all.size, all.map { it.id }.toSet().size)
    }

    @Test
    fun oldTransactionsKeepTheirCategoryName() {
        val fromAdmin = Category(
            "x", "Jajan", "🍩", TransactionType.EXPENSE, ProfileType.STUDENT
        )

        assertEquals("Jajan", listOf(fromAdmin).resolve("x").name)
        assertEquals("Makan", listOf(fromAdmin).resolve("mahasiswa_makan").name)
        assertEquals("Lainnya", listOf(fromAdmin).resolve("sudah_dihapus").name)
    }

    @Test
    fun categoryWithoutNameOrKindIsSkipped() {
        val data = mapOf("name" to "Jajan", "kind" to "expense", "profileType" to "mahasiswa")

        assertEquals("Jajan", CategoryRepository.parse("x", data)?.name)
        assertNull(CategoryRepository.parse("x", data - "name"))
        assertNull(CategoryRepository.parse("x", data - "kind"))
        assertNull(CategoryRepository.parse("x", data + ("kind" to "settlement")))
    }

    private fun expense(id: String, name: String, icon: String = "🍩") =
        Category(id, name, icon, TransactionType.EXPENSE, ProfileType.STUDENT, order = 3)

    @Test
    fun savedCategoryReadsBackTheSame() {
        val category = expense("x", "Jajan")

        assertEquals(category, CategoryRepository.parse("x", CategoryRepository.toMap(category)))
    }

    @Test
    fun wrongCategoriesAreRefused() {
        val list = listOf(expense("a", "Jajan"), expense("b", "Kopi"))

        assertNull(list.problemWith(expense("", "Bensin", "⛽")))
        assertNull(list.problemWith(expense("a", "jajan", "👨‍🍳")))
        assertNull(list.problemWith(expense("", "Jajan").copy(kind = TransactionType.INCOME)))
        assertEquals(CategoryProblem.NO_NAME, list.problemWith(expense("", " ")))
        assertEquals(CategoryProblem.NAME_USED, list.problemWith(expense("b", "JAJAN")))
        assertEquals(CategoryProblem.BAD_ICON, list.problemWith(expense("", "Bensin", "")))
        assertEquals(CategoryProblem.BAD_ICON, list.problemWith(expense("", "Bensin", "ab")))
    }

    @Test
    fun lastCategoryOfAKindStays() {
        val food = expense("a", "Jajan")
        val salary = expense("b", "Gaji").copy(kind = TransactionType.INCOME)

        assertEquals(false, listOf(food, salary).canDelete(food))
        assertTrue(listOf(food, salary, expense("c", "Kopi")).canDelete(food))
    }
}
