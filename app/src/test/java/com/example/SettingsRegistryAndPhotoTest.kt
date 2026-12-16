package com.example

import com.example.sonicdialer.data.local.ContactPreferenceEntity
import com.example.sonicdialer.data.local.SonicDatabase
import com.example.sonicdialer.data.local.toPhotoCustomization
import com.example.sonicdialer.data.model.AvatarShapeOption
import com.example.sonicdialer.ui.screens.settings.SettingsRegistry
import com.example.sonicdialer.ui.screens.settings.SettingsSectionId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsRegistryAndPhotoTest {

  @Test
  fun settingsRegistry_hasAll22UniqueSectionsAndSupportsPartialKeywordSearch() {
    val all = SettingsRegistry.allSections
    assertEquals(22, all.size)
    assertEquals(22, all.map { it.route }.toSet().size)
    assertEquals(22, all.map { it.title }.toSet().size)

    assertEquals(all, SettingsRegistry.search(""))
    assertTrue(SettingsRegistry.search("zzz_no_match_999").isEmpty())

    val gameHits = SettingsRegistry.search("game")
    assertTrue(gameHits.contains(SettingsSectionId.GAME_MODE))

    val photoHits = SettingsRegistry.search("phot")
    assertTrue(photoHits.contains(SettingsSectionId.CONTACT_PHOTO_STUDIO))
    assertTrue(photoHits.contains(SettingsSectionId.CONTACTS))

    val animHits = SettingsRegistry.search("anim")
    assertTrue(animHits.contains(SettingsSectionId.ANIMATION_STORE))

    val multiTokenHits = SettingsRegistry.search("accept button")
    assertTrue(multiTokenHits.contains(SettingsSectionId.ACCEPT_BUTTON_STUDIO))
  }

  @Test
  fun contactPhotoEntityMapping_andMigration2To3_preserveIntegrity() {
    val emptyEntity = ContactPreferenceEntity(
      contactLookupKey = "lookup_1",
      phoneNumber = "+919876543210"
    )
    assertNull(emptyEntity.toPhotoCustomization())

    val customized = emptyEntity.copy(
      customPhotoPath = "/data/user/0/app/files/contact_photos/c1.jpg",
      customPhotoShape = AvatarShapeOption.SQUIRCLE.name,
      customPhotoZoom = 2.4f,
      customPhotoOffsetX = 45f,
      customPhotoOffsetY = -30f,
      customPhotoCornerRadiusDp = 18
    )
    val mapped = customized.toPhotoCustomization()
    assertEquals(AvatarShapeOption.SQUIRCLE, mapped?.shape)
    assertEquals(2.4f, mapped?.zoom ?: 0f, 0.001f)
    assertEquals(45f, mapped?.offsetX ?: 0f, 0.001f)
    assertEquals(-30f, mapped?.offsetY ?: 0f, 0.001f)
    assertEquals(18, mapped?.cornerRadiusDp)

    assertEquals(2, SonicDatabase.MIGRATION_2_3.startVersion)
    assertEquals(3, SonicDatabase.MIGRATION_2_3.endVersion)
  }
}
