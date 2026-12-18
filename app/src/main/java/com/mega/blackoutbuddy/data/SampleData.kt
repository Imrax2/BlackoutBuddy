package com.mega.blackoutbuddy.data

/** Builds a [Dataset] from the four CSV files. [read] returns a file's text by name. */
object SampleData {

    fun load(read: (String) -> String): Dataset = Dataset(
        zones = Csv.parse(read("zones.csv")).map {
            Zone(
                zone = it.v("zone"),
                streets = it.v("streets"),
                power = it.v("power"),
                offSince = it.v("off_since"),
                expectedBack = it.v("expected_back"),
            )
        },
        households = Csv.parse(read("households.csv")).map {
            Household(
                householdId = it.v("household_id"),
                name = it.v("name"),
                kind = it.v("kind"),
                address = it.v("address"),
                zone = it.v("zone"),
                people = it.v("people"),
                phone = it.v("phone"),
                registeredAt = it.v("registered_at"),
            )
        },
        needs = Csv.parse(read("needs.csv")).map {
            Need(
                needId = it.v("need_id"),
                householdId = it.v("household_id"),
                needType = it.v("need_type"),
                lifeCritical = it.v("life_critical").equals("yes", ignoreCase = true),
                details = it.v("details"),
                activeWhen = it.v("active_when"),
                reportedAt = it.v("reported_at"),
            )
        },
        resources = Csv.parse(read("resources.csv")).map {
            Resource(
                resourceId = it.v("resource_id"),
                householdId = it.v("household_id"),
                resourceType = it.v("resource_type"),
                powerSource = it.v("power_source"),
                capacity = it.v("capacity"),
                availableUntil = it.v("available_until"),
                confirmed = it.v("confirmed").equals("yes", ignoreCase = true),
                confirmedBy = it.v("confirmed_by"),
                confirmedAt = it.v("confirmed_at"),
                notes = it.v("notes"),
            )
        },
    )

    private fun Map<String, String>.v(key: String) = this[key].orEmpty()
}
