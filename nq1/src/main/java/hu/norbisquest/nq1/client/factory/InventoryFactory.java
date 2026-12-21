package hu.norbisquest.nq1.client.factory;

import hu.norbisquest.nagbase.common.engine.Command;
import hu.norbisquest.nagbase.game.App;
import hu.norbisquest.nagbase.game.command.Cmd;
import hu.norbisquest.nagbase.game.target.HotSpot;
import hu.norbisquest.nagbase.game.target.HotSpot.Id;
import hu.norbisquest.nagbase.game.target.InventoryItem;
import hu.norbisquest.nagbase.game.target.ItemFactory;
import hu.norbisquest.nagbase.game.target.ItemResource;
import hu.norbisquest.nq1.client.NQ1Settings;
import hu.norbisquest.nq1.client.data.bundle.Inventory;
import hu.norbisquest.nq1.client.data.model.InventoryModel;
import hu.norbisquest.nq1.client.data.model.InventoryModel.Ids;
import hu.norbisquest.nq1.client.data.speech.INV;
import hu.norbisquest.nq1.client.game.actors.Norbi;
import hu.norbisquest.nq1.client.game.interaction.PiggyBankInteraction;
import hu.norbisquest.nqcommon.client.control.ItemControl;

import java.util.ArrayList;
import java.util.List;

public final class InventoryFactory implements ItemFactory {
	private static InventoryFactory INSTANCE = null;

	private InventoryFactory() {

	}

	private static InventoryItem createSleeve() {
		final class SleeveOpenControl extends ItemControl {
			@Override
			public List<Command> onExamine(int x, int y) {
				NQ1Settings settings = NQ1Settings.get();
				return switch (PiggyBankInteraction.examine(settings.isSleeveOpened(),
						App.getInventory().has(Ids.SLEEVE_KEY))) {
					case EMPTY -> sayAll(INV.THERE_WAS_MY_MONEY);
					case LOCKED_WITH_KEY -> sayAll(INV.MY_SLEEVE, INV.NO_CRASH_BUT_KEY);
					case LOCKED_WITHOUT_KEY -> Cmd.list(
							sayAll(INV.MY_SLEEVE, INV.NO_CRASH_BUT_KEY, INV.WONDER_WHERE_IT_IS),
							Cmd.wrap(() -> settings.setSleeveExamined(true)));
				};
			}

			@Override
			public List<Command> onInventory(HotSpot.Id id) {
				NQ1Settings settings = NQ1Settings.get();
				boolean isKey = id == Ids.SLEEVE_KEY;
				return switch (PiggyBankInteraction.useItem(settings.isSleeveOpened(), isKey)) {
					case WRONG_ITEM -> null;
					case ALREADY_OPEN -> sayAll(INV.ALREADY_OPEN);
					case OPENED -> Cmd.list(
							sayAll(INV.OPEN_SESAMI, INV.ONLY_1900HUF, INV.HUNDRED_NEEDED),
							Cmd.wrap(() -> {
								// Recheck after dialogue in case another queued interaction opened it.
								var result = PiggyBankInteraction.useItem(settings.isSleeveOpened(), isKey);
								if (result.getForintsAwarded() > 0) {
									settings.setSleeveOpened(result.isOpened());
									settings.setMoney(result.getForintsAwarded());
									App.getInventory().put(createMoney());
								}
							}),
							Cmd.resetMode());
				};
			}
		}

		InventoryItem item = new InventoryItem(InventoryModel.sleeve());
		item.setControl(new SleeveOpenControl());
		return item;
	}

	private static InventoryItem createSleeveKey() {

		final class SleeveKeyControl extends ItemControl {

			@Override
			public List<Command> onExamine(int x, int y) {
				return sayAll(INV.MY_SLEEVE_KEY);
			}

			@Override
			public List<Command> onInventory(HotSpot.Id id) {
				if (id == InventoryModel.Ids.SLEEVE) {
					return sayAll(INV.WORKS_REVERSE);
				}
				return null;
			}

		}

		InventoryItem item = new InventoryItem(InventoryModel.sleeve_key());
		item.setControl(new SleeveKeyControl());
		return item;
	}

	private static InventoryItem createMoney() {
		final class MoneyControl extends ItemControl {

			private String moneyToString() {
				return "Hajszálpontosan " + NQ1Settings.get().getMoney() + " Forint.";
			}

			@Override
			public List<Command> onExamine(int x, int y) {
				return Cmd.list(
						say(INV.LET_ME_SEE),
						Norbi.say(moneyToString()));

			}

		}

		InventoryItem item = new InventoryItem(InventoryModel.money());
		item.setControl(new MoneyControl());
		return item;
	}

