package com.splitsafe.api

class GroupController(private val groups: GroupRepository, private val countries: CountryRepository, private val access: AccessRules) {

    fun rename(id: Long, name: String, caller: Caller): Group {
        val group = groups.findById(id).orElseThrow() // BUG
        return groups.save(group.copy(name = name))
    }

    fun members(id: Long, caller: Caller): List<User> {
        val group = groups.findById(id).orElseThrow()
        access.requireMember(group.id, caller)
        return group.members
    }

    // Countries are public for everyone
    fun country(id: Long): Country = countries.findById(id).orElseThrow()
}
