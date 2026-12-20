package hu.norbisquest.nqcommon.client.control;

import hu.norbisquest.nagbase.common.engine.Command;
import hu.norbisquest.nagbase.game.target.HotSpot.Id;

import java.util.List;

public abstract class ItemControl extends SimpleControl {

	protected ItemControl() {
		super(null);
	}

	@Override
	public List<Command> onUse(int x, int y) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public List<Command> onInventory(Id id) {
		// TODO Auto-generated method stub
		return null;
	}

}
