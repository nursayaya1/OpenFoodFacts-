package kz.sukaloriya.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CalorieNormTest {
    private val profile = UserProfile(sex = Sex.FEMALE, age = 20, heightCm = 165)

    @Test
    fun `norm follows the formula and activity`() {
        // 10*60 + 6.25*165 - 5*20 - 161 = 1370.25
        assertEquals(1640, CalorieNorm.daily(profile, 60.0))
        assertEquals(2120, CalorieNorm.daily(profile.copy(activity = Activity.MEDIUM), 60.0))
        // Ер адамда 166 ккал артық: 1536.25 * 1.2
        assertEquals(1840, CalorieNorm.daily(profile.copy(sex = Sex.MALE), 60.0))
    }

    @Test
    fun `norm needs all the data`() {
        assertNull(CalorieNorm.daily(profile, null))
        assertNull(CalorieNorm.daily(profile.copy(sex = null), 60.0))
        assertNull(CalorieNorm.daily(profile.copy(age = null), 60.0))
        assertNull(CalorieNorm.daily(profile.copy(heightCm = null), 60.0))
    }
}
