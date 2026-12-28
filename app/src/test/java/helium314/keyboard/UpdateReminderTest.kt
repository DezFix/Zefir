// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard

import helium314.keyboard.settings.UpdateReminder
import java.util.concurrent.TimeUnit
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class UpdateReminderTest {
    private fun days(count: Long) = TimeUnit.DAYS.toMillis(count)

    @Test fun remindsOncePerMonth() {
        assertFalse(UpdateReminder.isDue(days(100), 0, days(129)))
        assertTrue(UpdateReminder.isDue(days(100), 0, days(131)))
        assertFalse(UpdateReminder.isDue(days(100), days(131), days(140)))
        assertTrue(UpdateReminder.isDue(days(100), days(131), days(162)))
        // the new version was installed after the check
        assertFalse(UpdateReminder.isDue(days(160), days(131), days(162)))
    }
}
