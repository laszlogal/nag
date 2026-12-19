package hu.norbisquest.nagbase.game.gui;

import com.google.gwt.resources.client.TextResource;
import hu.norbisquest.nagbase.common.gui.DialogManager;
import hu.norbisquest.nagbase.common.gui.GameGUI;
import hu.norbisquest.nagbase.core.AudioManager;
import hu.norbisquest.nagbase.core.Browser;
import hu.norbisquest.nagbase.game.App;
import hu.norbisquest.nagbase.game.Cursor;
import hu.norbisquest.nagbase.game.Settings;
import hu.norbisquest.nagbase.game.engine.*;
import hu.norbisquest.nagbase.game.target.ItemFactory;
import hu.norbisquest.nagbase.resources.StyleInjector;

import java.util.List;

public abstract class GameBuilder {

    private GameGUI gui;


    private Engine engine;

    public void build(int fps) {
        Browser.addFullscreenChangeListener();
        App.setDefaultMode(getDefaultMode());
        App.setCursor(createCursor());
        App.setSettings(createSettings());
        parseParameters();
        injectStyles();
        App.getInventory().setFactory(getItemFactory());

        AudioManager audioManager = new AudioManager();
        gui = createGui(createDialogManager(), audioManager);
        GameDisplay display = new GameDisplay(effect -> {
            switch (effect) {
                case FADE_IN:
                    App.setRootStyle("fade-in");
                    break;
                case SEAMLESS:
                    App.setRootStyle("screen-visible");
                    break;
                default:
                    throw new IllegalArgumentException(
                            "Unsupported transition effect: " + effect);
            }
        });
        ScreenFactory screenFactory = createScreenFactory(gui, audioManager);
        GameLoop gameLoop = new GameLoop(display, new GwtFrameScheduler(), fps);
        ScreenCoordinator coordinator = new ScreenCoordinator(
                screenFactory,
                display,
                new SettingsScreenStateStore(App.getSettings()),
                new GwtFatalErrorHandler(gui.getContent(), gameLoop, display),
                App.getSettings().getReferer());
        engine = new Engine(gameLoop, display, coordinator);
        engine.addScreenChangeListener(gui);
        coordinator.navigateTo(App.getSettings().getStartId());
    }

    protected abstract Settings createSettings();
    protected abstract DialogManager createDialogManager();
    protected abstract void parseParameters();
    protected abstract Cursor createCursor();
    protected abstract ItemFactory getItemFactory();
    protected abstract App.GameModes getDefaultMode();

    private void injectStyles() {
        for (TextResource css: getCssResources()) {
            StyleInjector.inject(css);
        }
    }

    protected abstract List<TextResource> getCssResources();


    public abstract ScreenFactory createScreenFactory(GameGUI gui, AudioManager audioManager);

    public abstract GameGUI createGui(DialogManager dialogManager, AudioManager audioManager);


    public Engine getEngine() {
        return engine;
    }

    public GameGUI getGui() {
        return gui;
    }
}
