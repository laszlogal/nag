package hu.norbisquest.nq1.client.game.interaction;

import org.junit.Test;

import static hu.norbisquest.nq1.client.game.interaction.DrawerInteraction.Step.SHOW_DRAWER;
import static hu.norbisquest.nq1.client.game.interaction.DrawerInteraction.Step.TAKE_KEY;
import static hu.norbisquest.nq1.client.game.interaction.WardrobeInteraction.Step.TAKE_PIGGY_BANK;
import static hu.norbisquest.nq1.client.game.interaction.WardrobeInteraction.Step.TOGGLE_DOOR;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class RoomSessionTest {
    @Test
    public void deskTapsDuringWardrobeWalkAreIgnored() {
        RoomSession room = new RoomSession(false, false, false, false);
        var wardrobe = room.beginWardrobeAction(false);

        assertNull(room.beginDeskAction(false));
        assertNull(room.beginDeskAction(true));
        assertFalse(room.isDrawerOpen());
        room.arrive(wardrobe);
        assertTrue(room.applyWardrobeEffect(wardrobe, TOGGLE_DOOR));
        room.finishAction(wardrobe);

        var desk = room.beginDeskAction(false);
        assertNull(room.beginWardrobeAction(false));
        room.arrive(desk);
        assertTrue(room.applyDrawerEffect(desk, SHOW_DRAWER));
    }

    @Test
    public void drawerOpensOnlyAfterArrival() {
        RoomSession room = new RoomSession(false, false, false, false);
        var action = room.beginDeskAction(false);

        assertFalse(room.applyDrawerEffect(action, SHOW_DRAWER));
        assertFalse(room.isDrawerOpen());

        room.arrive(action);
        assertTrue(room.applyDrawerEffect(action, SHOW_DRAWER));
        assertTrue(room.isDrawerOpen());
    }

    @Test
    public void drawerAwardsTheKeyOnlyOnceAfterExaminingThePiggyBank() {
        RoomSession room = new RoomSession(false, true, true, false);
        var earlyExamine = room.beginDrawerAction(true, false);
        room.arrive(earlyExamine);
        assertFalse(room.applyDrawerEffect(earlyExamine, TAKE_KEY));
        room.finishAction(earlyExamine);

        var pickup = room.beginDrawerAction(true, true);
        assertFalse(room.applyDrawerEffect(pickup, TAKE_KEY));
        assertFalse(room.hasKey());
        room.arrive(pickup);
        assertTrue(room.applyDrawerEffect(pickup, TAKE_KEY));
        assertTrue(room.hasKey());
        assertFalse(room.applyDrawerEffect(pickup, TAKE_KEY));
        room.finishAction(pickup);

        var examineAgain = room.beginDrawerAction(true, true);
        room.arrive(examineAgain);
        assertFalse(room.applyDrawerEffect(examineAgain, TAKE_KEY));
    }

    @Test
    public void doorChangesOnlyAfterArrival() {
        RoomSession room = new RoomSession(false, false, false, false);
        var action = room.beginWardrobeAction(false);

        assertFalse(room.applyWardrobeEffect(action, TOGGLE_DOOR));
        assertFalse(room.isWardrobeOpen());

        room.arrive(action);
        assertTrue(room.applyWardrobeEffect(action, TOGGLE_DOOR));
        assertTrue(room.isWardrobeOpen());
    }

    @Test
    public void secondTapIsIgnoredAndTheAcceptedActionChangesTheDoorOnlyOnce() {
        RoomSession room = new RoomSession(false, false, false, false);
        var action = room.beginWardrobeAction(false);

        assertNull(room.beginWardrobeAction(false));
        assertNull(room.beginWardrobeAction(true));
        room.arrive(action);
        assertTrue(room.applyWardrobeEffect(action, TOGGLE_DOOR));
        assertFalse(room.applyWardrobeEffect(action, TOGGLE_DOOR));
        assertNull(room.beginWardrobeAction(false));
        room.finishAction(action);
        assertTrue(room.isWardrobeOpen());

        var close = room.beginWardrobeAction(false);
        room.arrive(close);
        assertTrue(room.applyWardrobeEffect(close, TOGGLE_DOOR));
        assertFalse(room.isWardrobeOpen());
    }

    @Test
    public void cancelledWalkCannotApplyEffectsOrReleaseANewerAction() {
        RoomSession room = new RoomSession(false, false, false, false);
        var cancelled = room.beginWardrobeAction(false);
        room.cancelAction();

        var retry = room.beginWardrobeAction(false);
        room.arrive(cancelled);
        assertFalse(room.applyWardrobeEffect(cancelled, TOGGLE_DOOR));
        room.finishAction(cancelled);
        assertNull(room.beginWardrobeAction(false));

        room.arrive(retry);
        assertTrue(room.applyWardrobeEffect(retry, TOGGLE_DOOR));
    }

    @Test
    public void openWardrobeAwardsPiggyBankOnlyOnceAfterArrival() {
        RoomSession room = new RoomSession(true, false, false, false);
        var pickup = room.beginWardrobeAction(true);
        assertFalse(room.applyWardrobeEffect(pickup, TAKE_PIGGY_BANK));
        assertFalse(room.hasPiggyBank());
        room.arrive(pickup);
        assertTrue(room.applyWardrobeEffect(pickup, TAKE_PIGGY_BANK));
        assertTrue(room.hasPiggyBank());
        room.finishAction(pickup);

        var examineAgain = room.beginWardrobeAction(true);
        room.arrive(examineAgain);
        assertFalse(room.applyWardrobeEffect(examineAgain, TAKE_PIGGY_BANK));
    }
}
