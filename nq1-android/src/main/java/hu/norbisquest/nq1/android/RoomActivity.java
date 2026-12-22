package hu.norbisquest.nq1.android;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.app.Activity;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PathMeasure;
import android.graphics.RectF;
import android.graphics.drawable.BitmapDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.WindowInsets;
import android.view.animation.LinearInterpolator;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;

import hu.norbisquest.nq1.client.game.interaction.DrawerInteraction;
import hu.norbisquest.nq1.client.game.interaction.PiggyBankInteraction;
import hu.norbisquest.nq1.client.game.interaction.RoomSession;
import hu.norbisquest.nq1.client.game.interaction.RoomSession.Action;
import hu.norbisquest.nq1.client.game.interaction.WardrobeInteraction;

import java.io.IOException;
import java.io.InputStream;

public final class RoomActivity extends Activity {
    // Foot positions use the original 640 × 400 Room walk coordinates.
    private static final int CARPET_Y = 340;
    private static final int DESK_APPROACH_X = 400;
    private static final int WARDROBE_X = 350;
    private static final int DESK_X = 532;
    private static final int DESK_Y = 380;
    private static final int WALK_FRAME_MS = 85;

    private int norbiX = 280;
    private int norbiY = CARPET_Y;
    private ValueAnimator walk;
    private RoomSession roomSession;
    private boolean piggyBankExamined;
    private boolean piggyBankOpen;
    private boolean keySelected;
    private int forints;
    private RoomView room;
    private RadioGroup mode;
    private Button piggyBank;
    private Button key;
    private TextView money;
    private TextView inventoryLabel;
    private TextView dialogue;

    @Override
    public void onCreate(Bundle state) {
        super.onCreate(state);
        roomSession = new RoomSession(state != null && state.getBoolean("wardrobeOpen"),
                state != null && state.getBoolean("hasPiggyBank"),
                state != null && state.getBoolean("drawerOpen"),
                state != null && state.getBoolean("hasKey"));
        if (state != null) {
            piggyBankExamined = state.getBoolean("piggyBankExamined");
            piggyBankOpen = state.getBoolean("piggyBankOpen");
            keySelected = state.getBoolean("keySelected");
            forints = state.getInt("forints");
            norbiX = state.getInt("norbiX", norbiX);
            norbiY = state.getInt("norbiY", norbiY);
        }

        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setBackgroundColor(0xff211d18);
        content.setOnApplyWindowInsetsListener((view, insets) -> {
            var bars = insets.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });
        setContentView(content);

        mode = new RadioGroup(this);
        mode.setOrientation(RadioGroup.HORIZONTAL);
        mode.setGravity(Gravity.CENTER);
        RadioButton use = modeButton(R.id.use, "Use");
        RadioButton examine = modeButton(R.id.examine, "Examine");
        mode.addView(use);
        mode.addView(examine);
        mode.check(state != null && state.getBoolean("examine") ? R.id.examine : R.id.use);
        mode.setId(R.id.mode);
        mode.setOnCheckedChangeListener((group, checkedId) -> {
            keySelected = false;
            renderInventory();
        });
        content.addView(mode);

        room = new RoomView(this);
        room.wardrobe.setOnClickListener(view -> interactWithWardrobe(isExamining()));
        room.desk.setOnClickListener(view -> interactWithDrawer(false));
        room.drawer.setOnClickListener(view -> interactWithDrawer(true));
        content.addView(room, new LinearLayout.LayoutParams(-1, 0, 1));

        dialogue = new TextView(this);
        dialogue.setId(R.id.dialogue);
        dialogue.setGravity(Gravity.CENTER);
        dialogue.setMinHeight(dp(44));
        dialogue.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        content.addView(dialogue);
        dialogue.setText(state == null ? "" : state.getString("dialogue"));

        inventoryLabel = new TextView(this);
        inventoryLabel.setId(R.id.inventory);
        inventoryLabel.setGravity(Gravity.CENTER);
        content.addView(inventoryLabel);

        LinearLayout inventory = new LinearLayout(this);
        inventory.setOrientation(LinearLayout.HORIZONTAL);
        inventory.setGravity(Gravity.CENTER);
        inventory.setMinimumHeight(dp(48));
        piggyBank = inventoryButton(R.id.piggy_bank, "Piggy bank", "malacpersely.png");
        piggyBank.setOnClickListener(view -> interactWithPiggyBank());
        inventory.addView(piggyBank);
        key = inventoryButton(R.id.piggy_bank_key, "Key", "kulcs.png");
        key.setOnClickListener(view -> {
            if (walk != null) {
                return;
            }
            mode.check(R.id.use);
            keySelected = !keySelected;
            dialogue.setText(keySelected ? "Tap the piggy bank to use the key." : "");
            renderInventory();
        });
        inventory.addView(key);
        money = new TextView(this);
        money.setId(R.id.money);
        money.setGravity(Gravity.CENTER);
        content.addView(money);
        content.addView(inventory);
        renderInventory();
        room.updateHotspots();
    }

