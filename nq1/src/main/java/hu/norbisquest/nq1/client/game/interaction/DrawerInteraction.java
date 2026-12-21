package hu.norbisquest.nq1.client.game.interaction;

import java.util.List;

/** Plans Room's desk and drawer interactions. */
public final class DrawerInteraction {
    public enum Step {
        WALK_TO_DESK,
        FACE_FRONT,
        DESCRIBE_DESK,
        SAY_NOTHING_FROM_DESK,
        REACH_FOR_DRAWER,
        PLAY_DRAWER_SOUND,
        WAIT_FOR_DRAWER,
        SHOW_DRAWER,
        HIDE_DRAWER,
        SAY_WHATS_IN_DRAWER,
        SAY_DRAWER_HAS_CLUTTER,
        IDENTIFY_PIGGY_BANK_KEY,
        SAY_TAKE_KEY,
        TAKE_KEY,
        PLAY_PICKUP_SOUND,
        WAIT_FOR_PICKUP,
        RESET_INTERACTION_MODE,
        RESTORE_FRONT_POSE
    }

    private DrawerInteraction() {
    }

    public static List<Step> examineDesk() {
        return List.of(Step.WALK_TO_DESK, Step.FACE_FRONT, Step.DESCRIBE_DESK);
    }

    public static List<Step> useDesk(boolean drawerOpen) {
        if (drawerOpen) {
            return List.of(Step.WALK_TO_DESK, Step.FACE_FRONT, Step.SAY_NOTHING_FROM_DESK);
        }
        return changeDrawerVisibility(Step.SHOW_DRAWER);
    }

    public static List<Step> useDrawer() {
        return changeDrawerVisibility(Step.HIDE_DRAWER);
    }

    private static List<Step> changeDrawerVisibility(Step visibility) {
        return List.of(Step.WALK_TO_DESK, Step.REACH_FOR_DRAWER, Step.PLAY_DRAWER_SOUND,
                Step.WAIT_FOR_DRAWER, visibility, Step.FACE_FRONT);
    }

    public static List<Step> examineDrawer(boolean piggyBankExamined, boolean hasKey) {
        if (!piggyBankExamined || hasKey) {
            return List.of(Step.WALK_TO_DESK, Step.FACE_FRONT, Step.SAY_WHATS_IN_DRAWER,
                    Step.SAY_DRAWER_HAS_CLUTTER);
        }
        return List.of(Step.WALK_TO_DESK, Step.FACE_FRONT, Step.SAY_WHATS_IN_DRAWER,
                Step.IDENTIFY_PIGGY_BANK_KEY, Step.SAY_TAKE_KEY, Step.TAKE_KEY,
                Step.REACH_FOR_DRAWER, Step.PLAY_PICKUP_SOUND, Step.WAIT_FOR_PICKUP,
                Step.RESET_INTERACTION_MODE, Step.RESTORE_FRONT_POSE);
    }
}
