package com.mega.blackoutbuddy.data

import com.mega.blackoutbuddy.TestData
import org.junit.Assert.assertEquals
import org.junit.Test

class CsvTest {

    @Test
    fun quotedFieldsWithCommas() {
        val rows = Csv.parse("a,b,c\r\n1,\"x, y\",\"say \"\"hi\"\"\"\r\n2,,\n")
        assertEquals(2, rows.size)
        assertEquals("x, y", rows[0]["b"])
        assertEquals("say \"hi\"", rows[0]["c"])
        assertEquals("", rows[1]["b"])
    }

    @Test
    fun loadsSamplePack() {
        val ds = TestData.load()
        assertEquals(4, ds.zones.size)
        assertEquals(18, ds.households.size)
        assertEquals(12, ds.needs.size)
        assertEquals(9, ds.resources.size)
        assertEquals("8 Birch Lane, flat 1", ds.householdById["H-104"]!!.address)
        assertEquals("1 device, up to 500 W", ds.resourceById["R-03"]!!.capacity)
        assertEquals("", ds.resourceById["R-07"]!!.capacity)
        assertEquals(false, ds.zoneById["A"]!!.hasPower)
    }
}
