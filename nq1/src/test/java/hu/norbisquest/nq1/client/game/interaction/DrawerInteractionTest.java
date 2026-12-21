package hu.norbisquest.nq1.client.game.interaction;

import org.junit.Test;

import java.util.List;

import static hu.norbisquest.nq1.client.game.interaction.DrawerInteraction.Step.*;
import static org.junit.Assert.assertEquals;

public class DrawerInteractionTest {
    @Test
    public void deskDescribesItselfOrOpensTheDrawerDependingOnTheAction() {
        assertEquals(List.of(WALK_TO_DESK, FACE_FRONT, DESCRIBE_DESK), DrawerInteraction.examineDesk());
        assertEquals(List.of(WALK_TO_DESK, FACE_FRONT, SAY_NOTHING_FROM_DESK), DrawerInteraction.useDesk(true));
        assertEquals(List.of(WALK_TO_DESK, REACH_FOR_DRAWER, PLAY_DRAWER_SOUND,
                WAIT_FOR_DRAWER, SHOW_DRAWER, FACE_FRONT), DrawerInteraction.useDesk(false));
    }

    @Test
    public void usingTheDrawerClosesItAfterTheReachAndSound() {
        assertEquals(List.of(WALK_TO_DESK, REACH_FOR_DRAWER, PLAY_DRAWER_SOUND,
                WAIT_FOR_DRAWER, HIDE_DRAWER, FACE_FRONT), DrawerInteraction.useDrawer());
    }

    @Test
    public void examiningWithoutAReasonToTakeTheKeyOnlyDescribesClutter() {
        var clutter = List.of(WALK_TO_DESK, FACE_FRONT, SAY_WHATS_IN_DRAWER, SAY_DRAWER_HAS_CLUTTER);
        assertEquals(clutter, DrawerInteraction.examineDrawer(false, false));
        assertEquals(clutter, DrawerInteraction.examineDrawer(false, true));
        assertEquals(clutter, DrawerInteraction.examineDrawer(true, true));
    }

    @Test
    public void examiningAfterThePiggyBankRevealsTheKeyAndRestoresThePose() {
        assertEquals(List.of(WALK_TO_DESK, FACE_FRONT, SAY_WHATS_IN_DRAWER,
                IDENTIFY_PIGGY_BANK_KEY, SAY_TAKE_KEY, TAKE_KEY, REACH_FOR_DRAWER,
                PLAY_PICKUP_SOUND, WAIT_FOR_PICKUP, RESET_INTERACTION_MODE, RESTORE_FRONT_POSE),
                DrawerInteraction.examineDrawer(true, false));
    }
}
