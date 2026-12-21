package hu.norbisquest.nq1.client.game.interaction;

/** Inventory rules for Room's piggy bank. */
public final class PiggyBankInteraction {
    public enum Examination {
        EMPTY, LOCKED_WITH_KEY, LOCKED_WITHOUT_KEY
    }

    public enum UseResult {
        WRONG_ITEM(false, 0),
        ALREADY_OPEN(true, 0),
        OPENED(true, 1900);

        private final boolean opened;
        private final int forintsAwarded;

        UseResult(boolean opened, int forintsAwarded) {
            this.opened = opened;
            this.forintsAwarded = forintsAwarded;
        }

        public boolean isOpened() {
            return opened;
        }

        public int getForintsAwarded() {
            return forintsAwarded;
        }
    }

    private PiggyBankInteraction() {
    }

    public static Examination examine(boolean opened, boolean hasKey) {
        if (opened) {
            return Examination.EMPTY;
        }
        return hasKey ? Examination.LOCKED_WITH_KEY : Examination.LOCKED_WITHOUT_KEY;
    }

    public static UseResult useItem(boolean opened, boolean isPiggyBankKey) {
        if (opened) {
            return UseResult.ALREADY_OPEN;
        }
        return isPiggyBankKey ? UseResult.OPENED : UseResult.WRONG_ITEM;
    }
}
