package io.github.advaithsrinivas05.banyan.ui.people

import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.advaithsrinivas05.banyan.data.db.FAMILY_TAG_ID
import io.github.advaithsrinivas05.banyan.data.repo.ConnectionSaver
import io.github.advaithsrinivas05.banyan.data.repo.PhoneSync
import io.github.advaithsrinivas05.banyan.domain.Link
import io.github.advaithsrinivas05.banyan.domain.RelationChoice
import io.github.advaithsrinivas05.banyan.domain.Sex
import javax.inject.Inject

/** Adds a phone contact as a relative. */
@HiltViewModel
class PhoneContactsViewModel
@Inject
constructor(private val sync: PhoneSync, private val connections: ConnectionSaver) : ViewModel() {
    /** Adds contact [key] as a new linked person who is [choice] of [to]. Returns their id, or null if the contact is gone. */
    suspend fun addAsRelative(key: String, to: String, choice: RelationChoice, sex: Sex?, also: List<Link>): String? {
        val id = sync.importContact(key, FAMILY_TAG_ID.takeIf { choice.type.isFamily }, sex) ?: return null
        connections.linkNew(id, to, choice, also)
        return id
    }
}
