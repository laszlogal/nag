package hu.norbisquest.nq1.client;

import com.google.gwt.dom.client.Document;
import com.google.gwt.user.client.Timer;
import hu.norbisquest.nagbase.common.engine.Command;
import hu.norbisquest.nagbase.common.gui.GameGUI;
import hu.norbisquest.nagbase.core.AudioManager;
import hu.norbisquest.nagbase.game.App;
import hu.norbisquest.nagbase.game.Speech;
import hu.norbisquest.nagbase.game.command.SpeakCommand;
import hu.norbisquest.nagbase.game.command.WalkCommand;
import hu.norbisquest.nagbase.game.engine.ScreenCoordinator;
import hu.norbisquest.nagbase.game.engine.ScreenCreationCallback;
import hu.norbisquest.nagbase.game.engine.ScreenFactory;
import hu.norbisquest.nagbase.game.engine.StagedScreen;
import hu.norbisquest.nagbase.game.gui.GameBuilder;
import hu.norbisquest.nagbase.game.walk.WalkAlgorithm;
import hu.norbisquest.nagbase.game.walk.WalkGraph;
import hu.norbisquest.nq1.client.data.bundle.Room;
import hu.norbisquest.nq1.client.data.speech.N01;
import hu.norbisquest.nq1.client.factory.NQ1Ids;
import hu.norbisquest.nq1.client.game.actors.Norbi;
import hu.norbisquest.nq1.client.game.stages.S02Corridor;

import java.util.List;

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
                            // Stage hotspots are normally created on entry. Build a control explicitly
                            // so this cancellation also exercises disposal of a discarded control.
                            var discardedControl = ((S02Corridor) candidate.getScreen()).new WalkControl();
                            callback.onSuccess(candidate);
                            boolean pending = coordinator.getState() == ScreenCoordinator.State.LOADING
                                    && App.getCurrentStage() == room && !candidate.isDestroyed();
                            if (norbi.getAlgorithm() != roomGraph || norbi.getRegionListener() != room) {
                                throw new AssertionError("Preparing Corridor changed Room walking state");
                            }
                            coordinator.stop();
                            discardedControl.destroy();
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
                            try {
                                verifyRoomControl(room.getHotSpot(Room.HotSpots.TV).getControl().onExamine(0, 0));
                                Document.get().getBody().setAttribute("data-cancelled-dialogue", "passed");
                                ControlHeroTest.verify((WalkGraph) roomGraph);
                                Document.get().getBody().setAttribute("data-control-hero", "passed");
                            } catch (Throwable failure) {
                                Document.get().getBody().setAttribute("data-cancelled-dialogue", failure.toString());
                                throw failure;
                            }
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

    private void verifyRoomControl(List<Command> commands) {
        if (commands.size() != 3 || !(commands.get(0) instanceof WalkCommand)
                || commands.get(1) == null || !(commands.get(2) instanceof SpeakCommand)) {
            throw new AssertionError("Room TV control did not build its walk, look and speech commands");
        }
        try {
            // Start both movement commands. A null walker can survive command construction.
            commands.get(1).start();
            commands.get(0).start();
        } finally {
            ((SpeakCommand) commands.get(2)).destroy();
        }
    }

    @Override
    protected void onLaunch() {
        super.onLaunch();
        new Timer() {
            @Override
            public void run() {
                if (coordinator != null && coordinator.getState() == ScreenCoordinator.State.READY
                        && Norbi.get().getPosition() != null) {
                    cancel();
                    coordinator.navigateTo(NQ1Ids.Corridor);
                }
            }
        }.scheduleRepeating(20);
    }
}
