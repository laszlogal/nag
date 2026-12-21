package hu.norbisquest.nq1.client.game.interaction;

import org.junit.Test;

import static hu.norbisquest.nq1.client.game.interaction.PiggyBankInteraction.Examination.*;
import static hu.norbisquest.nq1.client.game.interaction.PiggyBankInteraction.UseResult.*;
import static org.junit.Assert.*;

public class PiggyBankInteractionTest {
    @Test
    public void wrongItemLeavesPiggyBankClosedAndAwardsNothing() {
        var result = PiggyBankInteraction.useItem(false, false);

        assertEquals(WRONG_ITEM, result);
        assertFalse(result.isOpened());
        assertEquals(0, result.getForintsAwarded());
    }

    @Test
    public void usingKeyTwiceAwardsExactly1900ForintsOnce() {
        var firstUse = PiggyBankInteraction.useItem(false, true);
        var secondUse = PiggyBankInteraction.useItem(firstUse.isOpened(), true);

        assertEquals(OPENED, firstUse);
        assertTrue(firstUse.isOpened());
        assertEquals(1900, firstUse.getForintsAwarded());
        assertEquals(ALREADY_OPEN, secondUse);
        assertTrue(secondUse.isOpened());
        assertEquals(0, secondUse.getForintsAwarded());
    }

    @Test
    public void examinationDependsOnWhetherTheBankIsOpenAndTheKeyWasFound() {
        assertEquals(LOCKED_WITHOUT_KEY, PiggyBankInteraction.examine(false, false));
        assertEquals(LOCKED_WITH_KEY, PiggyBankInteraction.examine(false, true));
        assertEquals(EMPTY, PiggyBankInteraction.examine(true, false));
        assertEquals(EMPTY, PiggyBankInteraction.examine(true, true));
    }
}
