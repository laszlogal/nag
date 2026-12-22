package hu.norbisquest.nq1.client.game.stages;

import com.google.gwt.dom.client.CanvasElement;
import hu.norbisquest.nagbase.common.engine.Command;
import hu.norbisquest.nagbase.common.game.StageFactory;
import hu.norbisquest.nagbase.core.NAGAnimation;
import hu.norbisquest.nagbase.core.NAGAnimation.IAnimationListener;
import hu.norbisquest.nagbase.core.layer.Layer;
import hu.norbisquest.nagbase.game.App;
import hu.norbisquest.nagbase.game.Settings;
import hu.norbisquest.nagbase.game.command.Cmd;
import hu.norbisquest.nagbase.game.command.Cmd.Look;
import hu.norbisquest.nagbase.game.target.HotSpot;
import hu.norbisquest.nagbase.game.walk.WalkPoint;
import hu.norbisquest.nq1.client.NQ1Settings;
import hu.norbisquest.nq1.client.data.bundle.Common;
import hu.norbisquest.nq1.client.data.bundle.Room;
import hu.norbisquest.nq1.client.data.model.InventoryModel;
import hu.norbisquest.nq1.client.data.speech.N01;
import hu.norbisquest.nq1.client.factory.NQ1Ids;
import hu.norbisquest.nq1.client.game.actors.Norbi;
import hu.norbisquest.nq1.client.game.actors.Norbi.Role;
import hu.norbisquest.nq1.client.game.interaction.DrawerInteraction;
import hu.norbisquest.nq1.client.game.interaction.RoomSession;
import hu.norbisquest.nq1.client.game.interaction.RoomSession.Action;
import hu.norbisquest.nq1.client.game.interaction.WardrobeInteraction.Step;

import java.util.ArrayList;
import java.util.List;

public class S01Room extends NQ1Stage {

	private static final int TV_X = 123;
	private static final int TV_Y = 159;
	private NAGAnimation tvProgram;
	private Layer tvLayer;
	private boolean onFloor;
	private RoomSession roomSession;
	private static final int TV_PROGRAM_SPEED = 23;

	private class BooksControl extends NQControl {

		BooksControl() {
			setLabel("WARDROBE");
		}

		@Override
		public List<Command> onExamine(int x, int y) {
			return walkAndSay(N01.BOOKS, N01.DONT_READ_HALF);
		}

		@Override
		public List<Command> onUse(int x, int y) {
			return walkAndSay(Math.random() < 0.5
							? N01.DONT_READ_NOW
							: N01.NO_SECRET_PASS);
		}

		@Override
		public List<Command> onInventory(hu.norbisquest.nagbase.game.target.HotSpot.Id id) {
			return null;
		}
	}

	private class TVControl extends NQControl {
		TVControl() {
			setLabel("TV");
			if (NQ1Settings.get().isTvWatched()) {
				tvProgram = null;
			} else {
				createProgram();
			}
		}

		private void createProgram() {
			tvProgram = new NAGAnimation(Room.Data.tv_program());
			tvProgram.setAnimationSpeed(TV_PROGRAM_SPEED);
			tvProgram.setLoop(false);
			tvProgram.setVisible(false);
			tvProgram.setAnimListener(new IAnimationListener() {

				@Override
				public void onLoop(NAGAnimation animation) {
				}

				@Override
				public void onAnimationEnd(NAGAnimation animation) {
					tvLayer.clear();
                }
			});
			tvLayer = new Layer();
			tvLayer.setZIndex(Layer.Z_FOREGROUND3);
			setLayer("tvLayer", tvLayer);

		}

		@Override
		public List<Command> onExamine(int x, int y) {
			return walkAndSay(N01.MY_TV);
		}

		@Override
		public List<Command> onUse(int x, int y) {
			if (NQ1Settings.get().isTvWatched()) {
				return walkAndSay(N01.NO_TV_NOW);
			}
			Norbi hero = getNorbi();
			return Cmd.list(
					walkAndSay(N01.ANY_INTERESTING),
					walkTo("S"),
					Cmd.wrap(() -> {
						getForeground().setMaskEnable(false);
						tvProgram.start();
						NQ1Settings.get().setTvWatched(true);
					}),
					Cmd.wrap(() -> hero.putTo("SIT")),
					Cmd.wrap(() -> hero.changeAnimation(Norbi.SIT_ON_BED)),
					Cmd.playSfx(Room.INSTANCE.tv_sound()),
					Cmd.wrap(() -> getForeground().setMaskEnable(true)),
					Cmd.wrap(() -> hero.turnTo(Look.FRONT)),
					Cmd.wrap(() -> hero.putTo("S")),
					hero.sayLine(N01.NOTHING));

		}

