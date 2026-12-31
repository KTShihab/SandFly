/*
 * Copyright 2026 SandFly contributors
 *
 * Licensed under the Apache License, Version 2.0 (the "License"); you may not
 * use this file except in compliance with the License. You may obtain a copy of
 * the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS, WITHOUT
 * WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied. See the
 * License for the specific language governing permissions and limitations under
 * the License.
 */

package io.github.aaron_gh.sandfly.screenreader

import io.github.aaron_gh.sandfly.utils.input.TextEventInterpretation
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Whether an app's own selection event carries the selection, so that it takes away the move kept to
 * be said here.
 *
 * <p>A field answers every selection it is given with an event of its own, and the ones it says
 * nothing in are dropped as unhandled. Those must leave the move to be said here.
 */
class SelectionEchoTest {
  @Test
  fun anEventDroppedAsUnhandledLeavesTheMoveToBeSaid() {
    assertFalse(
      CursorGranularityManager.saysSelection(
        TextEventInterpretation(TextEventInterpretation.CHANGE_INVALID)
      )
    )
  }

  @Test
  fun anEventWithNothingReadFromItLeavesTheMoveToBeSaid() {
    assertFalse(CursorGranularityManager.saysSelection(null))
  }

  @Test
  fun anEventThatCarriesTheSelectionTakesTheMoveAway() {
    assertTrue(
      CursorGranularityManager.saysSelection(
        TextEventInterpretation(TextEventInterpretation.SELECTION_MOVE_CURSOR_WITH_SELECTION)
      )
    )
    assertTrue(
      CursorGranularityManager.saysSelection(
        TextEventInterpretation(TextEventInterpretation.SELECTION_TEXT_TRAVERSAL)
      )
    )
    assertTrue(
      CursorGranularityManager.saysSelection(
        TextEventInterpretation(TextEventInterpretation.SELECTION_MOVE_CURSOR_SELECTION_CLEARED)
      )
    )
  }

  @Test
  fun aCursorMoveWithNoSelectionSaysADifferentMove() {
    assertFalse(
      CursorGranularityManager.saysSelection(
        TextEventInterpretation(TextEventInterpretation.SELECTION_MOVE_CURSOR_NO_SELECTION)
      )
    )
  }
}
