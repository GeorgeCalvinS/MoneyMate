package com.example.moneymate.model

import com.example.moneymate.util.Money
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.Date
import kotlin.random.Random

class SplitCalculatorTest {

    private val me = BillPerson(BillPerson.OWNER_ID, "Budi")
    private val ana = BillPerson("ana", "Ana")
    private val ben = BillPerson("ben", "Ben")
    private val bill = SplitBill(shop = "Warung", date = Date(0), people = listOf(me, ana, ben))

    private fun SplitBill.shares() = people.map { it.share }

    @Test
    fun equalSplitGivesTheLeftoverRupiahAway() {
        assertEquals(listOf(3_334L, 3_333L, 3_333L), bill.copy(total = 10_000).calculated().shares())
    }

    @Test
    fun itemsShareServiceAndTaxByWhatWasOrdered() {
        val result = bill.copy(
            method = SplitMethod.ITEMS,
            items = listOf(
                BillItem("Nasi goreng", 25_000, portions = mapOf(me.id to 1)),
                BillItem("Ayam bakar", 28_000, portions = mapOf(ana.id to 1)),
                BillItem("Mie ayam", 22_000, portions = mapOf(ben.id to 1)),
                BillItem("Kentang", 15_000, portions = mapOf(me.id to 1, ana.id to 1, ben.id to 1))
            ),
            isServiceAuto = true,
            isTaxAuto = true
        ).calculated()

        assertEquals(4_500L, result.service)
        assertEquals(9_450L, result.tax)
        assertEquals(103_950L, result.total)
        assertEquals(listOf(34_650L, 38_115L, 31_185L), result.shares())
        assertNull(result.problem())
    }

    @Test
    fun portionsDecideHowOneMenuIsShared() {
        val result = bill.copy(
            method = SplitMethod.ITEMS,
            items = listOf(BillItem("Sate", 20_000, 3, mapOf(me.id to 2, ana.id to 1)))
        ).calculated()

        assertEquals(listOf(40_000L, 20_000L, 0L), result.shares())
    }

    @Test
    fun severalSharedMenusAreNotRoundedOneByOne() {
        val everyone = mapOf(me.id to 1, ana.id to 1, ben.id to 1)
        val items = List(3) { BillItem("Menu $it", 10_000, portions = everyone) }

        val result = bill.copy(method = SplitMethod.ITEMS, items = items).calculated()

        assertEquals(listOf(10_000L, 10_000L, 10_000L), result.shares())
    }

    @Test
    fun discountIsTakenOffBeforeServiceAndTax() {
        val result = bill.copy(
            method = SplitMethod.ITEMS,
            items = listOf(
                BillItem("A", 75_000, portions = mapOf(me.id to 1)),
                BillItem("B", 25_000, portions = mapOf(ana.id to 1))
            ),
            discount = 20_000,
            tax = 8_000
        ).calculated()

        assertEquals(88_000L, result.total)
        assertEquals(listOf(66_000L, 22_000L, 0L), result.shares())
    }

    @Test
    fun customSharesMakeTheTotal() {
        val people = listOf(me.copy(share = 5_000), ana.copy(share = 7_500), ben)

        assertEquals(12_500L, bill.copy(method = SplitMethod.CUSTOM, people = people).calculated().total)
    }

    @Test
    fun sharesAlwaysAddUpToTheTotal() {
        val random = Random(7)
        repeat(500) {
            val people = List(random.nextInt(1, 9)) { BillPerson("p$it", "P$it") }
            val items = List(random.nextInt(1, 12)) {
                val eaters = people.shuffled(random).take(random.nextInt(1, people.size + 1))
                BillItem(
                    name = "Menu",
                    price = random.nextLong(1, 100_000_000),
                    quantity = random.nextInt(1, 20),
                    portions = eaters.associate { it.id to random.nextInt(1, 7) }
                )
            }
            val result = bill.copy(
                method = SplitMethod.ITEMS,
                people = people,
                items = items,
                discount = random.nextLong(0, items.sumOf { it.total }),
                isServiceAuto = random.nextBoolean(),
                isTaxAuto = random.nextBoolean()
            ).calculated()

            assertEquals(result.total, result.shares().sum())
        }
    }

    @Test
    fun findsWhatIsStillMissing() {
        val valid = bill.copy(total = 10_000)
        val withItems = bill.copy(
            method = SplitMethod.ITEMS,
            items = listOf(BillItem("A", 10_000, portions = mapOf(me.id to 1)))
        )

        assertNull(valid.problem())
        assertEquals(BillProblem.NO_NAME, valid.copy(shop = " ").problem())
        assertEquals(BillProblem.TOO_FEW_PEOPLE, valid.copy(people = listOf(me)).problem())
        assertEquals(BillProblem.NO_TOTAL, valid.copy(total = 0).problem())
        assertEquals(BillProblem.TOTAL_TOO_BIG, valid.copy(total = Money.MAX + 1).problem())
        assertEquals(BillProblem.NO_ITEMS, withItems.copy(items = emptyList()).problem())
        assertEquals(
            BillProblem.ITEM_WITHOUT_PERSON,
            withItems.copy(items = listOf(BillItem("A", 10_000))).problem()
        )
        assertEquals(BillProblem.DISCOUNT_TOO_BIG, withItems.copy(discount = 10_001).problem())
    }

    @Test
    fun removingAPersonAlsoRemovesTheirPortionsAndPayment() {
        val result = bill.copy(
            payerId = ana.id,
            items = listOf(BillItem("A", 10_000, portions = mapOf(me.id to 1, ana.id to 1)))
        ).withoutPerson(ana.id)

        assertEquals(listOf(me, ben), result.people)
        assertEquals(BillPerson.OWNER_ID, result.payerId)
        assertEquals(mapOf(me.id to 1), result.items.single().portions)
    }
}
