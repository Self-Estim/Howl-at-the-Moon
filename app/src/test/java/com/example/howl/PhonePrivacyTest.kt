package com.example.howl
import org.junit.Assert.*
import org.junit.Test
class PhonePrivacyTest {
    @Test fun discreetIsHiddenUntilRevealAndBackgroundClearsReveal() {
        val policy = PhoneNamePolicy()
        assertFalse(policy.visible(PhonePrivacyMode.DISCREET))
        policy.reveal(); assertTrue(policy.visible(PhonePrivacyMode.DISCREET))
        policy.hide(); assertFalse(policy.visible(PhonePrivacyMode.DISCREET))
        assertFalse(PhoneNamePolicy().visible(PhonePrivacyMode.DISCREET))
    }
    @Test fun permanentVisibilitySurvivesBackgroundAndTemporaryDoesNotChangeSavedMode() {
        val policy = PhoneNamePolicy()
        policy.reveal(); policy.hide()
        assertTrue(policy.visible(PhonePrivacyMode.ALWAYS))
        assertFalse(policy.visible(PhonePrivacyMode.DISCREET))
    }
}
