package io.github.advaithsrinivas05.banyan.ui.people

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.advaithsrinivas05.banyan.data.db.FAMILY_TAG_ID
import io.github.advaithsrinivas05.banyan.data.repo.ConnectionSaver
import io.github.advaithsrinivas05.banyan.data.repo.PhoneSync
import io.github.advaithsrinivas05.banyan.domain.Link
import io.github.advaithsrinivas05.banyan.domain.RelationChoice
import io.github.advaithsrinivas05.banyan.domain.Sex
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

/** Phone contacts nobody in Banyan is linked to yet, for the add-connection sheet, and adding one as a relative. */
@HiltViewModel
class PhoneContactsViewModel
@Inject
constructor(private val sync: PhoneSync, private val connections: ConnectionSaver) : ViewModel() {
    val unlinked = combine(sync.phoneContacts, sync.contactLinks) { all, links ->
        val keys = links.map { it.lookupKey }.toSet()
        all.filter { it.key !in keys }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Adds contact [key] as a new linked person who is [choice] of [to]. Returns their id, or null if the contact is gone. */
    suspend fun addAsRelative(key: String, to: String, choice: RelationChoice, sex: Sex?, also: List<Link>): String? {
        val id = sync.importContact(key, FAMILY_TAG_ID.takeIf { choice.type.isFamily }, sex) ?: return null
        connections.linkNew(id, to, choice, also)
        return id
    }
}
