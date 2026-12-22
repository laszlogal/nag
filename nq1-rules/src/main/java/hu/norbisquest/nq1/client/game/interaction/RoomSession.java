package hu.norbisquest.nq1.client.game.interaction;

import java.util.List;

import hu.norbisquest.nq1.client.game.interaction.WardrobeInteraction.Step;

/** Owns Room's wardrobe state while a host walks Norbi and presents the interaction. */
public final class RoomSession {
    public static final class WardrobeAction {
        private fin»al List<Step> steps;
        private boolean arrived;
        private boolean effectApplied;

        private WardrobeAction(List<Step> plan) {
            // The host performs the walk before running the rest of the plan.
            steps = plan.subList(1, plan.size());
        }

        public List<Step> stepsAfterWalk() {
            return steps;
        }
    }

    private boolean wardrobeOpen;
    private boolean hasPiggyBank;
    private WardrobeAction active;

    public RoomSession(boolean wardrobeOpen, boolean hasPiggyBank) {
        this.wardrobeOpen = wardrobeOpen;
        this.hasPiggyBank = hasPiggyBank;
    }

    public boolean isWardrobeOpen() {
        return wardrobeOpen;
    }

    public boolean hasPiggyBank() {
        return hasPiggyBank;
    }

    /** Returns null when an earlier wardrobe action is still in progress. */
    public WardrobeAction beginWardrobeAction(boolean examine) {
        if (active != null) {
            return null;
        }
        active = new WardrobeAction(examine ? WardrobeInteraction.examine(wardrobeOpen, hasPiggyBank)
                : WardrobeInteraction.use());
        return active;
    }

    public void arriveAtWardrobe(WardrobeAction action) {
        if (action != null && action == active) {
            action.arrived = true;
        }
    }

    /** Applies the action's state change once and tells the host when to reflect it. */
    public boolean applyWardrobeEffect(WardrobeAction action, Step step) {
        if (action == null || action != active || !action.arrived || action.effectApplied
                || !action.steps.contains(step)) {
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

    public void finishWardrobeAction(WardrobeAction action) {
        if (action == active) {
            active = null;
        }
    }

    public void cancelWardrobeAction() {
        active = null;
    }
}
