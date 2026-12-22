package hu.norbisquest.nq1.android;

import android.view.View;

import androidx.test.core.app.ActivityScenario;
import androidx.test.espresso.UiController;
import androidx.test.espresso.ViewAction;

import org.hamcrest.Matcher;

import org.junit.Test;

import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.ViewMatchers.withContentDescription;
import static androidx.test.espresso.matcher.ViewMatchers.withId;
import static androidx.test.espresso.matcher.ViewMatchers.withText;
import static androidx.test.espresso.matcher.ViewMatchers.isDisplayed;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static androidx.test.espresso.matcher.ViewMatchers.withEffectiveVisibility;
import static androidx.test.espresso.matcher.ViewMatchers.Visibility.GONE;
import static androidx.test.espresso.matcher.ViewMatchers.Visibility.VISIBLE;

public final class RoomActivityTest {
    @Test
    public void piggyBankIsCollectedOnlyOnceFromOpenWardrobe() {
        try (var scenario = ActivityScenario.launch(RoomActivity.class)) {
            onView(withId(R.id.examine)).perform(click());
            tapAndWait(R.id.wardrobe);
            onView(withId(R.id.piggy_bank)).check(matches(withEffectiveVisibility(GONE)));
            onView(withId(R.id.inventory)).check(matches(withText("Inventory · Empty")));

            onView(withId(R.id.use)).perform(click());
            tapAndWait(R.id.wardrobe);
            onView(withId(R.id.wardrobe)).check(matches(withContentDescription("Wardrobe, open")));
            onView(withId(R.id.inventory)).check(matches(withText("Inventory · Empty")));

            onView(withId(R.id.examine)).perform(click());
            tapAndWait(R.id.wardrobe);
            onView(withId(R.id.inventory)).check(matches(withText("Inventory · Piggy bank ×1")));
            tapAndWait(R.id.wardrobe);
            onView(withId(R.id.dialogue)).check(matches(withText("Nothing else I need.")));

            scenario.recreate();
            tapAndWait(R.id.wardrobe);
            onView(withId(R.id.dialogue)).check(matches(withText("Nothing else I need.")));
            onView(withId(R.id.piggy_bank)).check(matches(withEffectiveVisibility(VISIBLE)));
            onView(withId(R.id.inventory)).check(matches(withText("Inventory · Piggy bank ×1")));
        }
    }

    @Test
    public void drawerKeyCompletesPuzzleAndAwards1900ForintsOnlyOnce() {
        try (var scenario = ActivityScenario.launch(RoomActivity.class)) {
            onView(withId(R.id.use)).perform(click());
            tapAndWait(R.id.wardrobe);
            onView(withId(R.id.wardrobe)).check(matches(withContentDescription("Wardrobe, open")));
            onView(withId(R.id.examine)).perform(click());
            tapAndWait(R.id.wardrobe);
            onView(withId(R.id.piggy_bank)).check(matches(withEffectiveVisibility(VISIBLE)));
            onView(withId(R.id.use)).perform(click());
            tapAndWait(R.id.desk);
            onView(withId(R.id.drawer)).check(matches(withEffectiveVisibility(VISIBLE)));
            onView(withId(R.id.examine)).perform(click());
            tapAndWait(R.id.drawer);
            onView(withId(R.id.piggy_bank_key)).check(matches(withEffectiveVisibility(GONE)));

            onView(withId(R.id.piggy_bank)).perform(click());
            onView(withId(R.id.dialogue)).check(matches(withText("I wonder where the key is.")));
            tapAndWait(R.id.drawer);
            onView(withId(R.id.piggy_bank_key)).check(matches(withEffectiveVisibility(VISIBLE)));
            onView(withId(R.id.money)).check(matches(withText("0 forints")));

            onView(withId(R.id.piggy_bank_key)).perform(click());
            onView(withId(R.id.piggy_bank)).perform(click());
            onView(withId(R.id.dialogue)).check(matches(withText("The piggy bank contained 1,900 forints.")));
            onView(withId(R.id.money)).check(matches(withText("1,900 forints")));

            onView(withId(R.id.piggy_bank_key)).perform(click());
            onView(withId(R.id.piggy_bank)).perform(click());
            onView(withId(R.id.dialogue)).check(matches(withText("The piggy bank is already open.")));
            onView(withId(R.id.money)).check(matches(withText("1,900 forints")));

            scenario.recreate();
            onView(withId(R.id.piggy_bank_key)).perform(click());
            onView(withId(R.id.piggy_bank)).perform(click());
            onView(withId(R.id.dialogue)).check(matches(withText("The piggy bank is already open.")));
            onView(withId(R.id.money)).check(matches(withText("1,900 forints")));
        }
    }

    @Test
    public void secondTapWhileNorbiWalksDoesNotToggleWardrobeTwice() {
        try (var scenario = ActivityScenario.launch(RoomActivity.class)) {
            onView(withId(R.id.use)).perform(click());
            scenario.onActivity(activity -> {
                View wardrobe = activity.findViewById(R.id.wardrobe);
                View use = activity.findViewById(R.id.use);
                assertTrue(wardrobe.performClick());
                assertFalse("Norbi is still walking", use.isEnabled());
                assertEquals("Wardrobe, closed", wardrobe.getContentDescription());
                assertTrue(wardrobe.performClick());
                assertEquals("Wardrobe, closed", wardrobe.getContentDescription());
            });
            waitForArrival();
            onView(withId(R.id.wardrobe)).check(matches(withContentDescription("Wardrobe, open")));
            onView(withId(R.id.dialogue)).check(matches(withText("You opened the wardrobe.")));
            // A new interaction after arrival still works.
            tapAndWait(R.id.wardrobe);
            onView(withId(R.id.wardrobe)).check(matches(withContentDescription("Wardrobe, closed")));
        }
    }

    private static void tapAndWait(int hotspotId) {
        onView(withId(hotspotId)).perform(click());
        waitForArrival();
    }

    private static void waitForArrival() {
        onView(withId(R.id.use)).perform(new ViewAction() {
            @Override
            public Matcher<View> getConstraints() {
                return isDisplayed();
            }

            @Override
            public String getDescription() {
                return "wait for Norbi to arrive";
            }

            @Override
            public void perform(UiController uiController, View useButton) {
                for (int attempt = 0; attempt < 60 && !useButton.isEnabled(); attempt++) {
                    uiController.loopMainThreadForAtLeast(50);
                }
                assertTrue("Norbi finished walking", useButton.isEnabled());
            }
        });
    }
}
