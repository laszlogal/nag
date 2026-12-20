package hu.norbisquest.nagbase.game;

import com.google.gwt.resources.client.DataResource;
import hu.norbisquest.nagbase.core.NAGObject;

import java.util.List;
import java.util.Map;

class Speaker extends NAGObject {
	private Map<Integer, String> lineMap;
	private List<DataResource> audioData;
	private List<String> lines = null;

	Speaker(Map<Integer, String> lines,
			List<DataResource> audioData) {
		this.setLineMap(lines);
		this.setAudioData(audioData);
	}

	public Speech speak(int idx) {
		int index = idx - 1;
		DataResource audio = audioData != null && index >= 0 && index < audioData.size()
				? audioData.get(index) : null;

		if (lines != null) {
			String text = index >= 0 && index < lines.size() ? lines.get(index) : "Bug in lines at " + index;
			if (App.isDebug()) {
				text += "(" + App.getDebugMessage() + ")";
			}
			return new Speech(text, audio);

		}

		return new Speech(lineMap == null ? null : lineMap.get(idx), audio);
	}

	public void setAudioData(List<DataResource> audioData) {
		this.audioData = audioData;
	}

	public void setLineMap(Map<Integer, String> lineMap) {
		this.lineMap = lineMap;
	}

	public List<String> getLines() {
		return lines;
	}

	public void setLines(List<String> lines) {
		this.lines = lines;
	}

	@Override
	public void doDestroy() {
		lineMap = null;
		lines = null;
		audioData = null;
	}
}
