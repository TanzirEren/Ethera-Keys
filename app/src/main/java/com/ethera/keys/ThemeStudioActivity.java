package com.ethera.keys;

import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.Arrays;
import java.util.Comparator;
import java.util.function.IntConsumer;

public class ThemeStudioActivity extends BaseActivity {
    private static final int REQ_PICK = 71;
    private KeyboardTheme cur;
    private KeyboardCanvasView preview;
    private LinearLayout photoRow, colorsBox, presetRow;
    private Prefs p;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        p = Prefs.get(this);
        setupPage("Theme studio", true);
        cur = KeyboardTheme.copy(KeyboardTheme.byId(this, p.s("kbd_theme")));

        // ---- live preview
        preview = new KeyboardCanvasView(this);
        preview.setRowHeightDp(40);
        preview.setLayout(Layouts.build("en", true, false, true));
        preview.setSpaceLabel("Ethera");
        preview.setGlideEnabled(false);
        LinearLayout pv = Ui.section(this, t, body, "Live preview");
        pv.setPadding(0, 0, 0, 0);
        pv.addView(preview, Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        refreshPreview();

        // ---- presets
        LinearLayout ps = Ui.section(this, t, body, "Presets");
        HorizontalScrollView hs = new HorizontalScrollView(this);
        hs.setHorizontalScrollBarEnabled(false);
        presetRow = Ui.row(this);
        hs.addView(presetRow);
        ps.addView(hs);
        buildPresets();

        // ---- colors
        colorsBox = Ui.section(this, t, body, "Colors");
        buildColors();

        // ---- shape
        LinearLayout sh = Ui.section(this, t, body, "Shape & style");
        sh.addView(slider("Corner radius", 0, 20, cur.radius, "dp", v -> { cur.radius = v; changed(); }));
        sh.addView(slider("Key gap", 0, 8, cur.gap, "dp", v -> { cur.gap = v; changed(); }));
        sh.addView(slider("Border width", 0, 30, cur.borderW, "/10", v -> { cur.borderW = v; changed(); }));
        sh.addView(slider("Key opacity", 10, 100, cur.alpha, "%", v -> { cur.alpha = v; changed(); }));
        sh.addView(slider("Letter size", 12, 28, (int) cur.textSp, "sp", v -> { cur.textSp = v; changed(); }));
        sh.addView(slider("Key shadow", 0, 8, cur.shadow, "", v -> { cur.shadow = v; changed(); }));

        // ---- photos
        LinearLayout ph = Ui.section(this, t, body, "Photo background");
        ph.addView(slider("Photo dimming", 0, 90, cur.dim, "%", v -> { cur.dim = v; changed(); }));
        HorizontalScrollView hp = new HorizontalScrollView(this);
        hp.setHorizontalScrollBarEnabled(false);
        photoRow = Ui.row(this);
        hp.addView(photoRow);
        ph.addView(hp);
        ph.addView(Ui.action(this, t, "Add photo from gallery", "Saved privately on this device", R.drawable.ic_image, false, () -> {
            Intent i = new Intent(Intent.ACTION_GET_CONTENT);
            i.setType("image/*");
            startActivityForResult(i, REQ_PICK);
        }));
        ph.addView(Ui.action(this, t, "Remove photo background", null, R.drawable.ic_close, false, () -> {
            cur.useImage = false;
            changed();
        }));
        buildPhotos();
        body.addView(hint("Every change is applied to the keyboard right away. Tap a preset to switch back."));
    }

    private View slider(String title, int min, int max, int val, String unit, IntConsumer cb) {
        LinearLayout r = Ui.col(this);
        r.setPadding(0, Ui.dp(this, 6), 0, Ui.dp(this, 6));
        LinearLayout h = Ui.row(this);
        h.addView(Ui.tv(this, title, 15, t.text, false), Ui.weight(1));
        final TextView v = Ui.tv(this, val + unit, 13, t.accent, true);
        h.addView(v);
        r.addView(h);
        r.addView(Ui.seek(this, t, max - min, Math.max(0, val - min), pr -> {
            v.setText((pr + min) + unit);
            cb.accept(pr + min);
        }));
        return r;
    }

    private void refreshPreview() {
        Bitmap bmp = null;
        if (cur.useImage) bmp = loadBg();
        preview.setTheme(cur, bmp);
    }

    private Bitmap loadBg() {
        String path = p.s("bg_photo");
        if (path.isEmpty() || !new File(path).exists()) return null;
        BitmapFactory.Options o = new BitmapFactory.Options();
        o.inSampleSize = 2;
        return BitmapFactory.decodeFile(path, o);
    }

    /** Any manual edit turns the theme into "My Theme" and applies it. */
    private void changed() {
        cur.id = "custom";
        cur.name = "My Theme";
        cur.derive();
        KeyboardTheme.saveCustom(this, cur);
        p.put("kbd_theme", "custom");
        refreshPreview();
        buildPresets();
    }