		@Override
		public List<Command> onInventory(hu.norbisquest.nagbase.game.target.HotSpot.Id id) {
			if (id == InventoryModel.Ids.TOILET_BRUSH) {
				return walkAndSay(N01.NO_REHASH);

			}
			return null;
		}

	}

	private class DeskControl extends NQControl {

		DeskControl() {
			setLabel("E");
		}

		@Override
		public List<Command> onExamine(int x, int y) {
			return commandsFor(roomSession.beginDeskAction(true));
		}

		@Override
		public List<Command> onUse(int x, int y) {
			return commandsFor(roomSession.beginDeskAction(false));
		}

		protected List<Command> commandsFor(Action<DrawerInteraction.Step> action) {
			if (action == null) {
				return List.of();
			}
			Norbi hero = getNorbi();
			List<Command> commands = new ArrayList<>();
			commands.add(walkLabel());
			commands.add(Cmd.wrap(() -> roomSession.arrive(action)));
			for (DrawerInteraction.Step step : action.stepsAfterWalk()) {
				commands.add(switch (step) {
					case WALK_TO_DESK -> throw new IllegalStateException("Desk walk is already queued");
					case FACE_FRONT -> Cmd.wrap(() -> hero.turnTo(Look.FRONT));
					case DESCRIBE_DESK -> hero.sayLine(N01.DESK);
					case SAY_NOTHING_FROM_DESK -> hero.sayLine(N01.NOTHING_FROM_HERE);
					case REACH_FOR_DRAWER -> Cmd.wrap(() -> hero.changeAnimation(Norbi.GRAB_FRONT));
					case PLAY_DRAWER_SOUND -> Cmd.playSfx(Room.INSTANCE.drawer_sound(), false);
					case WAIT_FOR_DRAWER -> Cmd.pause(5);
					case SHOW_DRAWER, HIDE_DRAWER -> Cmd.wrap(() -> {
						if (roomSession.applyDrawerEffect(action, step)) {
							getStageItem(Room.HotSpots.DRAWER).setVisible(roomSession.isDrawerOpen());
						}
					});
					case SAY_WHATS_IN_DRAWER -> hero.sayLine(N01.WHATS_IN_DRAWER);
					case SAY_DRAWER_HAS_CLUTTER -> hero.sayLine(N01.EVERYTHING_I_DONT_NEED);
					case IDENTIFY_PIGGY_BANK_KEY -> hero.sayLine(N01.KEY_FOR_SLEEVE);
					case SAY_TAKE_KEY -> hero.sayLine(N01.TAKE_IT);
					case TAKE_KEY -> Cmd.wrap(() -> {
						if (roomSession.applyDrawerEffect(action, step)) {
							var inventory = App.getInventory();
							inventory.put(inventory.getFactory().createItem(InventoryModel.Ids.SLEEVE_KEY));
						}
					});
					case PLAY_PICKUP_SOUND -> Cmd.playSfx(Common.INSTANCE.take_sfx(), false);
					case WAIT_FOR_PICKUP -> Cmd.pause(10);
					case RESET_INTERACTION_MODE -> Cmd.resetMode();
					case RESTORE_FRONT_POSE -> Cmd.wrap(() -> hero.changeAnimation(Norbi.WALK_FRONT));
				});
			}
			commands.add(Cmd.wrap(() -> roomSession.finishAction(action)));
			return commands;
		}

		@Override
		public List<Command> onInventory(HotSpot.Id id) {
			return null;
		}
	}

	private class DrawerControl extends DeskControl {
		@Override
		public List<Command> onExamine(int x, int y) {
			return commandsFor(roomSession.beginDrawerAction(true, NQ1Settings.get().isSleeveExamined()));
		}

		@Override
		public List<Command> onUse(int x, int y) {
			return commandsFor(roomSession.beginDrawerAction(false, false));
		}
	}

	public S01Room(StageFactory factory) {
		super(factory);
	}

	private void sayIntroSpeech() {
		Norbi hero = getNorbi();
		addCommandList(Cmd.list(
				Cmd.wrap(() -> hero.turnTo(Look.FRONT)),
				hero.sayLine(N01.SZURDI_IN_THE_CLUB),
				hero.sayLine(N01.NEED_GET_MONEY_FOR_FEE)));
	}

	class WardrobeControl extends NQControl {

		WardrobeControl() {
			setLabel("WARDROBE_DOOR");
		}

		@Override
		public List<Command> onExamine(int x, int y) {
			return commandsFor(roomSession.beginWardrobeAction(true));
		}

		@Override
		public List<Command> onUse(int x, int y) {
			return commandsFor(roomSession.beginWardrobeAction(false));
		}

