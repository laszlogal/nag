package hu.norbisquest.nq1.client.game.interaction;

import org.junit.Test;

import java.util.List;

import static hu.norbisquest.nq1.client.game.interaction.WardrobeInteraction.Step.*;
import static org.junit.Assert.assertEquals;

public class WardrobeInteractionTest {
    @Test
    public void examiningClosedWardrobeOnlyDescribesBelongings() {
        var expected = List.of(WALK_TO_WARDROBE, LOOK_AT_WARDROBE, DESCRIBE_BELONGINGS);
        assertEquals(expected, WardrobeInteraction.examine(false, false));
        assertEquals(expected, WardrobeInteraction.examine(false, true));
    }

    @Test
    public void examiningOpenWardrobeCollectsPiggyBankBeforeRestoringPose() {
        assertEquals(List.of(WALK_TO_WARDROBE, TURN_LEFT, SAY_LETS_SEE, SQUAT,
                DESCRIBE_PIGGY_BANK, SAY_NEED_PIGGY_BANK, PLAY_PICKUP_SOUND, TAKE_PIGGY_BANK,
                RESTORE_POSE, PLACE_AT_WARDROBE), WardrobeInteraction.examine(true, false));
    }

    @Test
    public void examiningAgainRestoresPoseWithoutTakingAnotherPiggyBank() {
        assertEquals(List.of(WALK_TO_WARDROBE, TURN_LEFT, SAY_LETS_SEE, SQUAT,
                SAY_NOTHING_NEEDED, RESTORE_POSE, PLACE_AT_WARDROBE),
                WardrobeInteraction.examine(true, true));
    }

    @Test
    public void usingWardrobeReachesThenTogglesDoorAndReturnsToStanding() {
        assertEquals(List.of(WALK_TO_WARDROBE, REACH_FOR_DOOR, TOGGLE_DOOR,
                PLAY_DOOR_SOUND, PAUSE_AFTER_TOGGLE, STAND_FACING_LEFT), WardrobeInteraction.use());
    }
}
