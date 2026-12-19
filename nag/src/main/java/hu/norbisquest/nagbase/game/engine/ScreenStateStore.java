package hu.norbisquest.nagbase.game.engine;

import hu.norbisquest.nagbase.common.engine.ScreenId;

public interface ScreenStateStore {
    boolean isVisited(ScreenId id);

    /** Records a successful arrival, including a visit to {@code current}. */
    void commit(ScreenId referer, ScreenId current);
}
