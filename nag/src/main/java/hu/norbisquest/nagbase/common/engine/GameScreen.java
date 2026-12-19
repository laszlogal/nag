package hu.norbisquest.nagbase.common.engine;

import hu.norbisquest.nagbase.core.Destroyable;

public interface GameScreen extends Destroyable {
    ScreenId getId();

    void attach(ScreenContext context);

    boolean prepare();

    boolean isReady();

    /** Enters the ready screen. The referer may be null on startup. */
    void enter(ScreenId referer, boolean firstVisit);

    void update(double timestamp);

    void setInputEnabled(boolean enabled);
}