		private List<Command> commandsFor(Action<Step> action) {
			if (action == null) {
				return List.of();
			}
			Norbi hero = getNorbi();
			List<Command> commands = new ArrayList<>();
			commands.add(walkLabel());
			commands.add(Cmd.wrap(() -> roomSession.arrive(action)));
			for (Step step : action.stepsAfterWalk()) {
				commands.add(switch (step) {
					case WALK_TO_WARDROBE -> throw new IllegalStateException("Wardrobe walk is already queued");
					case LOOK_AT_WARDROBE -> lookHotSpot();
					case TURN_LEFT -> Cmd.wrap(() -> hero.turnTo(Look.LEFT));
					case DESCRIBE_BELONGINGS -> hero.sayLine(N01.MY_BELONGINGS);
					case SAY_LETS_SEE -> hero.sayLine(N01.LETS_SEE);
					case SQUAT -> Cmd.wrap(() -> hero.setRole(Role.SQUAT_LEFT));
					case SAY_NOTHING_NEEDED -> hero.sayLine(N01.NOTHING_I_NEED);
					case DESCRIBE_PIGGY_BANK -> hero.sayLine(N01.SLEEVE_WITH_MONEY);
					case SAY_NEED_PIGGY_BANK -> hero.sayLine(N01.NEED_THIS_NOW);
					case PLAY_PICKUP_SOUND -> Cmd.playSfx(Common.INSTANCE.take_sfx(), false);
					case TAKE_PIGGY_BANK -> Cmd.wrap(() -> {
						if (roomSession.applyWardrobeEffect(action, step)) {
							var inventory = App.getInventory();
							inventory.put(inventory.getFactory().createItem(InventoryModel.Ids.SLEEVE));
						}
					});
					case RESTORE_POSE -> Cmd.wrap(hero::restoreRole);
					case PLACE_AT_WARDROBE -> Cmd.wrap(() -> hero.putTo("WARDROBE"));
					case REACH_FOR_DOOR -> Cmd.wrap(() -> hero.changeAnimation(Norbi.GRAB_LEFT));
					case TOGGLE_DOOR -> Cmd.wrap(() -> {
						if (roomSession.applyWardrobeEffect(action, step)) {
							boolean open = roomSession.isWardrobeOpen();
							NQ1Settings.get().setWardrobeOpened(open);
							getStageItem(Room.HotSpots.WARDROBE_DOOR).setVisible(open);
						}
					});
					case PLAY_DOOR_SOUND -> Cmd.playSfx(Room.INSTANCE.wardrobe_sound(), false);
					case PAUSE_AFTER_TOGGLE -> Cmd.pause(5);
					case STAND_FACING_LEFT -> Cmd.wrap(() -> hero.changeAnimation(Norbi.WALK_LEFT));
				});
			}
			commands.add(Cmd.wrap(() -> roomSession.finishAction(action)));
			return commands;
		}

		@Override
		public List<Command> onInventory(hu.norbisquest.nagbase.game.target.HotSpot.Id id) {
			return null;
		}

	}

	private class PosterControl extends NQControl {
		PosterControl() {
			setLabel("TV");
		}

		@Override
		public List<Command> onExamine(int x, int y) {
			Norbi hero = getNorbi();
			return Cmd.list(walkLabel(), lookUp(),
					hero.sayLine(N01.PRISON_BREAK),
					lookFront(), hero.sayLine(N01.HOWTO_ESCAPE));
		}

		@Override
		public List<Command> onUse(int x, int y) {
			return Cmd.list(walkLabel(), lookUp(),
					getNorbi().sayLine(N01.NO_PULL_DOWN));
		}

		@Override
		public List<Command> onInventory(hu.norbisquest.nagbase.game.target.HotSpot.Id id) {
			return null;
		}

	}

	private class DoorControl extends NQControl {

		@Override
		public List<Command> onExamine(int x, int y) {
			return lookAndSay(N01.DOOR);
		}

		@Override
		public List<Command> onUse(int x, int y) {
			if (!onFloor) {
				return lookAndSay(N01.WHY_CLOSE);
			}
			return null;
		}

		@Override
		public List<Command> onInventory(hu.norbisquest.nagbase.game.target.HotSpot.Id id) {
			return null;
		}

	}

