package hu.norbisquest.nq1.client.game.interaction;

import java.util.ArrayList;
import java.util.List;

/** Plans the wardrobe interaction independently of the stage renderer and command runner. */
public final class WardrobeInteraction {
    public enum Step {
        WALK_TO_WARDROBE,
        TURN_LEFT,
        LOOK_AT_WARDROBE,
        DESCRIBE_BELONGINGS,
        SAY_LETS_SEE,
        SQUAT,
        SAY_NOTHING_NEEDED,
        DESCRIBE_PIGGY_BANK,
        SAY_NEED_PIGGY_BANK,
        PLAY_PICKUP_SOUND,
        TAKE_PIGGY_BANK,
        RESTORE_POSE,
        PLACE_AT_WARDROBE,
        REACH_FOR_DOOR,
        TOGGLE_DOOR,
        PLAY_DOOR_SOUND,
        PAUSE_AFTER_TOGGLE,
        STAND_FACING_LEFT
    }

    private WardrobeInteraction() {
    }

    public static List<Step> examine(boolean doorOpen, boolean hasPiggyBank) {
        if (!doorOpen) {
            return List.of(Step.WALK_TO_WARDROBE, Step.LOOK_AT_WARDROBE, Step.DESCRIBE_BELONGINGS);
        }

        List<Step> steps = new ArrayList<>(List.of(
                Step.WALK_TO_WARDROBE, Step.TURN_LEFT, Step.SAY_LETS_SEE, Step.SQUAT));
        if (hasPiggyBank) {
            steps.add(Step.SAY_NOTHING_NEEDED);
        } else {
            steps.addAll(List.of(Step.DESCRIBE_PIGGY_BANK, Step.SAY_NEED_PIGGY_BANK,
                    Step.PLAY_PICKUP_SOUND, Step.TAKE_PIGGY_BANK));
        }
        steps.add(Step.RESTORE_POSE);
        steps.add(Step.PLACE_AT_WARDROBE);
        return List.copyOf(steps);
    }

    public static List<Step> use() {
        return List.of(Step.WALK_TO_WARDROBE, Step.REACH_FOR_DOOR, Step.TOGGLE_DOOR,
                Step.PLAY_DOOR_SOUND, Step.PAUSE_AFTER_TOGGLE, Step.STAND_FACING_LEFT);
    }
}