    private void buildPresets() {
        presetRow.removeAllViews();
        java.util.List<KeyboardTheme> all = new java.util.ArrayList<>(KeyboardTheme.presets());
        all.add(KeyboardTheme.custom(this));
        for (final KeyboardTheme k : all) {
            boolean on = p.s("kbd_theme").equals(k.id);
            TextView c = Ui.tv(this, k.name, 13, k.text | 0xFF000000, true);
            c.setPadding(Ui.dp(this, 14), Ui.dp(this, 10), Ui.dp(this, 14), Ui.dp(this, 10));
            c.setBackground(Ui.outline(this, KeyboardTheme.blend(k.bg1, k.bg2, 0.5f) | 0xFF000000, on ? t.accent : 0x33888888, 14, on ? 2.5f : 1));
            c.setOnClickListener(v -> {
                p.put("kbd_theme", k.id);
                cur = KeyboardTheme.copy(KeyboardTheme.byId(this, k.id));
                refreshPreview();
                buildPresets();
                buildColors();
            });
            LinearLayout.LayoutParams lp = Ui.lp(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.rightMargin = Ui.dp(this, 8);
            presetRow.addView(c, lp);
        }
    }

    private void buildColors() {
        colorsBox.removeAllViews();
        addColor("Background (top)", cur.bg1, c -> cur.bg1 = c);
        addColor("Background (bottom)", cur.bg2, c -> cur.bg2 = c);
        addColor("Keys", cur.key, c -> cur.key = c);
        addColor("Special keys", cur.special, c -> cur.special = c);
        addColor("Text", cur.text, c -> cur.text = c);
        addColor("Accent (enter, shift, selection)", cur.accent, c -> cur.accent = c);
        addColor("Border", cur.border, c -> cur.border = c);
    }

    private void addColor(String title, int color, IntConsumer set) {
        LinearLayout r = Ui.row(this);
        r.setPadding(0, Ui.dp(this, 9), 0, Ui.dp(this, 9));
        r.addView(Ui.tv(this, title, 15, t.text, false), Ui.weight(1));
        View sw = new View(this);
        sw.setBackground(Ui.outline(this, color | 0xFF000000, t.sub, 8, 1));
        r.addView(sw, Ui.lp(Ui.dp(this, 44), Ui.dp(this, 26)));
        r.setOnClickListener(v -> Ui.colorPicker(this, t, title, color, c -> {
            set.accept(c);
            changed();
            buildColors();
        }));
        colorsBox.addView(r);
    }

    private File photosDir() {
        File d = new File(getFilesDir(), "photos");
        d.mkdirs();
        return d;
    }

    private void buildPhotos() {
        photoRow.removeAllViews();
        File[] fs = photosDir().listFiles();
        if (fs == null || fs.length == 0) {
            photoRow.addView(Ui.tv(this, "No photos yet", 13, t.sub, false));
            return;
        }
        Arrays.sort(fs, Comparator.comparingLong(File::lastModified).reversed());
        for (final File f : fs) {
            ImageView iv = new ImageView(this);
            iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inSampleSize = 8;
            iv.setImageBitmap(BitmapFactory.decodeFile(f.getAbsolutePath(), o));
            boolean on = f.getAbsolutePath().equals(p.s("bg_photo"));
            iv.setBackground(Ui.outline(this, 0, on ? t.accent : 0x00000000, 10, 3));
            iv.setPadding(Ui.dp(this, 2), Ui.dp(this, 2), Ui.dp(this, 2), Ui.dp(this, 2));
            iv.setOnClickListener(v -> {
                p.put("bg_photo", f.getAbsolutePath());
                cur.useImage = true;
                changed();
                buildPhotos();
            });
            iv.setOnLongClickListener(v -> {
                Ui.confirm(this, "Delete photo?", "It will be removed from this device.", () -> {
                    if (f.getAbsolutePath().equals(p.s("bg_photo"))) { p.put("bg_photo", ""); cur.useImage = false; changed(); }
                    f.delete();
                    buildPhotos();
                });
                return true;
            });
            LinearLayout.LayoutParams lp = Ui.lp(Ui.dp(this, 76), Ui.dp(this, 76));
            lp.rightMargin = Ui.dp(this, 8);
            photoRow.addView(iv, lp);
        }
    }

    @Override
    protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req != REQ_PICK || res != RESULT_OK || data == null || data.getData() == null) return;
        try {
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inJustDecodeBounds = true;
            try (InputStream in = getContentResolver().openInputStream(data.getData())) { BitmapFactory.decodeStream(in, null, o); }
            int s = 1;
            while (o.outWidth / s > 1200) s *= 2;
            o = new BitmapFactory.Options();
            o.inSampleSize = s;
            Bitmap bmp;
            try (InputStream in = getContentResolver().openInputStream(data.getData())) { bmp = BitmapFactory.decodeStream(in, null, o); }
            if (bmp == null) { Ui.toast(this, "Could not read that image"); return; }
            File out = new File(photosDir(), "ph_" + System.currentTimeMillis() + ".jpg");
            try (FileOutputStream fo = new FileOutputStream(out)) { bmp.compress(Bitmap.CompressFormat.JPEG, 86, fo); }
            p.put("bg_photo", out.getAbsolutePath());
            cur.useImage = true;
            changed();
            buildPhotos();
            Ui.toast(this, "Photo saved & applied");
        } catch (Exception e) {
            Ui.toast(this, "Could not save the photo");
        }
    }
}
