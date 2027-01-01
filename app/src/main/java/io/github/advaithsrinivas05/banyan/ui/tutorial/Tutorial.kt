package io.github.advaithsrinivas05.banyan.ui.tutorial

import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation3.runtime.NavKey
import io.github.advaithsrinivas05.banyan.ui.groups.MapIcon
import io.github.advaithsrinivas05.banyan.ui.groups.SubGroupIcon
import io.github.advaithsrinivas05.banyan.ui.nav.GroupsRoute
import io.github.advaithsrinivas05.banyan.ui.nav.PeopleRoute
import io.github.advaithsrinivas05.banyan.ui.nav.TreeRoute
import io.github.advaithsrinivas05.banyan.ui.people.NewPersonIcon
import io.github.advaithsrinivas05.banyan.ui.settings.HelpScene

/** One thing to know about a page, under a moving [scene] or, where none fits, an [icon]. */
internal class TutorialStep private constructor(val text: String, val scene: HelpScene?, val icon: ImageVector?) {
    constructor(scene: HelpScene, text: String = scene.caption) : this(text, scene, null)
    constructor(icon: ImageVector, text: String) : this(text, null, icon)
}

/** What a page shows the first time it's opened. The names are saved as seen, so renaming one shows it again. */
enum class Tutorial(val title: String, internal val steps: List<TutorialStep>) {
    TREE("Your tree", listOf(TutorialStep(HelpScene.TAP), TutorialStep(HelpScene.LINK), TutorialStep(HelpScene.ZOOM))),
    GROUPS(
        "Groups",
        listOf(
            TutorialStep(SubGroupIcon, "Make a group for school, work or anyone you like. Tap one to see who's in it."),
            TutorialStep(MapIcon, "Switch to Map to see groups as circles. People in two groups sit where the circles overlap.")
        )
    ),
    PEOPLE(
        "People",
        listOf(
            TutorialStep(NewPersonIcon, "Everyone you've added is here. Tap someone to open their page."),
            TutorialStep(HelpScene.PEOPLE)
        )
    )
}

/** The tutorial for the page at [route]; null for the pages that explain themselves. */
internal fun tutorialFor(route: NavKey): Tutorial? = when (route) {
    is TreeRoute -> Tutorial.TREE
    is GroupsRoute -> Tutorial.GROUPS
    is PeopleRoute -> Tutorial.PEOPLE
    else -> null
}