	private static InventoryItem createToiletPaper() {
		return createItemExamineOnly(InventoryModel.toilet_paper(), INV.DONT_FORGET_TO_REPLACE);
	}

	private static InventoryItem createToiletBrush() {
		return createItemExamineOnly(InventoryModel.toilet_brush(), INV.DONT_FORGET_TO_TAKE_HOME);

	}

	private static InventoryItem createToiletChain() {
		return createItemExamineOnly(InventoryModel.toilet_chain(), INV.HOPE_NOBODYS_ON_TOILET_HOME);
	}

	private static InventoryItem createTicket() {
		return createItemExamineOnly(InventoryModel.ticket(), INV.TOO_MUCH_FOR_THIS);
	}

	private static InventoryItem createUsedTicket() {
		return createItemExamineOnly(InventoryModel.used_ticket(), INV.USELESS);
	}

	private static InventoryItem createSandwitch() {
		return createItemExamineOnly(InventoryModel.sandwitch(),
				INV.LOOKS_NEW, INV.DUNNO_WHY_TRASHED);
	}

	private static InventoryItem createCigarette() {
		return createItemExamineOnly(InventoryModel.cigarette(), INV.CIGAR_FROM_ABROAD);
	}

	private static InventoryItem createAlcohol() {
		return createItemExamineOnly(InventoryModel.alcohol(), INV.NONAME_BEER);
	}

	private static InventoryItem createNewspaper() {
		return createItemExamineOnly(InventoryModel.newspaper(),
				INV.DM_EXCLUSIVE, INV.THERE_ARTICLE);

	}

	private static InventoryItem createSnips() {
		return createItemExamineOnly(InventoryModel.snips(), INV.STRONG_SNIPS);
	}

	private static InventoryItem createFuse() {
		return createItemExamineOnly(InventoryModel.fuse(), INV.FUSE_AT_LAST);
	}

	@Override
	public InventoryItem createItem(String name) {
		return createItem(InventoryModel.Ids.valueOf(name));
	}

	@Override
	public void fill() {
		for (InventoryModel.Ids id : InventoryModel.Ids.values()) {
			App.getInventory().put(createItem(id));
		}
	}

	private static InventoryItem createItemExamineOnly(ItemResource resource, INV... lines) {
		InventoryItem item = new InventoryItem(resource);
		item.setControl(new ItemControl() {
			@Override
			public List<Command> onExamine(int x, int y) {
				return sayAll(lines);
			}
		});
		return item;
	}

	private static final class Dialogue {
		private static final String[] LINES = Inventory.INSTANCE.nLines().getText().split("\n");
	}

	private static Command say(INV line) {
		int index = line.value() - 1;
		String text = Dialogue.LINES[index];
		if (App.isDebug()) {
			text += "(" + line + " " + line.value() + ")";
		}
		Norbi norbi = Norbi.get();
		return norbi.sayEnum(text, Inventory.Data.norbi().get(index), norbi.getTalkDirection());
	}

	private static List<Command> sayAll(INV... lines) {
		List<Command> commands = new ArrayList<>();
		for (INV line : lines) {
			commands.add(say(line));
		}
		return commands;
	}

	@Override
	public InventoryItem createItem(Id id) {
		switch ((InventoryModel.Ids) id) {
		case ALCOHOL:
			return createAlcohol();
		case CIGARETTE:
			return createCigarette();
		case FUSE:
			return createFuse();
		case MONEY:
			return createMoney();
		case NEWSPAPER:
			return createNewspaper();
		case SANDWITCH:
			return createSandwitch();
		case SLEEVE:
			return createSleeve();
		case SLEEVE_KEY:
			return createSleeveKey();
		case SNIPS:
			return createSnips();
		case TICKET:
			return createTicket();
		case TOILET_BRUSH:
			return createToiletBrush();
		case TOILET_CHAIN:
			return createToiletChain();
		case TOILET_PAPER:
			return createToiletPaper();
		case USED_TICKET:
			return createUsedTicket();
		default:
			break;

		}
		return null;
	}

	public static ItemFactory get() {
		if (INSTANCE == null) {
			INSTANCE = new InventoryFactory();
		}
		return INSTANCE;
	}
}
