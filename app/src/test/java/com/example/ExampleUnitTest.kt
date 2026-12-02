package com.example

import com.example.data.network.FaceitApiService
import org.junit.Assert.assertEquals
import org.junit.Test

class ExampleUnitTest {
  @Test
  fun extractNickname_handlesPlainAndUrls() {
    assertEquals("s1mple", FaceitApiService.extractNickname("s1mple"))
    assertEquals("donk666", FaceitApiService.extractNickname("  @donk666  "))
    assertEquals(
      "m0NESY",
      FaceitApiService.extractNickname("https://www.faceit.com/en/players/m0NESY"),
    )
    assertEquals(
      "NiKo",
      FaceitApiService.extractNickname("https://www.faceit.com/ru/players/NiKo/stats/cs2?utm=1"),
    )
    assertEquals(
      "zywoo",
      FaceitApiService.extractNickname("https://www.faceit.com/en/players-modal/zywoo/"),
    )
  }

  @Test
  fun parseFlexibleNumbers_handlesCommaAndPercentFormats() {
    assertEquals(1.16, FaceitApiService.parseDoubleFlexible("1,16"), 0.001)
    assertEquals(54.0, FaceitApiService.parseDoubleFlexible("54%"), 0.001)
    assertEquals(1050, FaceitApiService.parseIntFlexible("1,050"))
    assertEquals(2450, FaceitApiService.parseIntFlexible("2450"))
  }
}
