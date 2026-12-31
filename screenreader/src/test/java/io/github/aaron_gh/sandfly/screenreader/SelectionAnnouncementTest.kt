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

import android.os.Looper
import android.view.accessibility.AccessibilityNodeInfo
import androidx.core.view.accessibility.AccessibilityNodeInfoCompat
import io.github.aaron_gh.sandfly.screenreader.eventprocessor.ProcessorPhoneticLetters
import io.github.aaron_gh.sandfly.utils.Performance
import io.github.aaron_gh.sandfly.utils.output.CopySelection
import java.time.Duration
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/**
 * What a copying mode move says in a field. A field answers every selection it is asked for with an
 * event of its own: it says the selection where the selection grew forward, and says nothing where
 * it grew towards the start. So the move towards the start is said here, and the move forward is
 * left to the field.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class SelectionAnnouncementTest {
  private val text = "ഞാൻ അവിടെ പോയിരുന്നു"

  /** How long a change waits for the app to say it before it is said here, and a little more. */
  private val afterTheWait = 250L

  private fun editText(selection: Int) =
    AccessibilityNodeInfoCompat.wrap(AccessibilityNodeInfo.obtain()).apply {
      className = "android.widget.EditText"
      packageName = "example.app"
      text = this@SelectionAnnouncementTest.text
      isEditable = true
      isFocused = true
      setTextSelection(selection, selection)
    }

  /** Text the app moves through itself, as a page in a browser is. */
  private fun appText() =
    AccessibilityNodeInfoCompat.wrap(AccessibilityNodeInfo.obtain()).apply {
      className = "android.widget.TextView"
      packageName = "com.android.chrome"
      text = this@SelectionAnnouncementTest.text
      isVisibleToUser = true
      isEnabled = true
      addAction(AccessibilityNodeInfoCompat.ACTION_NEXT_HTML_ELEMENT)
      movementGranularities = AccessibilityNodeInfoCompat.MOVEMENT_GRANULARITY_WORD
      setTextSelection(this@SelectionAnnouncementTest.text.length, this@SelectionAnnouncementTest.text.length)
    }

  /**
   * A traversal in copying mode that applies the selection it asks for to [node] as the app does,
   * and that keeps what it says in [said].
   */
  /** Says no phonetic letters, so a test hears only what copying mode says. */
  private class SilentPhoneticLetters : ProcessorPhoneticLetters(null, null) {
    override fun speakPhoneticLetterForTraversedText(
      isSandFlyPackage: Boolean,
      letter: String,
      eventId: Performance.EventId?,
    ) {}
  }

  private fun traversal(node: AccessibilityNodeInfoCompat, said: MutableList<String>): GranularityTraversal {
    val selection = CopySelection().apply { start() }
    return GranularityTraversal(SilentPhoneticLetters(), selection, /* context= */ null).apply {
      setChangeSink { selected, deselected -> said += "$selected$deselected" }
      setPipelineFeedbackReturner { feedback ->
        for (part in feedback.failovers()) {
          val action = part.nodeAction() ?: continue
          if (action.actionId() != AccessibilityNodeInfoCompat.ACTION_SET_SELECTION) {
            continue
          }
          val args = action.args()!!
          node.setTextSelection(
            args.getInt(AccessibilityNodeInfoCompat.ACTION_ARGUMENT_SELECTION_START_INT),
            args.getInt(AccessibilityNodeInfoCompat.ACTION_ARGUMENT_SELECTION_END_INT),
          )
        }
        true
      }
    }
  }

  /** Waits out the delay a change is kept for, so what was kept is said. */
  private fun waitOutTheDelay() {
    shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(afterTheWait))
  }

  @Test
  fun aSelectionGrownTowardsTheStartInAFieldIsSaidHere() {
    val node = editText(text.length)
    val said = mutableListOf<String>()
    val traversal = traversal(node, said)
    // The field answers this move with an event of its own that says nothing, so it must not take
    // the change away.
    traversal.traverseCharacterInFrameworkText(node, false, true, null)
    traversal.cancelSelectionAnnouncement(node)
    waitOutTheDelay()
    assertEquals(listOf(text.substring(text.length - 1)), said)
  }

  @Test
  fun aSelectionGrownForwardInAFieldIsLeftToTheField() {
    val node = editText(0)
    val said = mutableListOf<String>()
    val traversal = traversal(node, said)
    // The field says this selection itself, so nothing is said here.
    traversal.traverseCharacterInFrameworkText(node, true, true, null)
    traversal.cancelSelectionAnnouncement(node)
    waitOutTheDelay()
    assertTrue(said.isEmpty())
  }

  @Test
  fun aMoveTheAppMadeItselfInAPageIsSaidHere() {
    val node = appText()
    val said = mutableListOf<String>()
    val traversal = traversal(node, said)
    // The page moved its own selection towards the start, and says nothing for that.
    node.setTextSelection(text.length - 1, text.length)
    traversal.announceAppMove(node, text.length, text.length)
    waitOutTheDelay()
    assertEquals(listOf(text.substring(text.length - 1)), said)
  }

  @Test
  fun aSelectionInTextTheAppMovesThroughIsLeftToTheApp() {
    val node = appText()
    val said = mutableListOf<String>()
    val traversal = traversal(node, said)
    traversal.traverseCharacterInFrameworkText(node, false, true, null)
    traversal.cancelSelectionAnnouncement(node)
    waitOutTheDelay()
    assertTrue(said.isEmpty())
  }

  @Test
  fun aSelectionInTextTheAppMovesThroughIsSaidHereWhenTheAppSaysNothing() {
    val node = appText()
    val said = mutableListOf<String>()
    val traversal = traversal(node, said)
    traversal.traverseCharacterInFrameworkText(node, false, true, null)
    waitOutTheDelay()
    assertEquals(listOf(text.substring(text.length - 1)), said)
  }
}
