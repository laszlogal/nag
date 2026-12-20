package hu.norbisquest.nq1.client;

import hu.norbisquest.nagbase.common.engine.Command;
import hu.norbisquest.nagbase.game.Hero;
import hu.norbisquest.nagbase.game.Speech;
import hu.norbisquest.nagbase.game.command.Cmd;
import hu.norbisquest.nagbase.game.target.HotSpot;
import hu.norbisquest.nagbase.game.walk.WalkGraph;
import hu.norbisquest.nq1.client.data.bundle.Room;
import hu.norbisquest.nq1.client.data.model.ActorModel;
import hu.norbisquest.nq1.client.data.speech.N01;
import hu.norbisquest.nqcommon.client.NQStage;

import java.util.ArrayList;
import java.util.List;

final class ControlHeroTest {
    static void verify(WalkGraph graph) {
        TestStage stage = new TestStage();
        stage.setGraph(graph);
        stage.verifyCommands();
    }

    private static final class TestStage extends NQStage {
        private final RecordingHero hero = new RecordingHero();

        void verifyCommands() {
            run(createWalkControl("TV", Cmd.Look.LEFT).addExamine(N01.MY_TV).onExamine(0, 0));
            hero.assertActions("walk", "left", "speak");

            var tv = new HotSpot(Room.HotSpots.TV, 0, null, 160, 200);
            var look = createLookControl().addExamine(N01.MY_TV);
            look.setHotSpot(tv);
            run(look.onExamine(0, 0));
            hero.assertActions("look", "speak");

            var walk = new WalkControl().addExamine(N01.MY_TV);
            walk.setHotSpot(tv);
            run(walk.onExamine(0, 0));
            hero.assertActions("walk", "look", "speak");
        }

        @Override protected Hero getNorbi() { return hero; }
        @Override protected void onStageReady(boolean isFirst) {}
        @Override protected String getText(int textId, String lang) { return ""; }
        @Override protected void destroyStage() {}
        @Override protected void destroyActors() {}
        @Override protected void destroyHeroes() {}
    }

    private static void run(List<Command> commands) {
        for (Command command : commands) {
            command.start();
        }
    }

    private static final class RecordingHero extends Hero {
        private final List<String> actions = new ArrayList<>();
        private final Speech line = new Speech("Control hero's own line", null);

        RecordingHero() {
            super(ActorModel.getNorbi());
        }

        @Override public void walkTo(double x, double y) { actions.add("walk"); }
        @Override public void lookAt(int x, int y) { actions.add("look"); }
        @Override public int getTalkDirection() { return TALK_LEFT; }

        @Override
        protected boolean turnLeft() {
            actions.add("left");
            return true;
        }

        @Override
        public Speech speak(int index) {
            if (index != N01.MY_TV.value()) {
                throw new AssertionError("Unexpected speech index " + index);
            }
            return line;
        }

        @Override
        public Command sayEnum(Speech speech, int direction) {
            if (speech != line || direction != TALK_LEFT) {
                throw new AssertionError("Speech lost the control hero's line or direction");
            }
            return hu.norbisquest.nagbase.game.command.Cmd.wrap(() -> actions.add("speak"));
        }

        void assertActions(String... expected) {
            if (!actions.equals(List.of(expected))) {
                throw new AssertionError("Expected " + List.of(expected) + ", got " + actions);
            }
            actions.clear();
        }
    }
}
