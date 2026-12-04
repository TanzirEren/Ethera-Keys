package com.ethera.keys;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.inputmethodservice.InputMethodService;
import android.media.AudioManager;
import android.os.Vibrator;
import android.os.VibrationEffect;
import android.text.InputType;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputConnection;
import android.view.inputmethod.InputMethodManager;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Ethera Keys input method service. */
public class EtheraIME extends InputMethodService implements KeyboardCanvasView.Listener {

    public static EtheraIME instance;
    public static String pendingVoice;

    static final int M_NORMAL = 0, M_NUMBER = 1, M_PHONE = 2, M_EMAIL = 3, M_URL = 4, M_PASSWORD = 5;

    Prefs p;
    SuggestionEngine eng;
    KeyboardTheme theme;
    Bitmap bgBitmap;
    String bgBitmapPath = "";

    // views
    LinearLayout root, stripBar, sugRow, toolbar, notePad;
    HorizontalScrollView toolbarScroll;
    ImageView btnToolbar;
    TextView[] sug = new TextView[3];
    View[] sugDiv = new View[2];
    FrameLayout content, kbdHolder;
    KeyboardCanvasView kbd;
    LinearLayout sideBtns;
    TextView noteText, noteTitle;
    ScrollView noteScroll;
    View currentPanel;
    List<ImageView> toolIcons = new ArrayList<>();
    ImageView ghostIcon;

    // state
    int fieldMode = M_NORMAL;
    boolean noSugFlag;
    boolean privateField;
    List<String> langs = new ArrayList<>();
    String curLang = "en";
    String layoutMode = "abc";
    int bnPage = 0;
    int shift = 0;
    boolean autoShifted;
    long lastShiftTap;
    boolean toolbarOpen;
    boolean selectMode;
    boolean spaceAfterSugg;
    String[] lastCorrection;
    List<String> glideAlts;
    String glideCommitted;
    String[] slotText = new String[3];
    boolean[] slotClip = new boolean[3];
    String lastClip = "";
    long lastClipTime;
    int lastPanelH;

    // note mode
    boolean noteMode;
    StringBuilder noteDraft = new StringBuilder();
    long editingNoteId;

    ClipboardManager cm;
    SharedPreferences.OnSharedPreferenceChangeListener prefL;

    // ================================================================= lifecycle
    @Override
    public void onCreate() {
        super.onCreate();
        instance = this;
        p = Prefs.get(this);
        eng = new SuggestionEngine(this);
        cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
        if (cm != null) cm.addPrimaryClipChangedListener(this::onClipChanged);
        prefL = (sp, key) -> onPrefChanged(key);
        p.sp.registerOnSharedPreferenceChangeListener(prefL);
    }

    @Override
    public void onDestroy() {
        if (p != null && prefL != null) p.sp.unregisterOnSharedPreferenceChangeListener(prefL);
        if (eng != null) eng.save();
        if (instance == this) instance = null;
        super.onDestroy();
    }

    @Override
    public boolean onEvaluateFullscreenMode() { return false; }

    @Override
    public View onCreateInputView() {
        buildViews();
        applyTheme();
        applyLayoutPrefs();
        return root;
    }

    @Override
    public void onStartInputView(EditorInfo info, boolean restarting) {
        super.onStartInputView(info, restarting);
        detectField(info);
        refreshLangs();
        layoutMode = "abc";
        bnPage = 0;
        if (noteMode && !restarting) exitNoteMode();
        shift = 0;
        autoShifted = false;
        closePanelSilently();
        showKeyboard();
        updateAutoShift();
        updateSuggestions();
        if (pendingVoice != null) {
            String v = pendingVoice;
            pendingVoice = null;
            commit(v + " ");
            afterEdit();
        }
    }

    @Override
    public void onFinishInputView(boolean finishingInput) {
        super.onFinishInputView(finishingInput);
        if (eng != null) eng.save();
    }

    @Override
    public void onUpdateSelection(int os, int oe, int ns, int ne, int cs, int ce) {
        super.onUpdateSelection(os, oe, ns, ne, cs, ce);
        if (!noteMode && kbd != null) {
            updateAutoShift();
            updateSuggestions();
        }
    }

    private void onPrefChanged(String key) {
        if (root == null || key == null) return;
        switch (key) {
            case "kbd_theme": case "custom_theme": case "bg_photo":
                applyTheme(); break;
            case "kbd_height": case "one_hand": case "bottom_pad": case "show_strip": case "key_text_scale":
                applyLayoutPrefs(); break;
            case "lang_en": case "lang_bl": case "lang_bn": case "lang_ar": case "default_lang":
                refreshLangs();
                if (key.equals("default_lang") && langs.contains(p.s("default_lang"))) { curLang = p.s("default_lang"); layoutMode = "abc"; bnPage = 0; }
                showKeyboard(); updateSuggestions(); break;
            case "number_row": case "bangla_digits": case "show_globe": case "space_lang": case "glide":
                showKeyboard(); break;
            default:
                if (key.equals("incognito") && ghostIcon != null) tintToolbar();
        }
    }

    // ================================================================= views
    private int dp(float v) { return Ui.dp(this, v); }