    private boolean isExamining() {
        return mode.getCheckedRadioButtonId() == R.id.examine;
    }

    private Button inventoryButton(int id, String label, String image) {
        Button button = new Button(this);
        button.setId(id);
        button.setText(label);
        var icon = new BitmapDrawable(getResources(), loadBitmap(image));
        icon.setBounds(0, 0, dp(24), dp(24));
        button.setCompoundDrawablesRelative(icon, null, null, null);
        button.setCompoundDrawablePadding(dp(6));
        return button;
    }

    private RadioButton modeButton(int id, String label) {
        RadioButton button = new RadioButton(this);
        button.setId(id);
        button.setText(label);
        return button;
    }

    private void interactWithWardrobe(boolean examine) {
        Action<WardrobeInteraction.Step> action = roomSession.beginWardrobeAction(examine);
        if (action == null) {
            return;
        }
        walkThen(WARDROBE_X, CARPET_Y, () -> applyWardrobeSteps(action));
    }

    private void applyWardrobeSteps(Action<WardrobeInteraction.Step> action) {
        roomSession.arrive(action);
        for (var step : action.stepsAfterWalk()) {
            switch (step) {
                case TOGGLE_DOOR -> {
                    if (roomSession.applyWardrobeEffect(action, step)) {
                        dialogue.setText(roomSession.isWardrobeOpen()
                                ? "You opened the wardrobe." : "You closed the wardrobe.");
                    }
                }
                case DESCRIBE_BELONGINGS -> dialogue.setText("My belongings are in there.");
                case SAY_NOTHING_NEEDED -> dialogue.setText("Nothing else I need.");
                case TAKE_PIGGY_BANK -> {
                    if (roomSession.applyWardrobeEffect(action, step)) {
                        dialogue.setText("I’ll take the piggy bank.");
                    }
                }
                // Walking has completed. Poses and sound do not change the puzzle state.
                default -> { }
            }
        }
        roomSession.finishAction(action);
        room.updateHotspots();
        renderInventory();
    }

    private void interactWithDrawer(boolean tappedDrawer) {
        var action = tappedDrawer
                ? roomSession.beginDrawerAction(isExamining(), piggyBankExamined)
                : roomSession.beginDeskAction(isExamining());
        if (action != null) {
            walkThen(DESK_X, DESK_Y, () -> applyDrawerSteps(action));
        }
    }

    private void applyDrawerSteps(Action<DrawerInteraction.Step> action) {
        roomSession.arrive(action);
        for (var step : action.stepsAfterWalk()) {
            switch (step) {
                case DESCRIBE_DESK -> dialogue.setText("My desk.");
                case SAY_NOTHING_FROM_DESK -> dialogue.setText("I don’t need anything from the desk.");
                case SHOW_DRAWER -> {
                    if (roomSession.applyDrawerEffect(action, step)) {
                        dialogue.setText("You opened the drawer.");
                    }
                }
                case HIDE_DRAWER -> {
                    if (roomSession.applyDrawerEffect(action, step)) {
                        dialogue.setText("You closed the drawer.");
                    }
                }
                case SAY_DRAWER_HAS_CLUTTER -> dialogue.setText("Just clutter in here.");
                case TAKE_KEY -> {
                    if (roomSession.applyDrawerEffect(action, step)) {
                        dialogue.setText("I found the piggy bank key.");
                    }
                }
                case RESET_INTERACTION_MODE -> mode.check(R.id.use);
                default -> { }
            }
        }
        roomSession.finishAction(action);
        room.updateHotspots();
        renderInventory();
    }

