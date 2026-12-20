package hu.norbisquest.nq1.client;

import com.google.gwt.dom.client.Document;
import com.google.gwt.user.client.Timer;
import hu.norbisquest.nagbase.common.gui.GameGUI;
import hu.norbisquest.nagbase.core.AudioManager;
import hu.norbisquest.nagbase.game.App;
import hu.norbisquest.nagbase.game.Speech;
import hu.norbisquest.nagbase.game.engine.ScreenCoordinator;
import hu.norbisquest.nagbase.game.engine.ScreenCreationCallback;
import hu.norbisquest.nagbase.game.engine.ScreenFactory;
import hu.norbisquest.nagbase.game.engine.StagedScreen;
import hu.norbisquest.nagbase.game.gui.GameBuilder;
import hu.norbisquest.nagbase.game.walk.WalkAlgorithm;
import hu.norbisquest.nq1.client.data.speech.N01;
import hu.norbisquest.nq1.client.factory.NQ1Ids;
import hu.norbisquest.nq1.client.game.actors.Norbi;

/** Browser fixture using the real Room and Corridor factories and display. */
public final class CancelledDialogueGame extends NQ1Game {
    private ScreenCoordinator coordinator;

    @Override
    protected GameBuilder getBuilder() {
        return new NQ1Builder(this) {
            @Override
            public ScreenFactory createScreenFactory(GameGUI gui, AudioManager audioManager) {
                ScreenFactory factory = super.createScreenFactory(gui, audioManager);
                return (id, navigation, callback) -> {
                    coordinator = (ScreenCoordinator) navigation;
                    if (id != NQ1Ids.Corridor) {
                        factory.create(id, navigation, callback);
                        return;
                    }
                    var room = App.getCurrentStage();
                    Norbi norbi = Norbi.get();
                    Speech before = norbi.speak(N01.MY_TV.value());
                    WalkAlgorithm roomGraph = norbi.getAlgorithm();
                    if (roomGraph == null || !roomGraph.isValid() || norbi.getRegionListener() != room) {
                        throw new AssertionError("Room did not attach its walking state");
                    }
                    factory.create(id, navigation, new ScreenCreationCallback() {
                        @Override
                        public void onSuccess(StagedScreen candidate) {
                            callback.onSuccess(candidate);
                            boolean pending = coordinator.getState() == ScreenCoordinator.State.LOADING
                                    && App.getCurrentStage() == room && !candidate.isDestroyed();
                            if (norbi.getAlgorithm() != roomGraph || norbi.getRegionListener() != room) {
                                throw new AssertionError("Preparing Corridor changed Room walking state");
                            }
                            coordinator.stop();
                            if (norbi.getAlgorithm() != roomGraph || !roomGraph.isValid()
                                    || norbi.getRegionListener() != room) {
                                throw new AssertionError("Cancelling Corridor changed Room walking state");
                            }
                            Speech after = norbi.speak(N01.MY_TV.value());
                            if (!pending || !candidate.isDestroyed() || App.getCurrentStage() != room
                                    || !"A tévém.".equals(before.getText()) || before.getAudio() == null
                                    || !before.getText().equals(after.getText())
                                    || before.getAudio() != after.getAudio()) {
                                throw new AssertionError("Cancelling Corridor changed Room dialogue or ownership");
                            }
                            Document.get().getBody().setAttribute("data-cancelled-dialogue", "passed");
                        }

                        @Override
                        public void onFailure(Throwable cause) {
                            callback.onFailure(cause);
                            throw new AssertionError("Could not stage Corridor", cause);
                        }
                    });
                };
            }
        };
    }

    @Override
    protected void onLaunch() {
        super.onLaunch();
        new Timer() {
            @Override
            public void run() {
                if (coordinator != null && coordinator.getState() == ScreenCoordinator.State.READY) {
                    cancel();
                    coordinator.navigateTo(NQ1Ids.Corridor);
                }
            }
        }.scheduleRepeating(20);
    }
}