    private void buildViews() {
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setClipChildren(false);
        root.setClipToPadding(false);

        // ---- strip
        stripBar = new LinearLayout(this);
        stripBar.setOrientation(LinearLayout.HORIZONTAL);
        stripBar.setGravity(Gravity.CENTER_VERTICAL);
        btnToolbar = new ImageView(this);
        btnToolbar.setImageResource(R.drawable.ic_chevron_right);
        btnToolbar.setPadding(dp(10), dp(10), dp(10), dp(10));
        btnToolbar.setOnClickListener(v -> toggleToolbar());
        stripBar.addView(btnToolbar, new LinearLayout.LayoutParams(dp(40), dp(38)));
        FrameLayout stripFrame = new FrameLayout(this);
        sugRow = new LinearLayout(this);
        sugRow.setOrientation(LinearLayout.HORIZONTAL);
        sugRow.setGravity(Gravity.CENTER_VERTICAL);
        for (int i = 0; i < 3; i++) {
            final int idx = i;
            TextView t = new TextView(this);
            t.setGravity(Gravity.CENTER);
            t.setSingleLine(true);
            t.setEllipsize(TextUtils.TruncateAt.END);
            t.setTextSize(15);
            t.setPadding(dp(6), 0, dp(6), 0);
            t.setOnClickListener(v -> onSuggestionClick(idx));
            sug[i] = t;
            sugRow.addView(t, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f));
            if (i < 2) {
                View d = new View(this);
                sugDiv[i] = d;
                LinearLayout.LayoutParams dl = new LinearLayout.LayoutParams(dp(1), dp(18));
                sugRow.addView(d, dl);
            }
        }
        stripFrame.addView(sugRow, new FrameLayout.LayoutParams(-1, -1));
        toolbarScroll = new HorizontalScrollView(this);
        toolbarScroll.setHorizontalScrollBarEnabled(false);
        toolbar = new LinearLayout(this);
        toolbar.setOrientation(LinearLayout.HORIZONTAL);
        toolbar.setGravity(Gravity.CENTER_VERTICAL);
        toolbarScroll.addView(toolbar, new FrameLayout.LayoutParams(-2, -1));
        toolbarScroll.setVisibility(View.GONE);
        stripFrame.addView(toolbarScroll, new FrameLayout.LayoutParams(-1, -1));
        stripBar.addView(stripFrame, new LinearLayout.LayoutParams(0, dp(38), 1f));
        root.addView(stripBar, new LinearLayout.LayoutParams(-1, dp(38)));
        buildToolbar();

        // ---- note pad
        notePad = new LinearLayout(this);
        notePad.setOrientation(LinearLayout.VERTICAL);
        notePad.setPadding(dp(10), dp(6), dp(10), dp(6));
        notePad.setVisibility(View.GONE);
        LinearLayout nh = new LinearLayout(this);
        nh.setGravity(Gravity.CENTER_VERTICAL);
        noteTitle = new TextView(this);
        noteTitle.setTextSize(12);
        noteTitle.setTypeface(noteTitle.getTypeface(), android.graphics.Typeface.BOLD);
        nh.addView(noteTitle, new LinearLayout.LayoutParams(0, -2, 1f));
        notePad.addView(nh);
        noteScroll = new ScrollView(this);
        noteText = new TextView(this);
        noteText.setTextSize(15);
        noteText.setPadding(dp(8), dp(6), dp(8), dp(6));
        noteScroll.addView(noteText);
        notePad.addView(noteScroll, new LinearLayout.LayoutParams(-1, dp(64)));
        LinearLayout na = new LinearLayout(this);
        na.setGravity(Gravity.CENTER_VERTICAL);
        na.addView(noteBtn("Paste", this::notePaste));
        na.addView(noteBtn("Clear", () -> { noteDraft.setLength(0); refreshNotePad(); updateSuggestions(); }));
        na.addView(noteBtn("Cancel", () -> { exitNoteMode(); openPanel("notes"); }));
        na.addView(noteBtn("Save", this::saveNote));
        notePad.addView(na);
        root.addView(notePad, new LinearLayout.LayoutParams(-1, -2));