	@Override
	protected void onStageReady(boolean isFirst) {
		roomSession = new RoomSession(NQ1Settings.get().isWardrobeOpened(),
				App.getInventory().has(InventoryModel.Ids.SLEEVE),
				getStageItem(Room.HotSpots.DRAWER).isVisible(),
				App.getInventory().has(InventoryModel.Ids.SLEEVE_KEY));
		Norbi hero = getNorbi();
		addCommand(Cmd.wrap(() -> hero.setRole(Role.WALK)));

		if (getReferer() == NQ1Ids.Corridor) {
			addCommand(Cmd.wrap(() -> hero.putTo("Corridor")));
			WalkPoint doorway = getGraph().getVertex("G");
			addCommand(Cmd.walk(hero, (int) doorway.getX(), (int) doorway.getY()));
			walkOnFloor();
		} else {
			addCommand(Cmd.wrap(() -> hero.putTo("S")));
			walkOnCarpet();
		}

		if (isFirst) {
			sayIntroSpeech();
		}
//		addCommand(Cmd.wrap(this::musicOn));
	}

	private void musicOn() {
		getAudioManager().setMusicOn(true);
	}

	@Override
	protected NQControl getHotSpotControl(HotSpot.Id hotSpotId) {
		switch ((Room.HotSpots) hotSpotId) {
		case BED:
			return createLookControl()
					.addExamine(N01.BED)
					.addUse(N01.NO_RELAX);
		case BOOKS:
			return new BooksControl();
		case TV:
			return new TVControl();
		case WARDROBE:
			return new WardrobeControl();
		case BOX:
			return createWalkControl("WARDROBE", Look.UP)
					.addExamine(N01.STORE_EVERYTHING)
					.addUse(N01.NO_TIME_FOR_THIS);
		case DESK:
			return new DeskControl();
		case DOOR:
			return new DoorControl();

		case DRAWER:
			return new DrawerControl();
		case DVD_PLAYER:
			return createWalkControl("TV", Look.UP)
					.addExamine(N01.FOR_MOVIES)
					.addUse(N01.NO_TIME_FOR_MOVIES);

		case PICTURE:
			return createWalkControl("F", Look.UP)
					.addExamine(N01.FUNNY_CHARACTERS)
					.addUse(N01.RIGHT_PLACE);
		case POSTER:
			return new PosterControl();
		case POWERSTRIP:
			return createWalkControl("POWERSTRIP", Look.LEFT)
					.addExamine(N01.POWERSTRIP)
					.addUse(N01.DONT_TOUCH);
		case WARDROBE_DOOR:
		case WARDROBE_INSIDE:
		case WINDOW:
			return createWalkControl("A", Look.LEFT)
					.addExamine(N01.SEE_HALF_TOWN, N01.NOTHING_SPECIAL)
					.addUse(N01.NO_NEED_TO_OPEN);
		default:
			return null;

		}
	}

	@Override
	public void update(double timestamp) {
		super.update(timestamp);

		if (tvProgram != null && tvProgram.tick(timestamp) && tvProgram.isRunning()) {
			tvLayer.clear();
			CanvasElement frame = tvProgram.getCurrentFrame();
			tvLayer.draw(frame, TV_X, TV_Y);
			frame = null;
		}
	}

	@Override
	public void onRegionEnter(String region) {
            super.onRegionEnter(region);

		if (region.equals("G2 - Corridor")) {

			addCommandList(Cmd.fadeOutToScreen(NQ1Ids.Corridor,
					getNavigation(), false));
		}

		if (region.equals("Y2 - F")) {
			walkOnFloor();
		}

	}

	@Override
	public void reload() {
		addCommandList(Cmd.fadeOutToScreen(NQ1Ids.Room,
				getNavigation(), false));
	}

	@Override
	public void onRegionLeave(String region) {
		super.onRegionLeave(region);

		if (region.equals("B - Y") || region.equals("B - Y2")) {
			walkOnFloor();

		} else if (region.equals("F - Y") || region.equals("F - Y2")) {
			walkOnCarpet();
		}
	}

	@Override
    void walkOnFloor() {
		super.walkOnFloor();
		onFloor = true;
	}

	@Override
	public void clearCommands() {
		super.clearCommands();
		if (roomSession != null) {
			roomSession.cancelAction();
		}
	}

	@Override
	public void destroyStage() {
		if (tvProgram != null) {
			tvProgram.destroy();
			tvProgram = null;
			tvLayer.destroy();
			tvLayer = null;
		}
	}

	private void walkOnCarpet() {
		onFloor = false;
		getNorbi().setWalkSfx(
				Room.INSTANCE.walk_carpet1(),
				Room.INSTANCE.walk_carpet2());

	}

	@Override
	public void autoPilot(Settings.AutoPilot state) {
		click(Room.HotSpots.WARDROBE_DOOR);
		App.setMode(App.GameModes.EXAMINE);
		onClick(279, 270); // wardrobe
		App.setMode(App.GameModes.USE);
		click(Room.HotSpots.TV);
	}
}
