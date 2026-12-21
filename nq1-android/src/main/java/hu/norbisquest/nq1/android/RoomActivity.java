package hu.norbisquest.nq1.android;

import android.app.Activity;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.RectF;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.WindowInsets;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;

import hu.norbisquest.nq1.client.game.interaction.WardrobeInteraction;

import java.io.IOException;
import java.io.InputStream;

public final class RoomActivity extends Activity {
    private boolean wardrobeOpen;
    private boolean hasPiggyBank;
    private RoomView room;
    private LinearLayout inventory;
    private TextView inventoryLabel;
    private TextView dialogue;

    @Override
    public void onCreate(Bundle state) {
        super.onCreate(state);
        if (state != null) {
            wardrobeOpen = state.getBoolean("wardrobeOpen");
            hasPiggyBank = state.getBoolean("hasPiggyBank");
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

        RadioGroup mode = new RadioGroup(this);
        mode.setOrientation(RadioGroup.HORIZONTAL);
        mode.setGravity(Gravity.CENTER);
        RadioButton use = modeButton(R.id.use, "Use");
        RadioButton examine = modeButton(R.id.examine, "Examine");
        mode.addView(use);
        mode.addView(examine);
        mode.check(state != null && state.getBoolean("examine") ? R.id.examine : R.id.use);
        mode.setId(R.id.mode);
        content.addView(mode);

        room = new RoomView(this);
        room.wardrobe.setOnClickListener(view ->
                interactWithWardrobe(mode.getCheckedRadioButtonId() == R.id.examine));
        content.addView(room, new LinearLayout.LayoutParams(-1, 0, 1));

        dialogue = new TextView(this);
        dialogue.setId(R.id.dialogue);
        dialogue.setGravity(Gravity.CENTER);
        dialogue.setMinHeight(dp(44));
        dialogue.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        content.addView(dialogue);
        dialogue.setText(state == null ? "" : state.getString("dialogue"));

        inventory = new LinearLayout(this);
        inventory.setOrientation(LinearLayout.HORIZONTAL);
        inventory.setGravity(Gravity.CENTER);
        inventory.setMinimumHeight(dp(48));
        inventoryLabel = new TextView(this);
        inventoryLabel.setId(R.id.inventory);
        inventory.addView(inventoryLabel);
        content.addView(inventory);
        renderInventory();
        room.updateWardrobe();
    }

    private RadioButton modeButton(int id, String label) {
        RadioButton button = new RadioButton(this);
        button.setId(id);
        button.setText(label);
        return button;
    }

    private void interactWithWardrobe(boolean examine) {
        var steps = examine ? WardrobeInteraction.examine(wardrobeOpen, hasPiggyBank)
                : WardrobeInteraction.use();
        for (var step : steps) {
            switch (step) {
                case TOGGLE_DOOR -> {
                    wardrobeOpen = !wardrobeOpen;
                    dialogue.setText(wardrobeOpen ? "You opened the wardrobe." : "You closed the wardrobe.");
                }
                case DESCRIBE_BELONGINGS -> dialogue.setText("My belongings are in there.");
                case SAY_NOTHING_NEEDED -> dialogue.setText("Nothing else I need.");
                case TAKE_PIGGY_BANK -> {
                    hasPiggyBank = true;
                    dialogue.setText("I’ll take the piggy bank.");
                }
                // The prototype presents state changes immediately.
                default -> { }
            }
        }
        room.updateWardrobe();
        renderInventory();
    }

    private void renderInventory() {
        inventoryLabel.setText(hasPiggyBank ? "Inventory · Piggy bank ×1" : "Inventory · Empty");
        if (hasPiggyBank && inventory.findViewById(R.id.piggy_bank) == null) {
            ImageView icon = new ImageView(this);
            icon.setId(R.id.piggy_bank);
            icon.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            icon.setImageBitmap(loadBitmap("malacpersely.png"));
            inventory.addView(icon, 0, new LinearLayout.LayoutParams(dp(36), dp(36)));
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle state) {
        super.onSaveInstanceState(state);
        state.putBoolean("wardrobeOpen", wardrobeOpen);
        state.putBoolean("hasPiggyBank", hasPiggyBank);
        state.putBoolean("examine", ((RadioGroup) findViewById(R.id.mode)).getCheckedRadioButtonId() == R.id.examine);
        state.putString("dialogue", dialogue.getText().toString());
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
        private final RectF scene = new RectF();
        private final Button wardrobe;

        RoomView(Context context) {
            super(context);
            setWillNotDraw(false);
            wardrobe = new Button(context);
            wardrobe.setId(R.id.wardrobe);
            wardrobe.setBackground(null);
            addView(wardrobe);
        }

        void updateWardrobe() {
            wardrobe.setContentDescription(wardrobeOpen ? "Wardrobe, open" : "Wardrobe, closed");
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
        }

        @Override
        protected void onDraw(Canvas canvas) {
            canvas.drawBitmap(background, null, scene, null);
            if (wardrobeOpen) {
                canvas.save();
                canvas.translate(scene.left, scene.top);
                canvas.scale(scene.width() / 640, scene.height() / 400);
                canvas.drawBitmap(openDoor, 249, 236, null);
                canvas.restore();
            }
        }
    }
}
