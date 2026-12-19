package hu.norbisquest.nagbase.game.engine;

import hu.norbisquest.nagbase.common.engine.GameScreen;
import hu.norbisquest.nagbase.common.engine.ScreenId;
import hu.norbisquest.nagbase.common.engine.ScreenNavigation;
import hu.norbisquest.nagbase.common.engine.TransitionEffect;

/** Coordinates the game's single in-flight screen transition. */
public final class ScreenCoordinator implements ScreenNavigation {
    public enum State {
        READY,
        LOADING,
        STOPPED
    }

    private final ScreenFactory factory;
    private final ScreenHost host;
    private final ScreenStateStore stateStore;
    private final FatalErrorHandler fatalErrorHandler;
    private final ScreenId initialReferer;

    private State state = State.READY;

    public ScreenCoordinator(ScreenFactory factory, ScreenHost host,
                             ScreenStateStore stateStore,
                             FatalErrorHandler fatalErrorHandler) {
        this(factory, host, stateStore, fatalErrorHandler, null);
    }

    public ScreenCoordinator(ScreenFactory factory, ScreenHost host,
                             ScreenStateStore stateStore,
                             FatalErrorHandler fatalErrorHandler,
                             ScreenId initialReferer) {
        if (factory == null || host == null || stateStore == null
                || fatalErrorHandler == null) {
            throw new IllegalArgumentException(
                    "Screen coordinator dependencies must not be null");
        }
        this.factory = factory;
        this.host = host;
        this.stateStore = stateStore;
        this.fatalErrorHandler = fatalErrorHandler;
        this.initialReferer = initialReferer;
    }

    @Override
    public void navigateTo(ScreenId id) {
        navigateTo(id, TransitionEffect.FADE_IN);
    }

    @Override
    public void navigateTo(final ScreenId id, final TransitionEffect effect) {
        if (state != State.READY) {
            return;
        }
        if (id == null) {
            failFatally(null, new IllegalArgumentException(
                    "Screen id must not be null"));
            return;
        }
        if (effect == null) {
            failFatally(id, new IllegalArgumentException(
                    "Transition effect must not be null"));
            return;
        }
        state = State.LOADING;
        try {
            host.pauseScreen();
            factory.create(id, this, new ScreenCreationCallback() {
                private boolean completed;
                private StagedScreen accepted;

                @Override
                public void onSuccess(StagedScreen screen) {
                    if (completed) {
                        if (screen != accepted) {
                            destroy(screen, null);
                        }
                        return;
                    }
                    completed = true;
                    accepted = screen;
                    accept(id, effect, screen);
                }

                @Override
                public void onFailure(Throwable cause) {
                    if (completed) {
                        return;
                    }
                    completed = true;
                    if (state == State.LOADING) {
                        failFatally(id, cause != null ? cause
                                : new IllegalStateException(
                                        "Screen creation failed without a cause"));
                    }
                }
            });
        } catch (Throwable cause) {
            if (state == State.LOADING) {
                failFatally(id, cause);
            }
        }
    }

    public State getState() {
        return state;
    }

    public void stop() {
        state = State.STOPPED;
        host.cancelPresentation();
    }

    private void accept(ScreenId id, TransitionEffect effect, StagedScreen next) {
        if (state != State.LOADING) {
            destroy(next, null);
            return;
        }
        if (next == null || next.getScreen() == null) {
            Throwable failure = new IllegalStateException(
                    "Screen factory returned an empty staged screen");
            destroy(next, failure);
            failFatally(id, failure);
            return;
        }

        GameScreen nextScreen = next.getScreen();
        try {
            if (!nextScreen.prepare()) {
                throw new IllegalStateException(
                        "Screen refused to load: " + id);
            }

            GameScreen previous = host.getScreen();
            ScreenId referer = previous == null ? initialReferer : previous.getId();
            boolean firstVisit = !stateStore.isVisited(id);

            host.presentWhenReady(next, effect, referer, firstVisit,
                    new ScreenPresentationCallback() {
                        @Override
                        public void onPresented() {
                            if (state != State.LOADING) {
                                return;
                            }
                            try {
                                stateStore.commit(referer, id);
                                state = State.READY;
                            } catch (Throwable cause) {
                                failFatally(id, cause);
                            }
                        }

                        @Override
                        public void onFailure(Throwable cause) {
                            if (state == State.LOADING) {
                                failFatally(id, cause != null ? cause
                                        : new IllegalStateException(
                                                "Screen presentation failed without a cause"));
                            }
                        }
                    });
        } catch (Throwable cause) {
            if (host.getScreen() != nextScreen) {
                destroy(next, cause);
            }
            failFatally(id, cause);
        }
    }

    private void failFatally(ScreenId id, Throwable cause) {
        if (state == State.STOPPED) {
            return;
        }
        state = State.STOPPED;
        fatalErrorHandler.show(id, cause);
    }

    private void destroy(StagedScreen screen, Throwable primaryFailure) {
        if (screen == null) {
            return;
        }
        try {
            screen.destroy();
        } catch (Throwable cleanupFailure) {
            if (primaryFailure != null) {
                try {
                    primaryFailure.addSuppressed(cleanupFailure);
                } catch (Throwable ignored) {
                    // Reporting the transition failure takes priority.
                }
            }
        }
    }
}
