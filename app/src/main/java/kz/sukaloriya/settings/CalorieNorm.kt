package kz.sukaloriya.settings

import kotlin.math.roundToInt

/** Миффлин–Сан Жеор формуласы: салмақты сақтауға керек күндік калория. */
object CalorieNorm {

    /** Керекті мәліметтің бірі жоқ болса, null қайтарады. */
    fun daily(profile: UserProfile, weightKg: Double?): Int? {
        val sex = profile.sex ?: return null
        val age = profile.age ?: return null
        val height = profile.heightCm ?: return null
        val weight = weightKg ?: return null

        val sexPart = when (sex) {
            Sex.MALE -> 5
            Sex.FEMALE -> -161
        }
        // Толық тыныштықта жұмсалатын калория.
        val resting = 10 * weight + 6.25 * height - 5 * age + sexPart
        // Дәлдігі шамамен алынған, сондықтан ондыққа дейін дөңгелектейміз.
        return (resting * profile.activity.factor / 10).roundToInt() * 10
    }
}
