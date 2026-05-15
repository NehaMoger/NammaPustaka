package com.nammapustaka.utils

import com.nammapustaka.R

data class Badge(val name: String, val description: String, val icon: Int)

object BadgeUtils {
    private val allBadges = listOf(
        Badge("Beginner Reader", "Earned 20 points", R.drawable.ic_badge),
        Badge("Book Worm", "Earned 100 points", R.drawable.ic_borrow),
        Badge("Top Reader", "Earned 250 points", R.drawable.ic_trophy)
    )

    fun getBadgeByName(name: String): Badge? {
        return allBadges.find { it.name == name }
    }

    fun getBadges(points: Int): List<Badge> {
        val badges = mutableListOf<Badge>()
        if (points >= 20) badges.add(allBadges[0])
        if (points >= 100) badges.add(allBadges[1])
        if (points >= 250) badges.add(allBadges[2])
        return badges
    }
}
