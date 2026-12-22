package hu.norbisquest.nq1.client.game.interaction;

import java.util.List;

import hu.norbisquest.nq1.client.game.interaction.WardrobeInteraction.Step;

/** Owns Room's furniture state while the host walks Norbi and presents each action. */
public final class RoomSession {
    public static final class Action<S extends Enum<S>> {
        private final List<S> steps;
        private boolean arrived;
        private boolean effectApplied;

        private Action(List<S> plan) {
            // The host performs the walk before running the rest of the plan.
            steps = plan.subList(1, plan.size());
        }

        public List<S> stepsAfterWalk() {
            return steps;
        }
    }

    private boolean wardrobeOpen;
    private boolean hasPiggyBank;
    private boolean drawerOpen;
    private boolean hasKey;
    private Action<?> active;

    public RoomSession(boolean wardrobeOpen, boolean hasPiggyBank, boolean drawerOpen, boolean hasKey) {
        this.wardrobeOpen = wardrobeOpen;
        this.hasPiggyBank = hasPiggyBank;
        this.drawerOpen = drawerOpen;
        this.hasKey = hasKey;
    }

    public boolean isWardrobeOpen() {
        return wardrobeOpen;
    }

    public boolean hasPiggyBank() {
        return hasPiggyBank;
    }

    public boolean isDrawerOpen() {
        return drawerOpen;
    }

    public boolean hasKey() {
        return hasKey;
    }

    /** Returns null when an earlier Room action is still in progress. */
    public Action<Step> beginWardrobeAction(boolean examine) {
        return begin(examine ? WardrobeInteraction.examine(wardrobeOpen, hasPiggyBank)
                : WardrobeInteraction.use());
    }

    public Action<DrawerInteraction.Step> beginDeskAction(boolean examine) {
        return begin(examine ? DrawerInteraction.examineDesk() : DrawerInteraction.useDesk(drawerOpen));
    }

    public Action<DrawerInteraction.Step> beginDrawerAction(boolean examine, boolean piggyBankExamined) {
        if (!drawerOpen) {
            return null;
        }
        return begin(examine ? DrawerInteraction.examineDrawer(piggyBankExamined, hasKey)
                : DrawerInteraction.useDrawer());
    }

    private <S extends Enum<S>> Action<S> begin(List<S> plan) {
        if (active != null) {
            return null;
        }
        Action<S> action = new Action<>(plan);
        active = action;
        return action;
    }

    public void arrive(Action<?> action) {
        if (action != null && action == active) {
            action.arrived = true;
        }
    }

    private boolean canApplyEffect(Action<?> action, Enum<?> step) {
        return action != null && action == active && action.arrived && !action.effectApplied
                && action.steps.contains(step);
    }

    /** Applies the action's state change once and tells the host when to reflect it. */
    public boolean applyWardrobeEffect(Action<Step> action, Step step) {
        if (!canApplyEffect(action, step)) {
            return false;
        }
        switch (step) {
            case TOGGLE_DOOR -> wardrobeOpen = !wardrobeOpen;
            case TAKE_PIGGY_BANK -> hasPiggyBank = true;
            default -> {
                return false;
            }
        }
        action.effectApplied = true;
        return true;
    }

    public boolean applyDrawerEffect(Action<DrawerInteraction.Step> action, DrawerInteraction.Step step) {
        if (!canApplyEffect(action, step)) {
            return false;
        }
        switch (step) {
            case SHOW_DRAWER -> drawerOpen = true;
            case HIDE_DRAWER -> drawerOpen = false;
            case TAKE_KEY -> hasKey = true;
            default -> {
                return false;
            }
        }
        action.effectApplied = true;
        return true;
    }

    public void finishAction(Action<?> action) {
        if (action == active) {
            active = null;
        }
    }

    public void cancelAction() {
        active = null;
    }
}