        // ---- content
        content = new FrameLayout(this);
        content.setClipChildren(false);
        content.setClipToPadding(false);
        kbdHolder = new FrameLayout(this);
        kbdHolder.setClipChildren(false);
        kbdHolder.setClipToPadding(false);
        kbd = new KeyboardCanvasView(this);
        kbd.setListener(this);
        kbdHolder.addView(kbd, new FrameLayout.LayoutParams(-1, -2));
        sideBtns = new LinearLayout(this);
        sideBtns.setOrientation(LinearLayout.VERTICAL);
        sideBtns.setGravity(Gravity.CENTER);
        sideBtns.setVisibility(View.GONE);
        kbdHolder.addView(sideBtns, new FrameLayout.LayoutParams(dp(44), -1, Gravity.RIGHT));
        content.addView(kbdHolder, new FrameLayout.LayoutParams(-1, -2));
        root.addView(content, new LinearLayout.LayoutParams(-1, -2));
    }

    private TextView noteBtn(String label, Runnable r) {
        TextView b = new TextView(this);
        b.setText(label);
        b.setTextSize(13);
        b.setGravity(Gravity.CENTER);
        b.setPadding(dp(14), dp(7), dp(14), dp(7));
        b.setTag("notebtn");
        b.setOnClickListener(v -> r.run());
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1f);
        lp.rightMargin = dp(6);
        b.setLayoutParams(lp);
        return b;
    }

    private void buildToolbar() {
        toolbar.removeAllViews();
        toolIcons.clear();
        addTool(R.drawable.ic_smile, () -> openPanel("emoji"));
        addTool(R.drawable.ic_clipboard, () -> openPanel("clip"));
        addTool(R.drawable.ic_note, () -> toggleNotes());
        addTool(R.drawable.ic_zap, () -> openPanel("phrases"));
        addTool(R.drawable.ic_cursor, () -> openPanel("edit"));
        addTool(R.drawable.ic_mic, this::startVoice);
        addTool(R.drawable.ic_palette, () -> openPanel("quick"));
        addTool(R.drawable.ic_phone, () -> { p.put("one_hand", (p.i("one_hand") + 1) % 3); });
        ghostIcon = addTool(R.drawable.ic_ghost, () -> { p.put("incognito", !p.b("incognito")); tintToolbar(); });
        addTool(R.drawable.ic_settings, () -> {
            Intent i = new Intent(this, SettingsActivity.class);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
        });
    }

    private ImageView addTool(int res, Runnable r) {
        ImageView v = new ImageView(this);
        v.setImageResource(res);
        v.setPadding(dp(11), dp(9), dp(11), dp(9));
        v.setOnClickListener(x -> r.run());
        toolbar.addView(v, new LinearLayout.LayoutParams(dp(46), dp(38)));
        toolIcons.add(v);
        return v;
    }

    private void tintToolbar() {
        if (theme == null) return;
        for (ImageView v : toolIcons) v.setColorFilter(theme.stripText);
        if (ghostIcon != null && p.b("incognito")) ghostIcon.setColorFilter(theme.accent);
        btnToolbar.setColorFilter(theme.stripText);
    }

    private void toggleToolbar() {
        toolbarOpen = !toolbarOpen;
        toolbarScroll.setVisibility(toolbarOpen ? View.VISIBLE : View.GONE);
        sugRow.setVisibility(toolbarOpen ? View.GONE : View.VISIBLE);
        btnToolbar.setRotation(toolbarOpen ? 180 : 0);
    }

    // ================================================================= theme + layout
    void applyTheme() {
        if (root == null) return;
        theme = KeyboardTheme.byId(this, p.s("kbd_theme"));
        bgBitmap = null;
        if (theme.useImage) {
            String path = p.s("bg_photo");
            if (!path.isEmpty() && new File(path).exists()) {
                BitmapFactory.Options o = new BitmapFactory.Options();
                o.inJustDecodeBounds = true;
                BitmapFactory.decodeFile(path, o);
                int s = 1;
                while (o.outWidth / s > 1400) s *= 2;
                o.inJustDecodeBounds = false;
                o.inSampleSize = s;
                bgBitmap = BitmapFactory.decodeFile(path, o);
            }
        }
        root.setBackgroundColor(theme.strip);
        stripBar.setBackgroundColor(theme.strip);
        for (int i = 0; i < 3; i++) sug[i].setTextColor(theme.stripText);
        for (View d : sugDiv) if (d != null) d.setBackgroundColor((theme.stripText & 0x00FFFFFF) | 0x33000000);
        notePad.setBackgroundColor(KeyboardTheme.blend(theme.strip, theme.accent, 0.18f));
        noteTitle.setTextColor(theme.accent);
        noteText.setTextColor(theme.stripText);
        for (int i = 0; i < notePad.getChildCount(); i++) { }
        styleNoteButtons(notePad);
        kbd.setTheme(theme, bgBitmap);
        tintToolbar();
    }

    private void styleNoteButtons(ViewGroup g) {
        for (int i = 0; i < g.getChildCount(); i++) {
            View v = g.getChildAt(i);
            if (v instanceof ViewGroup) styleNoteButtons((ViewGroup) v);
            if ("notebtn".equals(v.getTag())) {
                TextView t = (TextView) v;
                t.setTextColor(theme.stripText);
                t.setBackground(Ui.bg(this, KeyboardTheme.blend(theme.strip, theme.stripText, 0.14f), 10));
            }
        }
    }

    void applyLayoutPrefs() {
        if (root == null) return;
        stripBar.setVisibility(p.b("show_strip") ? View.VISIBLE : View.GONE);
        root.setPadding(0, 0, 0, dp(p.i("bottom_pad")));
        int oh = p.i("one_hand");
        int screenW = getResources().getDisplayMetrics().widthPixels;
        FrameLayout.LayoutParams kp = (FrameLayout.LayoutParams) kbd.getLayoutParams();
        sideBtns.removeAllViews();
        if (oh == 0) {
            kp.width = -1;
            sideBtns.setVisibility(View.GONE);
        } else {
            kp.width = (int) (screenW * 0.80f);
            kp.gravity = oh == 1 ? Gravity.LEFT : Gravity.RIGHT;
            FrameLayout.LayoutParams sp = (FrameLayout.LayoutParams) sideBtns.getLayoutParams();
            sp.gravity = oh == 1 ? Gravity.RIGHT : Gravity.LEFT;
            sp.width = screenW - kp.width;
            sideBtns.setVisibility(View.VISIBLE);
            int col = theme != null ? theme.text : Color.WHITE;
            ImageView ex = new ImageView(this);
            ex.setImageResource(R.drawable.ic_expand);
            ex.setColorFilter(col);
            ex.setPadding(dp(8), dp(8), dp(8), dp(8));
            ex.setOnClickListener(v -> p.put("one_hand", 0));
            ImageView sw = new ImageView(this);
            sw.setImageResource(R.drawable.ic_swap);
            sw.setColorFilter(col);
            sw.setPadding(dp(8), dp(8), dp(8), dp(8));
            sw.setOnClickListener(v -> p.put("one_hand", p.i("one_hand") == 1 ? 2 : 1));
            sideBtns.addView(ex, new LinearLayout.LayoutParams(dp(40), dp(40)));
            sideBtns.addView(sw, new LinearLayout.LayoutParams(dp(40), dp(40)));
        }
        kbd.setLayoutParams(kp);
        kbd.setRowHeightDp(rowHeightDp());
        kbdHolder.requestLayout();
        for (View v = kbd; v != null; ) {
            if (v instanceof ViewGroup) { ((ViewGroup) v).setClipChildren(false); ((ViewGroup) v).setClipToPadding(false); }
            if (v.getParent() instanceof View) v = (View) v.getParent(); else break;
        }
    }

    float rowHeightDp() { return 44f * p.i("kbd_height") / 100f; }

    int panelHeight() {
        int rows = kbd.rowCount() > 0 ? kbd.rowCount() : 5;
        int h = (int) (rows * dp(rowHeightDp()) + dp(8));
        if (kbd.getHeight() > 0) h = kbd.getHeight();
        lastPanelH = h;
        return h;
    }

    // ================================================================= field detection / languages
    private void detectField(EditorInfo info) {
        fieldMode = M_NORMAL;
        noSugFlag = false;
        privateField = false;
        if (info == null) return;
        int cls = info.inputType & InputType.TYPE_MASK_CLASS;
        int var = info.inputType & InputType.TYPE_MASK_VARIATION;
        if (cls == InputType.TYPE_CLASS_NUMBER) {
            fieldMode = (var == InputType.TYPE_NUMBER_VARIATION_PASSWORD) ? M_PASSWORD : M_NUMBER;
        } else if (cls == InputType.TYPE_CLASS_DATETIME) {
            fieldMode = M_NUMBER;
        } else if (cls == InputType.TYPE_CLASS_PHONE) {
            fieldMode = M_PHONE;
        } else if (cls == InputType.TYPE_CLASS_TEXT) {
            if (var == InputType.TYPE_TEXT_VARIATION_PASSWORD || var == InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
                    || var == InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD) fieldMode = M_PASSWORD;
            else if (var == InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS || var == InputType.TYPE_TEXT_VARIATION_WEB_EMAIL_ADDRESS) fieldMode = M_EMAIL;
            else if (var == InputType.TYPE_TEXT_VARIATION_URI) fieldMode = M_URL;
            if ((info.inputType & InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS) != 0) noSugFlag = true;
        }
        privateField = fieldMode == M_PASSWORD || (info.imeOptions & EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING) != 0;
    }

    boolean isPrivate() { return p.b("incognito") || privateField; }

    void refreshLangs() {
        langs.clear();
        if (p.b("lang_en")) langs.add("en");
        if (p.b("lang_bl")) langs.add("bl");
        if (p.b("lang_bn")) langs.add("bn");
        if (p.b("lang_ar")) langs.add("ar");
        if (langs.isEmpty()) langs.add("en");
        if (!langs.contains(curLang) || curLang == null) {
            String last = p.s("last_lang"), def = p.s("default_lang");
            curLang = langs.contains(last) ? last : (langs.contains(def) ? def : langs.get(0));
        }
    }

    String langName() {
        switch (curLang) {
            case "bl": return "Banglish";
            case "bn": return "বাংলা";
            case "ar": return "العربية";
            default: return "English";
        }
    }

    boolean casedLang() {
        return (curLang.equals("en") || curLang.equals("bl")) && layoutMode.equals("abc") && fieldMode != M_NUMBER && fieldMode != M_PHONE;
    }

    String layoutId() {
        if (fieldMode == M_NUMBER || fieldMode == M_PHONE) return "num";
        if (!layoutMode.equals("abc")) return layoutMode;
        if (curLang.equals("bn")) return bnPage == 0 ? "bn" : "bn2";
        return curLang;
    }

    void showKeyboard() {
        if (kbd == null) return;
        String id = layoutId();
        List<List<Layouts.Key>> rows = id.equals("num") ? Layouts.numeric(fieldMode == M_PHONE)
                : Layouts.build(id, p.b("number_row"), p.b("bangla_digits"), p.b("show_globe"));
        kbd.setLayout(rows);
        kbd.setRowHeightDp(rowHeightDp());
        kbd.setShift(shift);
        kbd.setSpaceLabel(p.b("space_lang") ? langName() : "");
        kbd.setGlideEnabled(p.b("glide") && casedLang() && fieldMode != M_PASSWORD);
        kbd.setEnterIcon(enterIcon());
        if (currentPanel != null) closePanelSilently();
    }

    int enterIcon() {
        EditorInfo ei = getCurrentInputEditorInfo();
        if (ei == null || noteMode) return R.drawable.ic_enter;
        if ((ei.imeOptions & EditorInfo.IME_FLAG_NO_ENTER_ACTION) != 0) return R.drawable.ic_enter;
        switch (ei.imeOptions & EditorInfo.IME_MASK_ACTION) {
            case EditorInfo.IME_ACTION_SEARCH: return R.drawable.ic_search;
            case EditorInfo.IME_ACTION_SEND: return R.drawable.ic_send;
            case EditorInfo.IME_ACTION_GO:
            case EditorInfo.IME_ACTION_NEXT: return R.drawable.ic_arrow_right;
            case EditorInfo.IME_ACTION_DONE: return R.drawable.ic_check;
            default: return R.drawable.ic_enter;
        }
    }

    void nextLanguage() {
        if (langs.size() <= 1) {
            InputMethodManager imm = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
            if (imm != null) imm.showInputMethodPicker();
            return;
        }
        int i = (langs.indexOf(curLang) + 1) % langs.size();
        curLang = langs.get(i);
        p.put("last_lang", curLang);
        layoutMode = "abc";
        bnPage = 0;
        shift = 0;
        showKeyboard();
        updateAutoShift();
        updateSuggestions();
    }

    // ================================================================= text target (editor or note draft)
    String before(int n) {
        if (noteMode) {
            int len = noteDraft.length();
            return noteDraft.substring(Math.max(0, len - n));
        }
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) return "";
        CharSequence cs = ic.getTextBeforeCursor(n, 0);
        return cs == null ? "" : cs.toString();
    }

    void commit(String s) {
        if (noteMode) { noteDraft.append(s); refreshNotePad(); return; }
        InputConnection ic = getCurrentInputConnection();
        if (ic != null) ic.commitText(s, 1);
    }

    void delChars(int n) {
        if (n <= 0) return;
        if (noteMode) {
            int len = noteDraft.length();
            noteDraft.setLength(Math.max(0, len - n));
            refreshNotePad();
            return;
        }
        InputConnection ic = getCurrentInputConnection();
        if (ic != null) ic.deleteSurroundingText(n, 0);
    }

    void replaceBefore(int n, String s) {
        delChars(n);
        commit(s);
    }

    // ================================================================= word helpers
    static boolean isWordCp(int cp) {
        if (Character.isLetterOrDigit(cp)) return true;
        int t = Character.getType(cp);
        return t == Character.NON_SPACING_MARK || t == Character.COMBINING_SPACING_MARK
                || t == Character.ENCLOSING_MARK || cp == '\'' || cp == 0x2019 || cp == 0x200D || cp == 0x200C;
    }

    static String trailingWord(String s) {
        int i = s.length();
        while (i > 0) {
            int cp = s.codePointBefore(i);
            if (isWordCp(cp)) i -= Character.charCount(cp); else break;
        }
        return s.substring(i);
    }

    static String previousWord(String before, String word) {
        String rest = before.substring(0, before.length() - word.length());
        int e = rest.length();
        boolean sawSpace = false;
        while (e > 0 && (rest.charAt(e - 1) == ' ' || rest.charAt(e - 1) == '\n')) { e--; sawSpace = true; }
        if (e == 0 || !sawSpace) return "";
        char last = rest.charAt(e - 1);
        if (last == '.' || last == '!' || last == '?' || last == '।') return "";
        return trailingWord(rest.substring(0, e)).toLowerCase(Locale.ROOT);
    }

    static boolean atSentenceStart(String before, String word) {
        String rest = before.substring(0, before.length() - word.length());
        int e = rest.length();
        while (e > 0 && (rest.charAt(e - 1) == ' ' || rest.charAt(e - 1) == '\n')) e--;
        if (e == 0) return true;
        char last = rest.charAt(e - 1);
        return last == '.' || last == '!' || last == '?' || last == '।' || (e < rest.length() && rest.charAt(rest.length() - 1) == '\n');
    }

    static boolean isSeparator(String s) {
        if (s.length() != 1 && !(s.length() == 2 && Character.isHighSurrogate(s.charAt(0)))) return false;
        int cp = s.codePointAt(0);
        if (cp > 0xFFFF) return false;
        return !isWordCp(cp);
    }

    // ================================================================= Listener: keys
    @Override
    public void onPress(Layouts.Key k) {
        if (p.b("haptic")) {
            Vibrator v = (Vibrator) getSystemService(VIBRATOR_SERVICE);
            if (v != null && v.hasVibrator()) v.vibrate(VibrationEffect.createOneShot(p.i("haptic_ms"), VibrationEffect.DEFAULT_AMPLITUDE));
        }
        if (p.b("sound")) {
            AudioManager am = (AudioManager) getSystemService(AUDIO_SERVICE);
            if (am != null) {
                int fx = k.code == Layouts.C_DEL ? AudioManager.FX_KEYPRESS_DELETE
                        : k.code == Layouts.C_SPACE ? AudioManager.FX_KEYPRESS_SPACEBAR
                        : k.code == Layouts.C_ENTER ? AudioManager.FX_KEYPRESS_RETURN : AudioManager.FX_KEYPRESS_STANDARD;
                am.playSoundEffect(fx, p.i("sound_vol") / 100f);
            }
        }
    }

    @Override
    public void onKey(Layouts.Key k) {
        switch (k.code) {
            case Layouts.C_SHIFT: handleShift(); return;
            case Layouts.C_ENTER: doEnter(); return;
            case Layouts.C_SPACE: typeText(" "); return;
            case Layouts.C_SYM: layoutMode = "sym1"; showKeyboard(); return;
            case Layouts.C_SYM1: layoutMode = "sym1"; showKeyboard(); return;
            case Layouts.C_SYM2: layoutMode = "sym2"; showKeyboard(); return;
            case Layouts.C_ABC: layoutMode = "abc"; showKeyboard(); updateAutoShift(); return;
            case Layouts.C_LANG: nextLanguage(); return;
            case Layouts.C_EMOJI: openPanel("emoji"); return;
            case Layouts.C_NOTE: toggleNotes(); return;
            case Layouts.C_BNTOG: bnPage = 1 - bnPage; showKeyboard(); return;
            default:
                if (k.text != null) typeText(k.text);
        }
    }

    @Override
    public void onText(String s) { typeText(s); }

    @Override
    public void onDelete(int idx) {
        if (idx >= 12 && idx % 2 == 0) deleteWord(); else backspace(idx == 0);
    }

    @Override
    public boolean onLongPress(Layouts.Key k) {
        switch (k.code) {
            case Layouts.C_SPACE:
            case Layouts.C_LANG: {
                InputMethodManager imm = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
                if (imm != null) imm.showInputMethodPicker();
                return true;
            }
            case Layouts.C_NOTE: startNewNote(); return true;
            case Layouts.C_EMOJI: openPanel("quick"); return true;
            case Layouts.C_SHIFT: shift = 2; autoShifted = false; kbd.setShift(2); return true;
            default: return false;
        }
    }

    @Override
    public void onSpaceSwipe(int steps) {
        if (noteMode) return;
        int code = steps > 0 ? KeyEvent.KEYCODE_DPAD_RIGHT : KeyEvent.KEYCODE_DPAD_LEFT;
        for (int i = 0; i < Math.abs(steps); i++) sendDownUpKeyEvents(code);
    }

    @Override
    public void onGlide(String path) {
        List<String> r = eng.glide(path, curLang, 3);
        if (r.isEmpty()) return;
        List<String> cased = new ArrayList<>();
        for (String w : r) cased.add(shift == 2 ? w.toUpperCase(Locale.ROOT) : (shift == 1 ? Character.toUpperCase(w.charAt(0)) + w.substring(1) : w));
        String before = before(60);
        String word = trailingWord(before);
        if (!word.isEmpty()) { String prev = previousWord(before, word); learn(word, prev); }
        String w = cased.get(0);
        commit(w + " ");
        glideCommitted = w;
        glideAlts = cased;
        spaceAfterSugg = true;
        lastCorrection = null;
        if (shift == 1) { shift = 0; kbd.setShift(0); }
        learn(w, previousWord(before(60), ""));
        updateAutoShift();
        showGlideAlts();
    }

    private void showGlideAlts() {
        for (int i = 0; i < 3; i++) {
            slotClip[i] = false;
            slotText[i] = i + 1 < glideAlts.size() ? glideAlts.get(i + 1) : null;
            sug[i].setText(slotText[i] == null ? "" : slotText[i]);
        }
    }

    // ================================================================= typing logic
    void handleShift() {
        long now = System.currentTimeMillis();
        if (shift == 2) shift = 0;
        else if (shift == 1 && now - lastShiftTap < 350) shift = 2;
        else if (shift == 1) shift = 0;
        else shift = 1;
        lastShiftTap = now;
        autoShifted = false;
        kbd.setShift(shift);
    }

    void typeText(String s) {
        boolean wasSugg = spaceAfterSugg;
        glideAlts = null;
        if (isSeparator(s)) { spaceAfterSugg = false; onSeparator(s, wasSugg); return; }
        spaceAfterSugg = false;
        String out = s;
        if (shift > 0 && casedLang() && s.codePointCount(0, s.length()) == 1) out = s.toUpperCase(Locale.ROOT);
        commit(out);
        lastCorrection = null;
        if (shift == 1) { shift = 0; kbd.setShift(0); }
        afterEdit();
    }

    boolean suggestionsOn() {
        return p.b("suggestions") && fieldMode != M_PASSWORD && fieldMode != M_NUMBER && fieldMode != M_PHONE && !noSugFlag && p.b("show_strip");
    }

    void learn(String word, String prev) {
        if (word == null || word.isEmpty()) return;
        if (!p.b("learn_words") || isPrivate() || fieldMode == M_PASSWORD) return;
        if (p.b("shield") && SensitiveFilter.isSensitive(word)) return;
        eng.learn(word, prev, curLang);
    }

    void onSeparator(String sep, boolean wasSugg) {
        String before = before(60);
        String word = trailingWord(before);
        glideCommitted = null;
        if (word.isEmpty()) {
            // double space -> period
            if (sep.equals(" ") && p.b("double_space") && before.length() >= 2 && before.endsWith(" ")
                    && Character.isLetterOrDigit(before.charAt(before.length() - 2))
                    && fieldMode != M_PASSWORD && fieldMode != M_URL && fieldMode != M_EMAIL) {
                String dot = curLang.equals("bn") ? "। " : ". ";
                delChars(1);
                commit(dot);
                lastCorrection = null;
                afterEdit();
                return;
            }
            if (wasSugg && p.b("smart_punct") && ".,!?;:।؟،".contains(sep) && before.endsWith(" ")) delChars(1);
            commit(sep);
            lastCorrection = null;
            afterEdit();
            return;
        }
        String prev = previousWord(before, word);
        String fixed = null;
        boolean canFix = fieldMode == M_NORMAL && !noSugFlag;
        if (canFix && p.b("shortcuts")) fixed = eng.expandShortcut(word);
        if (fixed == null && canFix && p.b("autocorrect") && sep.length() == 1 && !sep.equals("'"))
            fixed = eng.autoCorrect(word, curLang, atSentenceStart(before, word));
        String finalWord = word;
        if (fixed != null && !fixed.equals(word)) {
            replaceBefore(word.length(), fixed);
            lastCorrection = new String[]{word, fixed, sep};
            finalWord = fixed;
        } else lastCorrection = null;
        learn(finalWord, prev);
        if (wasSugg && p.b("smart_punct") && ".,!?;:।؟،".contains(sep)) { /* nothing: word precedes */ }
        commit(sep);
        afterEdit();
    }

    void backspace(boolean first) {
        spaceAfterSugg = false;
        glideAlts = null;
        if (noteMode) {
            int len = noteDraft.length();
            if (len > 0) {
                int cp = noteDraft.codePointBefore(len);
                noteDraft.setLength(len - Character.charCount(cp));
            }
            refreshNotePad();
            updateSuggestions();
            updateAutoShift();
            return;
        }
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) return;
        if (first && lastCorrection != null) {
            String tail = lastCorrection[1] + lastCorrection[2];
            if (before(80).endsWith(tail)) {
                delChars(tail.length());
                commit(lastCorrection[0]);
                eng.ignore(lastCorrection[0]);
                lastCorrection = null;
                afterEdit();
                return;
            }
        }
        lastCorrection = null;
        CharSequence sel = ic.getSelectedText(0);
        if (sel != null && sel.length() > 0) ic.commitText("", 1);
        else sendDownUpKeyEvents(KeyEvent.KEYCODE_DEL);
        afterEdit();
    }

    void deleteWord() {
        String b = before(60);
        int i = b.length();
        while (i > 0 && (b.charAt(i - 1) == ' ' || b.charAt(i - 1) == '\n')) i--;
        int j = i;
        while (j > 0 && isWordCp(b.codePointBefore(j))) j -= Character.charCount(b.codePointBefore(j));
        if (j == i && i > 0) j = i - 1;
        delChars(b.length() - j);
        afterEdit();
    }

    void doEnter() {
        lastCorrection = null;
        glideAlts = null;
        spaceAfterSugg = false;
        if (noteMode) { noteDraft.append('\n'); refreshNotePad(); updateAutoShift(); return; }
        String before = before(60);
        String word = trailingWord(before);
        if (!word.isEmpty()) learn(word, previousWord(before, word));
        InputConnection ic = getCurrentInputConnection();
        EditorInfo ei = getCurrentInputEditorInfo();
        if (ic != null && ei != null && (ei.imeOptions & EditorInfo.IME_FLAG_NO_ENTER_ACTION) == 0) {
            int act = ei.imeOptions & EditorInfo.IME_MASK_ACTION;
            if (act != EditorInfo.IME_ACTION_NONE && act != EditorInfo.IME_ACTION_UNSPECIFIED) {
                ic.performEditorAction(act);
                return;
            }
        }
        sendDownUpKeyEvents(KeyEvent.KEYCODE_ENTER);
        updateAutoShift();
    }

    void afterEdit() {
        updateAutoShift();
        updateSuggestions();
    }

    boolean capsNeeded() {
        int req;
        if (noteMode) req = TextUtils.CAP_MODE_SENTENCES;
        else {
            EditorInfo ei = getCurrentInputEditorInfo();
            if (ei == null) return false;
            req = ei.inputType & (TextUtils.CAP_MODE_CHARACTERS | TextUtils.CAP_MODE_WORDS | TextUtils.CAP_MODE_SENTENCES);
        }
        if (req == 0) return false;
        String b = before(60);
        return TextUtils.getCapsMode(b, b.length(), req) != 0;
    }

    void updateAutoShift() {
        if (kbd == null) return;
        if (!casedLang() || shift == 2) { kbd.setShift(shift); return; }
        boolean need = p.b("auto_cap") && capsNeeded();
        if (need && shift == 0) { shift = 1; autoShifted = true; }
        else if (!need && shift == 1 && autoShifted) { shift = 0; autoShifted = false; }
        kbd.setShift(shift);
    }

    // ================================================================= suggestions
    void updateSuggestions() {
        if (sug[0] == null) return;
        if (!suggestionsOn()) { clearSlots(); return; }
        if (glideAlts != null) { showGlideAlts(); return; }
        String before = before(60);
        String word = trailingWord(before);
        String prev = previousWord(before, word);
        List<String> c = new ArrayList<>();
        boolean clipSlot = false;
        if (word.isEmpty()) {
            if (p.b("clip_suggest") && !lastClip.isEmpty() && System.currentTimeMillis() - lastClipTime < 90000
                    && before.trim().isEmpty()) {
                c.add(lastClip);
                clipSlot = true;
            }
            if (p.b("next_word")) {
                for (String s : eng.nextWords(prev, curLang, 3)) { if (c.size() < 3) c.add(s); }
            }
        } else {
            boolean hasDigit = false;
            for (int i = 0; i < word.length(); i++) if (Character.isDigit(word.charAt(i))) hasDigit = true;
            if (!hasDigit) {
                List<String> r = eng.complete(word, curLang, 3, p.b("personalize"));
                if (curLang.equals("bl") && p.b("banglish_bn")) {
                    String bn = eng.toBangla(word);
                    if (bn != null && !bn.equals(word)) r.add(Math.min(1, r.size()), bn);
                }
                String fixed = null;
                if (curLang.equals("en") && p.b("autocorrect")) fixed = eng.autoCorrect(word, curLang, atSentenceStart(before, word));
                if (fixed != null && !r.contains(fixed)) r.add(0, fixed);
                boolean exact = false;
                for (String s : r) if (s.equals(word)) exact = true;
                if (!exact) c.add(word);
                for (String s : r) if (!c.contains(s)) c.add(s);
                if (p.b("emoji_suggest")) {
                    String em = eng.emojiFor(word);
                    if (em != null) { if (c.size() >= 3) c.set(2, em); else c.add(em); }
                }
            }
        }
        for (int i = 0; i < 3; i++) {
            slotText[i] = i < c.size() ? c.get(i) : null;
            slotClip[i] = clipSlot && i == 0;
            String label = slotText[i] == null ? "" : slotText[i];
            if (slotClip[i]) label = "📋 " + (label.length() > 14 ? label.substring(0, 14) + "…" : label);
            sug[i].setText(label.replace("\n", " "));
        }
    }

    private void clearSlots() {
        for (int i = 0; i < 3; i++) { slotText[i] = null; slotClip[i] = false; sug[i].setText(""); }
    }

    void onSuggestionClick(int i) {
        String s = slotText[i];
        if (s == null) return;
        if (glideAlts != null && glideCommitted != null) {
            replaceBefore(glideCommitted.length() + 1, s + " ");
            glideAlts = null;
            glideCommitted = null;
            spaceAfterSugg = true;
            afterEdit();
            return;
        }
        if (slotClip[i]) { commit(s); afterEdit(); return; }
        String before = before(60);
        String word = trailingWord(before);
        boolean emoji = !s.isEmpty() && !Character.isLetterOrDigit(s.codePointAt(0)) && s.codePointAt(0) > 0x2000;
        if (emoji) { commit(s); lastCorrection = null; afterEdit(); return; }
        String prev = word.isEmpty() ? (before.trim().isEmpty() ? "" : previousWord(before + "x", "x")) : previousWord(before, word);
        if (!word.isEmpty()) replaceBefore(word.length(), s);
        else commit(s);
        commit(" ");
        spaceAfterSugg = true;
        lastCorrection = null;
        learn(s, prev);
        if (!word.isEmpty() && !word.equals(s)) { /* learned the chosen word */ }
        afterEdit();
    }

    // ================================================================= panels
    void openPanel(String name) {
        if (content == null) return;
        int h = panelHeight();
        View v;
        switch (name) {
            case "emoji": v = Panels.emoji(this, h); break;
            case "clip": v = Panels.clipboard(this, h); break;
            case "notes": v = Panels.notes(this, h); break;
            case "phrases": v = Panels.phrases(this, h); break;
            case "edit": v = Panels.edit(this, h); break;
            default: v = Panels.quick(this, h);
        }
        content.removeAllViews();
        currentPanel = v;
        content.addView(v, new FrameLayout.LayoutParams(-1, h));
    }

    void closePanel() {
        closePanelSilently();
        updateSuggestions();
    }

    void closePanelSilently() {
        if (content == null) return;
        if (currentPanel != null || content.getChildCount() == 0 || content.getChildAt(0) != kbdHolder) {
            content.removeAllViews();
            currentPanel = null;
            content.addView(kbdHolder, new FrameLayout.LayoutParams(-1, -2));
        }
    }

    void toggleNotes() {
        if (noteMode) { saveNote(); return; }
        openPanel("notes");
    }

    void pasteText(String s) {
        commit(s);
        lastCorrection = null;
        closePanel();
        afterEdit();
    }

    void commitEmoji(String e) {
        commit(e);
        String rec = p.s("emoji_recent");
        List<String> l = new ArrayList<>();
        l.add(e);
        for (String x : rec.split(" ")) if (!x.isEmpty() && !x.equals(e) && l.size() < 32) l.add(x);
        p.put("emoji_recent", TextUtils.join(" ", l));
        afterEdit();
    }

    void sendKey(int code, int meta) {
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) return;
        long now = System.currentTimeMillis();
        ic.sendKeyEvent(new KeyEvent(now, now, KeyEvent.ACTION_DOWN, code, 0, meta));
        ic.sendKeyEvent(new KeyEvent(now, now, KeyEvent.ACTION_UP, code, 0, meta));
    }

    void contextAction(int id) {
        InputConnection ic = getCurrentInputConnection();
        if (ic != null) ic.performContextMenuAction(id);
    }

    // ================================================================= notes
    void startNewNote() {
        editNote(null);
    }

    void editNote(Store.Item it) {
        noteMode = true;
        editingNoteId = it == null ? 0 : it.id;
        noteDraft.setLength(0);
        if (it != null) noteDraft.append(it.text);
        noteTitle.setText(it == null ? "✎  New note" : "✎  Edit note");
        notePad.setVisibility(View.VISIBLE);
        closePanelSilently();
        showKeyboard();
        refreshNotePad();
        updateAutoShift();
        updateSuggestions();
    }

    void exitNoteMode() {
        noteMode = false;
        editingNoteId = 0;
        noteDraft.setLength(0);
        if (notePad != null) notePad.setVisibility(View.GONE);
        if (kbd != null) { showKeyboard(); updateAutoShift(); updateSuggestions(); }
    }

    void refreshNotePad() {
        if (noteText == null) return;
        noteText.setText(noteDraft.length() == 0 ? "Write or paste your note…" : noteDraft + "▏");
        noteText.setAlpha(noteDraft.length() == 0 ? 0.5f : 1f);
        noteTitle.setText((editingNoteId == 0 ? "✎  New note" : "✎  Edit note") + "   ·   " + noteDraft.length() + " chars");
        noteScroll.post(() -> noteScroll.fullScroll(View.FOCUS_DOWN));
    }

    void notePaste() {
        if (cm == null) return;
        ClipData d = cm.getPrimaryClip();
        if (d == null || d.getItemCount() == 0) return;
        CharSequence cs = d.getItemAt(0).coerceToText(this);
        if (cs == null) return;
        noteDraft.append(cs);
        refreshNotePad();
        updateSuggestions();
    }

    void saveNote() {
        String text = noteDraft.toString().trim();
        if (text.isEmpty()) { Ui.toast(this, "Note is empty"); return; }
        if (p.b("shield") && SensitiveFilter.isSensitive(text)) {
            Ui.toast(this, "Privacy Shield: this note was not saved");
            return;
        }
        List<Store.Item> l = Store.items(this, Store.NOTES);
        boolean found = false;
        for (Store.Item it : l) if (it.id == editingNoteId && editingNoteId != 0) { it.text = text; it.ts = System.currentTimeMillis(); found = true; }
        if (!found) {
            Store.Item n = new Store.Item();
            n.id = System.currentTimeMillis();
            n.text = text;
            n.ts = n.id;
            l.add(n);
        }
        Store.saveItems(this, Store.NOTES, l);
        exitNoteMode();
        Ui.toast(this, "Note saved");
        openPanel("notes");
    }

    // ================================================================= clipboard
    private void onClipChanged() {
        try {
            if (!p.b("clip_on") || isPrivate() || cm == null) return;
            ClipData d = cm.getPrimaryClip();
            if (d == null || d.getItemCount() == 0) return;
            CharSequence cs = d.getItemAt(0).coerceToText(this);
            if (cs == null) return;
            String text = cs.toString().trim();
            if (text.isEmpty() || text.length() > 3000) return;
            if (p.b("shield") && SensitiveFilter.isSensitive(text)) return;
            lastClip = text;
            lastClipTime = System.currentTimeMillis();
            List<Store.Item> l = Store.items(this, Store.CLIPS);
            boolean pinned = false;
            if (p.b("clip_dedupe")) {
                for (int i = l.size() - 1; i >= 0; i--) if (l.get(i).text.equals(text)) { pinned = l.get(i).pinned; l.remove(i); }
            }
            Store.Item n = new Store.Item();
            n.id = System.currentTimeMillis();
            n.text = text;
            n.ts = n.id;
            n.pinned = pinned;
            l.add(n);
            Store.sort(l);
            int max = p.i("clip_max"), count = 0;
            long ttl = p.i("clip_clear_min") * 60000L;
            List<Store.Item> keep = new ArrayList<>();
            for (Store.Item it : l) {
                if (!it.pinned) {
                    if (ttl > 0 && System.currentTimeMillis() - it.ts > ttl) continue;
                    if (++count > max) continue;
                }
                keep.add(it);
            }
            Store.saveItems(this, Store.CLIPS, keep);
            updateSuggestions();
        } catch (Exception ignored) { }
    }

    // ================================================================= voice
    void startVoice() {
        Intent i = new Intent(this, VoiceInputActivity.class);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        i.putExtra("lang", curLang);
        startActivity(i);
    }

    public void onVoiceResult(String text) {
        if (text == null || text.isEmpty()) return;
        pendingVoice = text;
        if (getCurrentInputConnection() != null && isInputViewShown()) {
            String v = pendingVoice;
            pendingVoice = null;
            commit(v + " ");
            afterEdit();
        }
    }
}