    private void interactWithPiggyBank() {
        if (walk != null) {
            return;
        }
        if (keySelected) {
            var result = PiggyBankInteraction.useItem(piggyBankOpen, true);
            piggyBankOpen = result.isOpened();
            forints += result.getForintsAwarded();
            keySelected = false;
            dialogue.setText(result == PiggyBankInteraction.UseResult.OPENED
                    ? "The piggy bank contained 1,900 forints." : "The piggy bank is already open.");
        } else if (isExamining()) {
            switch (PiggyBankInteraction.examine(piggyBankOpen, roomSession.hasKey())) {
                case EMPTY -> dialogue.setText("That’s where I kept my money.");
                case LOCKED_WITH_KEY -> dialogue.setText("The key should open it.");
                case LOCKED_WITHOUT_KEY -> {
                    piggyBankExamined = true;
                    dialogue.setText("I wonder where the key is.");
                }
            }
        } else {
            dialogue.setText(piggyBankOpen ? "The piggy bank is already open." : "The piggy bank needs a key.");
        }
        renderInventory();
    }

    private void walkThen(int targetX, int targetY, Runnable onArrival) {
        if (norbiX == targetX && norbiY == targetY) {
            onArrival.run();
            return;
        }

        Path route = new Path();
        route.moveTo(norbiX, norbiY);
        if (norbiY != CARPET_Y || targetY != CARPET_Y) {
            route.lineTo(DESK_APPROACH_X, CARPET_Y);
        }
        route.lineTo(targetX, targetY);
        var path = new PathMeasure(route, false);
        float distance = path.getLength();
        float[] position = new float[2];
        float[] direction = new float[2];
        ValueAnimator animation = ValueAnimator.ofFloat(0, distance);
        animation.setDuration(Math.max(350, Math.round(distance * 5)));
        animation.setInterpolator(new LinearInterpolator());
        animation.addUpdateListener(frame -> {
            path.getPosTan((float) frame.getAnimatedValue(), position, direction);
            room.drawNorbiAt(position[0], position[1], direction[0] < 0,
                    (int) (frame.getCurrentPlayTime() / WALK_FRAME_MS));
        });
        animation.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator ended) {
                norbiX = targetX;
                norbiY = targetY;
                room.drawNorbiAt(norbiX, norbiY, false, -1);
                walk = null;
                onArrival.run();
                setModeEnabled(true);
            }
        });
        walk = animation;
        setModeEnabled(false);
        dialogue.setText("Norbi is walking…");
        animation.start();
    }

    private void setModeEnabled(boolean enabled) {
        findViewById(R.id.use).setEnabled(enabled);
        findViewById(R.id.examine).setEnabled(enabled);
    }

    private void renderInventory() {
        inventoryLabel.setText(roomSession.hasPiggyBank() ? "Inventory · Piggy bank ×1" : "Inventory · Empty");
        piggyBank.setVisibility(roomSession.hasPiggyBank() ? View.VISIBLE : View.GONE);
        key.setVisibility(roomSession.hasKey() ? View.VISIBLE : View.GONE);
        key.setText(keySelected ? "Key selected" : "Key");
        money.setText(java.text.NumberFormat.getIntegerInstance(java.util.Locale.US).format(forints) + " forints");
    }

    @Override
    protected void onSaveInstanceState(Bundle state) {
        super.onSaveInstanceState(state);
        state.putBoolean("wardrobeOpen", roomSession.isWardrobeOpen());
        state.putBoolean("hasPiggyBank", roomSession.hasPiggyBank());
        state.putBoolean("drawerOpen", roomSession.isDrawerOpen());
        state.putBoolean("piggyBankExamined", piggyBankExamined);
        state.putBoolean("hasKey", roomSession.hasKey());
        state.putBoolean("piggyBankOpen", piggyBankOpen);
        state.putBoolean("keySelected", keySelected);
        state.putInt("forints", forints);
        state.putBoolean("examine", isExamining());
        state.putString("dialogue", walk == null ? dialogue.getText().toString() : "");
        state.putInt("norbiX", norbiX);
        state.putInt("norbiY", norbiY);
    }

    @Override
    protected void onDestroy() {
        roomSession.cancelAction();
        if (walk != null) {
            walk.removeAllListeners();
            walk.removeAllUpdateListeners();
            walk.cancel();
            walk = null;
        }
        super.onDestroy();
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private Bitmap loadBitmap(String name) {
        try (InputStream stream = getAssets().open(name)) {
            Bitmap bitmap = BitmapFactory.decodeStream(stream);
            if (bitmap == null) {
                throw new IOException("Unable to decode image");
            }
            return bitmap;
        } catch (IOException error) {
            throw new IllegalStateException("Cannot load Room asset " + name, error);
        }
    }

    private final class RoomView extends FrameLayout {
        private final Bitmap background = loadBitmap("S01_room.png");
        private final Bitmap openDoor = loadBitmap("szekrenyajto.png");
        private final Bitmap openDrawer = loadBitmap("01_fiok1.png");
        private final Bitmap idle = loadBitmap("norbi/1.png");
        private final Bitmap[] walkRight = walkFrames(15);
        private final Bitmap[] walkLeft = walkFrames(22);
        private final Paint spritePaint = new Paint(Paint.FILTER_BITMAP_FLAG);
        private final RectF spriteBounds = new RectF();
        private final RectF scene = new RectF();
        private Bitmap norbi = idle;
        private float footX = norbiX;
        private float footY = norbiY;
        private final Button wardrobe;
        private final Button desk;
        private final Button drawer;

        RoomView(Context context) {
            super(context);
            setWillNotDraw(false);
            wardrobe = hotspot(R.id.wardrobe, "Wardrobe");
            desk = hotspot(R.id.desk, "Desk");
            drawer = hotspot(R.id.drawer, "Drawer, open");
        }

        private Bitmap[] walkFrames(int first) {
            Bitmap[] frames = new Bitmap[7];
            for (int i = 0; i < frames.length; i++) {
                frames[i] = loadBitmap("norbi/" + (first + i) + ".png");
            }
            return frames;
        }

        void drawNorbiAt(float x, float y, boolean left, int frame) {
            footX = x;
            footY = y;
            Bitmap[] frames = left ? walkLeft : walkRight;
            norbi = frame < 0 ? idle : frames[frame % frames.length];
            invalidate();
        }

        private Button hotspot(int id, String description) {
            Button button = new Button(getContext());
            button.setId(id);
            button.setContentDescription(description);
            button.setBackground(null);
            addView(button);
            return button;
        }

        void updateHotspots() {
            wardrobe.setContentDescription(roomSession.isWardrobeOpen() ? "Wardrobe, open" : "Wardrobe, closed");
            drawer.setVisibility(roomSession.isDrawerOpen() ? View.VISIBLE : View.GONE);
            invalidate();
        }

        @Override
        protected void onLayout(boolean changed, int left, int top, int right, int bottom) {
            float scale = Math.min(getWidth() / 640f, getHeight() / 400f);
            float x = (getWidth() - 640 * scale) / 2;
            float y = (getHeight() - 400 * scale) / 2;
            scene.set(x, y, x + 640 * scale, y + 400 * scale);
            wardrobe.layout(Math.round(x + 244 * scale), Math.round(y + 32 * scale),
                    Math.round(x + 387 * scale), Math.round(y + 326 * scale));
            desk.layout(Math.round(x + 487 * scale), Math.round(y + 271 * scale),
                    Math.round(x + 640 * scale), Math.round(y + 345 * scale));
            drawer.layout(Math.round(x + 499 * scale), Math.round(y + 273 * scale),
                    Math.round(x + 536 * scale), Math.round(y + 327 * scale));
        }

        @Override
        protected void onDraw(Canvas canvas) {
            canvas.drawBitmap(background, null, scene, null);
            canvas.save();
            canvas.translate(scene.left, scene.top);
            canvas.scale(scene.width() / 640, scene.height() / 400);
            if (roomSession.isWardrobeOpen()) {
                canvas.drawBitmap(openDoor, 249, 236, null);
            }
            if (roomSession.isDrawerOpen()) {
                canvas.drawBitmap(openDrawer, 499, 273, null);
            }
            float halfWidth = norbi.getWidth() / 2f;
            spriteBounds.set(footX - halfWidth, footY - norbi.getHeight(), footX + halfWidth, footY);
            canvas.drawBitmap(norbi, null, spriteBounds, spritePaint);
            canvas.restore();
        }
    }
}
