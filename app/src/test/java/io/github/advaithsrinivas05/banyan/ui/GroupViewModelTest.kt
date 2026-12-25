package io.github.advaithsrinivas05.banyan.ui

import androidx.lifecycle.viewModelScope
import io.github.advaithsrinivas05.banyan.data.db.Person
import io.github.advaithsrinivas05.banyan.data.db.PersonDetails
import io.github.advaithsrinivas05.banyan.data.db.PersonTag
import io.github.advaithsrinivas05.banyan.data.db.Tag
import io.github.advaithsrinivas05.banyan.data.repo.GroupRepository
import io.github.advaithsrinivas05.banyan.data.repo.KeepInTouchRepository
import io.github.advaithsrinivas05.banyan.data.repo.PersonRepository
import io.github.advaithsrinivas05.banyan.testDb
import io.github.advaithsrinivas05.banyan.ui.groups.GroupPage
import io.github.advaithsrinivas05.banyan.ui.groups.GroupViewModel
import io.github.advaithsrinivas05.banyan.ui.nav.GroupRoute
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.job
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class GroupViewModelTest {
    private val db = testDb()
    private val people = PersonRepository(db.personDao())
    private val groups = GroupRepository(db)

    @Before fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After fun close() {
        Dispatchers.resetMain()
        db.close()
    }

    @Test
    fun aSubGroupOpenedByItselfIsATabOfItsGroup() = runBlocking {
        val trek = Tag("trek", "Trek", 1)
        val guides = Tag("guides", "Guides", 2, parentTagId = "trek")
        groups.save(trek)
        groups.save(guides)
        val asha = Person(firstName = "Asha")
        people.save(PersonDetails(asha, tags = listOf(PersonTag(asha.id, "guides"))))

        val vm = GroupViewModel(GroupRoute("guides"), people, groups, KeepInTouchRepository(db))
        val job = vm.state.launchIn(vm.viewModelScope)
        suspend fun page(check: (GroupPage) -> Boolean) = withTimeout(5_000) {
            (vm.state.first { it is GroupViewModel.Loaded && check(it.page) } as GroupViewModel.Loaded).page
        }
        val open = page { true }
        assertEquals("trek" to "guides", open.group.id to open.selected?.id)

        val new = vm.newSub("Cooks", 3)
        assertEquals("trek", page { p -> p.subs.any { it.id == new } }.subs.single { it.id == new }.parentTagId)

        vm.delete(guides, keepSubGroups = false)
        val left = page { p -> p.subs.none { it.id == "guides" } }
        assertEquals("Still in the group", listOf(asha.id), left.members.map { it.person.id })
        assertEquals(null, left.selected)
        job.cancelAndJoin()
        vm.viewModelScope.coroutineContext.job.cancelAndJoin()
    }
}
