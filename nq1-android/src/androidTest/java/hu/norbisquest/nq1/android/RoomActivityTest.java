package hu.norbisquest.nq1.android;

import androidx.test.core.app.ActivityScenario;

import org.junit.Test;

import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.assertion.ViewAssertions.doesNotExist;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.ViewMatchers.withContentDescription;
import static androidx.test.espresso.matcher.ViewMatchers.withId;
import static androidx.test.espresso.matcher.ViewMatchers.withText;

public final class RoomActivityTest {
    @Test
    public void piggyBankIsCollectedOnlyOnceFromOpenWardrobe() {
        try (var scenario = ActivityScenario.launch(RoomActivity.class)) {
            onView(withId(R.id.examine)).perform(click());
            onView(withId(R.id.wardrobe)).perform(click());
            onView(withId(R.id.piggy_bank)).check(doesNotExist());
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
            // Espresso requires a unique match, so duplicate inventory icons fail here.
            onView(withId(R.id.piggy_bank)).check(matches(withId(R.id.piggy_bank)));
            onView(withId(R.id.inventory)).check(matches(withText("Inventory · Piggy bank ×1")));
        }
    }
}
