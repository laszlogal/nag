package hu.norbisquest.nq1.android;

import androidx.test.core.app.ActivityScenario;

import org.junit.Test;

import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.ViewMatchers.withContentDescription;
import static androidx.test.espresso.matcher.ViewMatchers.withId;
import static androidx.test.espresso.matcher.ViewMatchers.withText;
import static androidx.test.espresso.matcher.ViewMatchers.withEffectiveVisibility;
import static androidx.test.espresso.matcher.ViewMatchers.Visibility.GONE;
import static androidx.test.espresso.matcher.ViewMatchers.Visibility.VISIBLE;

public final class RoomActivityTest {
    @Test
    public void piggyBankIsCollectedOnlyOnceFromOpenWardrobe() {
        try (var scenario = ActivityScenario.launch(RoomActivity.class)) {
            onView(withId(R.id.examine)).perform(click());
            onView(withId(R.id.wardrobe)).perform(click());
            onView(withId(R.id.piggy_bank)).check(matches(withEffectiveVisibility(GONE)));
            onView(withId(R.id.inventory)).check(matches(withText("Inventory · Empty")));

            onView(withId(R.id.use)).perform(click());
            onView(withId(R.id.wardrobe)).perform(click())
                    .check(matches(withContentDescription("Wardrobe, open")));
            onView(withId(R.id.inventory)).check(matches(withText("Inventory · Empty")));

            onView(withId(R.id.examine)).perform(click());
            onView(withId(R.id.wardrobe)).perform(click());
            onView(withId(R.id.inventory)).check(matches(withText("Inventory · Piggy bank ×1")));
            onView(withId(R.id.wardrobe)).perform(click());
            onView(withId(R.id.dialogue)).check(matches(withText("Nothing else I need.")));

            scenario.recreate();
            onView(withId(R.id.wardrobe)).perform(click());
            onView(withId(R.id.dialogue)).check(matches(withText("Nothing else I need.")));
            onView(withId(R.id.piggy_bank)).check(matches(withEffectiveVisibility(VISIBLE)));
            onView(withId(R.id.inventory)).check(matches(withText("Inventory · Piggy bank ×1")));
        }
    }

    @Test
    public void drawerKeyCompletesPuzzleAndAwards1900ForintsOnlyOnce() {
        try (var scenario = ActivityScenario.launch(RoomActivity.class)) {
            onView(withId(R.id.use)).perform(click());
            onView(withId(R.id.wardrobe)).perform(click())
                    .check(matches(withContentDescription("Wardrobe, open")));
            onView(withId(R.id.examine)).perform(click());
            onView(withId(R.id.wardrobe)).perform(click());
            onView(withId(R.id.piggy_bank)).check(matches(withEffectiveVisibility(VISIBLE)));
            onView(withId(R.id.use)).perform(click());
            onView(withId(R.id.desk)).perform(click());
            onView(withId(R.id.drawer)).check(matches(withEffectiveVisibility(VISIBLE)));
            onView(withId(R.id.examine)).perform(click());
            onView(withId(R.id.drawer)).perform(click());
            onView(withId(R.id.piggy_bank_key)).check(matches(withEffectiveVisibility(GONE)));

            onView(withId(R.id.piggy_bank)).perform(click());
            onView(withId(R.id.dialogue)).check(matches(withText("I wonder where the key is.")));
            onView(withId(R.id.drawer)).perform(click());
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
}
