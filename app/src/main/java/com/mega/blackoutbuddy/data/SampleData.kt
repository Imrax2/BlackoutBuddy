package com.mega.blackoutbuddy.data

/** Builds a [Dataset] from the four CSV files. [read] returns a file's text by name. */
object SampleData {

    fun load(read: (String) -> String): Dataset = Dataset(
        zones = Csv.parse(read("zones.csv")).map {
            Zone(
                zone = it.v(ZoneCols.ZONE),
                streets = it.v(ZoneCols.STREETS),
                power = it.v(ZoneCols.POWER),
                offSince = it.v(ZoneCols.OFF_SINCE),
                expectedBack = it.v(ZoneCols.EXPECTED_BACK),
            )
        },
        households = Csv.parse(read("households.csv")).map {
            Household(
                householdId = it.v(HouseholdCols.HOUSEHOLD_ID),
                name = it.v(HouseholdCols.NAME),
                kind = it.v(HouseholdCols.KIND),
                address = it.v(HouseholdCols.ADDRESS),
                zone = it.v(HouseholdCols.ZONE),
                people = it.v(HouseholdCols.PEOPLE),
                phone = it.v(HouseholdCols.PHONE),
                registeredAt = it.v(HouseholdCols.REGISTERED_AT),
            )
        },
        needs = Csv.parse(read("needs.csv")).map {
            Need(
                needId = it.v(NeedCols.NEED_ID),
                householdId = it.v(NeedCols.HOUSEHOLD_ID),
                needType = it.v(NeedCols.NEED_TYPE),
                lifeCritical = it.v(NeedCols.LIFE_CRITICAL).equals("yes", ignoreCase = true),
                details = it.v(NeedCols.DETAILS),
                activeWhen = it.v(NeedCols.ACTIVE_WHEN),
                reportedAt = it.v(NeedCols.REPORTED_AT),
            )
        },
        resources = Csv.parse(read("resources.csv")).map {
            Resource(
                resourceId = it.v(ResourceCols.RESOURCE_ID),
                householdId = it.v(ResourceCols.HOUSEHOLD_ID),
                resourceType = it.v(ResourceCols.RESOURCE_TYPE),
                powerSource = it.v(ResourceCols.POWER_SOURCE),
                capacity = it.v(ResourceCols.CAPACITY),
                availableUntil = it.v(ResourceCols.AVAILABLE_UNTIL),
                confirmed = it.v(ResourceCols.CONFIRMED).equals("yes", ignoreCase = true),
                confirmedBy = it.v(ResourceCols.CONFIRMED_BY),
                confirmedAt = it.v(ResourceCols.CONFIRMED_AT),
                notes = it.v(ResourceCols.NOTES),
            )
        },
    )

    private fun Map<String, String>.v(key: String) = this[key].orEmpty()
}
