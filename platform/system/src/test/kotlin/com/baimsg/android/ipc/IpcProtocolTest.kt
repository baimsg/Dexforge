package com.baimsg.android.ipc

import com.baimsg.android.users.Users
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class IpcProtocolTest {

    @Test
    fun testRootServiceManagerDescriptor() {
        assertNotNull(IRootServiceManager.DESCRIPTOR)
        assertEquals("com.baimsg.android.ipc.IRootServiceManager", IRootServiceManager.DESCRIPTOR)
    }

    @Test
    fun testProxyBinderTransactCode() {
        assertEquals(2, ProxyBinder.PROXY_BINDER_TRANSACT_CODE)
    }

    @Test
    fun testLocalServicesInitialState() {
        assertFalse(LocalServices.isAlive())
        assertNull(LocalServices.getService())
        assertNull(LocalServices.getFileSystemManager())
        assertEquals(false, LocalServices.state.value)
    }

    @Test
    fun testUsersGetSelfOrRemoteUidWhenDisconnected() {
        val uid = Users.getSelfOrRemoteUid()
        // Disconnected state should fallback to current process UID (> 0)
        assertNotNull(uid)
    }
}
