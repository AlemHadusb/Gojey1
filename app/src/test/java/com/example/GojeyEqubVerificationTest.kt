package com.example

import android.content.Context
import android.provider.Settings
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.EqubRepository
import com.example.data.PaymentSaveResult
import com.example.data.WinnerSaveResult
import com.example.data.db.GojeyDatabase
import com.example.domain.AppLanguage
import com.example.domain.EqubCalculations
import com.example.domain.EqubFrequency
import com.example.domain.EtDate
import com.example.domain.EthiopianCalendar
import com.example.security.DefaultSystemGuard
import com.example.security.DeviceIntegrityResult
import com.example.security.PinCrypto
import com.example.security.SystemGuard
import com.example.ui.localizedResources
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class GojeyEqubVerificationTest {

    private lateinit var context: Context
    private lateinit var db: GojeyDatabase

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, GojeyDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun teardown() {
        db.close()
    }

    @Test
    fun `ethiopian calendar converts gregorian and leap years accurately`() {
        val meskerem1_2019 = EthiopianCalendar.jdnToEthiopian(
            EthiopianCalendar.gregorianToJdn(2026, 9, 11)
        )
        assertEquals(EtDate(2019, 1, 1), meskerem1_2019)
        assertEquals("1/01/2019 ዓ/ም", meskerem1_2019.formatNumeric())

        // 2019 E.C. is a leap year (Pagume 6)
        assertTrue(EthiopianCalendar.isValid(2019, 13, 6))
        assertFalse(EthiopianCalendar.isValid(2018, 13, 6))
    }

    @Test
    fun `cumulative daily debt calculates 3 days from 7_04_2019 to 9_04_2019`() = runBlocking {
        val repo = EqubRepository(context, db)
        val start = EtDate(2019, 4, 7)
        val today = EtDate(2019, 4, 9)

        val gid = repo.saveGroup(
            name = "Daily 500",
            amountPerShare = 500.0,
            frequency = EqubFrequency.DAILY.name,
            totalRounds = 30,
            startEtDate = start,
            notes = ""
        )
        val mid = repo.registerMemberWithTickets(
            groupId = gid,
            fullName = "Selamawit",
            phoneNumber = "0914001122",
            shareCount = 1,
            regEtDate = start,
            address = "",
            guarantorName = "",
            guarantorPhone = "",
            notes = ""
        )

        val group = db.groupDao().getById(gid)!!
        val member = db.memberDao().getById(mid)!!
        val tickets = db.ticketDao().getByGroupOnce(gid)
        assertEquals(1, tickets.size)

        val beforePay = EqubCalculations.calculateTicketStatus(
            ticket = tickets.first(),
            member = member,
            group = group,
            paymentsForTicket = emptyList(),
            currentEtDate = today
        )
        assertEquals(3, beforePay.unpaidPeriods)
        assertEquals(1500.0, beforePay.owedAmount, 0.01)

        // Pay 1 day (500 ETB) -> debt drops to 2 days (1000 ETB)
        val payRes = repo.recordPayment(gid, mid, tickets.first().id, 500.0, "CASH", AppLanguage.TIGRINYA, today)
        assertTrue(payRes is PaymentSaveResult.Success)
        val success = payRes as PaymentSaveResult.Success
        assertEquals(1000.0, success.remainingDebt, 0.01)
        assertEquals(2, success.remainingUnpaidPeriods)
    }

    @Test
    fun `default PIN 4400 is salted hashed and requires change to non-4400`() = runBlocking {
        val repo = EqubRepository(context, db)
        val (cfg, integrity) = repo.initializeAndVerifySecurity()
        assertTrue(integrity.isTrusted)
        assertTrue(cfg.isDefaultPin)
        assertFalse(cfg.pinHash == PinCrypto.DEFAULT_PIN)
        assertTrue(repo.verifyPin("4400"))

        assertFalse(repo.updatePin("4400"))
        assertTrue(repo.updatePin("1928"))
        val updated = db.securityConfigDao().getConfigOnce()!!
        assertFalse(updated.isDefaultPin)
        assertTrue(repo.verifyPin("1928"))
    }

    @Test
    fun `auto time off blocks and device mismatch blocks`() {
        Settings.Global.putInt(context.contentResolver, Settings.Global.AUTO_TIME, 0)
        Settings.Global.putInt(context.contentResolver, Settings.Global.AUTO_TIME_ZONE, 1)
        assertFalse(DefaultSystemGuard.isAutoTimeEnabled(context))

        Settings.Global.putInt(context.contentResolver, Settings.Global.AUTO_TIME, 1)
        assertTrue(DefaultSystemGuard.isAutoTimeEnabled(context))

        val mismatch = DefaultSystemGuard.verifyDeviceAndIntegrity(
            context = context,
            boundDeviceId = "DIFFERENT_PHONE_ID_999",
            storedBindToken = "OLD_TOKEN"
        )
        assertFalse(mismatch.isTrusted)
        assertEquals("DEVICE_MISMATCH", mismatch.reason)
    }

    @Test
    fun `winner selection is locked until 100 percent of 30 tickets are paid`() = runBlocking {
        val alwaysTrustedGuard = object : SystemGuard {
            override fun isAutoTimeEnabled(context: Context) = true
            override fun verifyDeviceAndIntegrity(context: Context, boundDeviceId: String, storedBindToken: String) =
                DeviceIntegrityResult(true, "TEST_ID", "TEST_TOKEN")
        }
        val repo = EqubRepository(context, db, alwaysTrustedGuard)
        val today = EtDate(2019, 4, 9)
        val gid = repo.saveGroup(
            name = "30 Ticket Equb",
            amountPerShare = 1000.0,
            frequency = "DAILY",
            totalRounds = 30,
            startEtDate = today,
            notes = ""
        )

        // Register 10 members x 3 shares = 30 unique tickets
        for (i in 1..10) {
            repo.registerMemberWithTickets(
                groupId = gid,
                fullName = "Member $i",
                phoneNumber = "09140000$i",
                shareCount = 3,
                regEtDate = today,
                address = "",
                guarantorName = "",
                guarantorPhone = "",
                notes = ""
            )
        }
        val tickets = db.ticketDao().getByGroupOnce(gid)
        assertEquals(30, tickets.size)
        assertEquals(30, tickets.map { it.ticketNumber }.toSet().size)

        // Pay 29 out of 30 tickets
        for (idx in 0 until 29) {
            val t = tickets[idx]
            val res = repo.recordPayment(gid, t.memberId, t.id, 1000.0, "CASH", AppLanguage.TIGRINYA, today)
            assertTrue(res is PaymentSaveResult.Success)
        }

        // Attempt winner selection at 29/30 -> MUST BE LOCKED
        val lockedRes = repo.selectWinner(gid, null, AppLanguage.TIGRINYA, today)
        assertTrue(lockedRes is WinnerSaveResult.RoundLocked)
        assertEquals(29, (lockedRes as WinnerSaveResult.RoundLocked).collected)
        assertEquals(30, lockedRes.total)

        // Duplicate payment on ticket 0 within 60s -> blocked
        val dupRes = repo.recordPayment(gid, tickets[0].memberId, tickets[0].id, 1000.0, "CASH", AppLanguage.TIGRINYA, today)
        assertTrue(dupRes is PaymentSaveResult.DuplicateDetected)

        // Pay the 30th ticket -> now 30/30 collected -> winner unlocks!
        val lastT = tickets[29]
        assertTrue(repo.recordPayment(gid, lastT.memberId, lastT.id, 1000.0, "BANK", AppLanguage.TIGRINYA, today) is PaymentSaveResult.Success)

        val winRes = repo.selectWinner(gid, manualTicketId = tickets[5].id, AppLanguage.TIGRINYA, today)
        assertTrue(winRes is WinnerSaveResult.Success)
        assertEquals(30_000.0, (winRes as WinnerSaveResult.Success).winner.payoutAmount, 0.01)
    }

    @Test
    fun `backup and restore roundtrip preserves data and validates checksum`() = runBlocking {
        val repo = EqubRepository(context, db)
        val today = EtDate(2019, 4, 9)
        val gid = repo.saveGroup(
            name = "Backup Test Group",
            amountPerShare = 200.0,
            frequency = "DAILY",
            totalRounds = 10,
            startEtDate = today,
            notes = ""
        )
        repo.registerMemberWithTickets(gid, "Dawit", "0911223344", 2, today, "", "", "", "")

        val json = repo.buildBackupJsonString()
        db.ticketDao().deleteAll()
        db.memberDao().deleteAll()
        db.groupDao().deleteAll()
        assertEquals(0, db.groupDao().getAllOnce().size)

        assertTrue(repo.restoreBackupJsonString(json))
        assertEquals(1, db.groupDao().getAllOnce().size)
        assertEquals(2, db.ticketDao().getAllOnce().size)

        // Tampered backup rejected
        assertFalse(repo.restoreBackupJsonString(json.replace("Backup Test Group", "Hacked Group")))
    }

    @Test
    fun `trilingual strings resolve correctly and tigrinya uses tsade with circle`() {
        val ti = context.localizedResources(AppLanguage.TIGRINYA)
        val am = context.localizedResources(AppLanguage.AMHARIC)
        val en = context.localizedResources(AppLanguage.ENGLISH)

        assertEquals("ቀንዲ ገፅ", ti.getString(R.string.nav_dashboard))
        assertEquals("ዋና ገፅ", am.getString(R.string.nav_dashboard))
        assertEquals("Home", en.getString(R.string.nav_dashboard))
    }
}
