package hu.norbisquest.nq1.client.game.interaction;

import org.junit.Test;

import static hu.norbisquest.nq1.client.game.interaction.WardrobeInteraction.Step.TAKE_PIGGY_BANK;
import static hu.norbisquest.nq1.client.game.interaction.WardrobeInteraction.Step.TOGGLE_DOOR;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class RoomSessionTest {
    @Test
    public void doorChangesOnlyAfterArrival() {
        RoomSession room = new RoomSession(false, false);
        var action = room.beginWardrobeAction(false);

        assertFalse(room.applyWardrobeEffect(action, TOGGLE_DOOR));
        assertFalse(room.isWardrobeOpen());

        room.arriveAtWardrobe(action);
        assertTrue(room.applyWardrobeEffect(action, TOGGLE_DOOR));
        assertTrue(room.isWardrobeOpen());
    }

    @Test
    public void secondTapIsIgnoredAndTheAcceptedActionChangesTheDoorOnlyOnce() {
        RoomSession room = new RoomSession(false, false);
        var action = room.beginWardrobeAction(false);

        assertNull(room.beginWardrobeAction(false));
        assertNull(room.beginWardrobeAction(true));
        room.arriveAtWardrobe(action);
        assertTrue(room.applyWardrobeEffect(action, TOGGLE_DOOR));
        assertFalse(room.applyWardrobeEffect(action, TOGGLE_DOOR));
        assertNull(room.beginWardrobeAction(false));
        room.finishWardrobeAction(action);
        assertTrue(room.isWardrobeOpen());

        var close = room.beginWardrobeAction(false);
        room.arriveAtWardrobe(close);
        assertTrue(room.applyWardrobeEffect(close, TOGGLE_DOOR));
        assertFalse(room.isWardrobeOpen());
    }

    @Test
    public void cancelledWalkCannotApplyEffectsOrReleaseANewerAction() {
        RoomSession room = new RoomSession(false, false);
        var cancelled = room.beginWardrobeAction(false);
        room.cancelWardrobeAction();

        var retry = room.beginWardrobeAction(false);
        room.arriveAtWardrobe(cancelled);
        assertFalse(room.applyWardrobeEffect(cancelled, TOGGLE_DOOR));
        room.finishWardrobeAction(cancelled);
        assertNull(room.beginWardrobeAction(false));

        room.arriveAtWardrobe(retry);
        assertTrue(room.applyWardrobeEffect(retry, TOGGLE_DOOR));
    }

    @Test
    public void openWardrobeAwardsPiggyBankOnlyOnceAfterArrival() {
        RoomSession room = new RoomSession(true, false);
        var pickup = room.beginWardrobeAction(true);
        assertFalse(room.applyWardrobeEffect(pickup, TAKE_PIGGY_BANK));
        assertFalse(room.hasPiggyBank());
        room.arriveAtWardrobe(pickup);
        assertTrue(room.applyWardrobeEffect(pickup, TAKE_PIGGY_BANK));
        assertTrue(room.hasPiggyBank());
        room.finishWardrobeAction(pickup);

        var examineAgain = room.beginWardrobeAction(true);
        room.arriveAtWardrobe(examineAgain);
        assertFalse(room.applyWardrobeEffect(examineAgain, TAKE_PIGGY_BANK));
    }
}
