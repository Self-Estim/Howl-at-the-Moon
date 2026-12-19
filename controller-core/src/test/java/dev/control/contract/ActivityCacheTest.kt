package dev.control.contract

import org.junit.Assert.*
import org.junit.Test

class ActivityCacheTest {
    private var now=0L
    private var id=0
    private val client=ControllerClient({now},{"id-${id++}"})
    private val page=CatalogPage("activities",listOf(CatalogItem("activity","Activity 1","Pattern")))
    private val status=ControlStatus(ChannelStatus(0,30,1),ChannelStatus(0,30,1),false,false,true,
        capabilities=listOf("adjust",Features.ACTIVITIES),display=DisplayStatus(DisplayMode.ALWAYS,true),
        activityCatalogRevision=7,catalogRevision=100)
    private fun reply(value:ControlStatus, revision:Long) {
        val request=client.poll()
        client.receive(ControlResponse(request.id,session=request.session,revision=revision,grant="grant",status=value))
    }
    @Test fun matchingStartupCacheNeedsNoListRefetchAndDoesNotAuthorizeBeforePhoneReply() {
        client.seedActivities(7,page)
        assertNull(client.adjust(0,1)); assertNull(client.status); assertFalse(client.namesVisible)
        reply(status,1)
        assertEquals("Pattern",client.catalogs["activities"]?.items?.single()?.name)
        assertNull(client.catalogOffset("activities"))
        reply(status.copy(catalogRevision=200),2)
        assertNull("Recent-file/privacy revision is independent",client.catalogOffset("activities"))
    }
    @Test fun changedActivityRevisionRequestsReplacement() {
        client.seedActivities(7,page); reply(status.copy(activityCatalogRevision=8),1)
        assertEquals(0,client.catalogOffset("activities"))
    }
    @Test fun cacheCannotOverridePhonePrivacyOrExpiredDisplayLease() {
        client.seedActivities(7,page); reply(status.copy(display=DisplayStatus(DisplayMode.DISCREET,true)),1)
        assertNull(client.catalogs["activities"]?.items?.single()?.name)
        reply(status,2); assertEquals("Pattern",client.catalogs["activities"]?.items?.single()?.name)
        now=ControlProtocol.DISPLAY_LEASE_MS; client.tick()
        assertFalse(client.namesVisible); assertNull(client.catalogs["activities"]?.items?.single()?.name)
    }
    @Test fun cachedAliasesFetchNamesOnlyWhenPhoneAllowsThem() {
        client.seedActivities(7,page.copy(items=page.items.map { it.copy(name=null) }))
        reply(status.copy(display=DisplayStatus(DisplayMode.DISCREET,true)),1)
        assertNull(client.catalogOffset("activities"))
        reply(status,2); assertEquals(0,client.catalogOffset("activities"))
        client.disconnect(); assertNull(client.status); assertTrue(client.catalogs.isEmpty())
    }
}
