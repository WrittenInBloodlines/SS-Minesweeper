package com.ss.minesweeper;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.View;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

public class MinesweeperView extends View {
    private static final int GAME = 0, PAUSE = 1, SHOP = 2, SETTINGS = 3, STATS = 4;
    private static final int[] MILESTONES = {500, 1000, 2000, 2500, 3000, 5000};
    private static final String[] THEMES = {"Classic", "Crimson", "Ocean", "Violet", "Golden", "Mint", "Rose", "Midnight"};
    private static final int[][] THEME_COLORS = {
            {0xFF31594B, 0xFF24463B, 0xFFE34B4B},
            {0xFF713B43, 0xFF552C35, 0xFFE58B91},
            {0xFF31566E, 0xFF244255, 0xFF7EC5E8},
            {0xFF57436F, 0xFF403252, 0xFFC1A0EF},
            {0xFF796039, 0xFF59472B, 0xFFE9C36E},
            {0xFF3C665C, 0xFF2C5048, 0xFF9AD9C2},
            {0xFF78465D, 0xFF593448, 0xFFEAAAC6},
            {0xFF424B63, 0xFF30384D, 0xFF9EADD8}
    };

    private final Paint p = new Paint(3);
    private final SharedPreferences prefs;
    private final HashSet<Long> revealed = new HashSet<>();
    private final HashSet<Long> flags = new HashSet<>();
    private final HashSet<Long> hitMines = new HashSet<>();
    private final HashSet<Integer> achievements = new HashSet<>();
    private final HashSet<Integer> unlockedThemes = new HashSet<>();
    private int screen = GAME;
    private int selectedTheme = 0;
    private int menuScroll = 0;
    private boolean started = false;
    private boolean haptics = true;
    private boolean paused = false;
    private float playerX = 0f, playerY = 0f;
    private int worldOriginX = 0, worldOriginY = 0;
    private long lastFrame = 0L;
    private long lastDirectionMoveAt = 0L;
    private long elapsedBefore = 0L;
    private long activeSince = 0L;
    private long discoveredTotal = 0L;
    private long flagsPlacedTotal = 0L;
    private String achievementBanner = "";
    private long achievementBannerUntil = 0L;
    private float density;
    private float tileSize;

    public MinesweeperView(Context context) {
        super(context);
        density = getResources().getDisplayMetrics().density;
        tileSize = 58f * density;
        prefs = context.getSharedPreferences("ss_minesweeper", Context.MODE_PRIVATE);
        loadProgress();
        // Fresh worlds begin with an automatically opened safe clearing.
        if (!started && revealed.isEmpty()) {
            java.util.Random random = new java.util.Random();
            worldOriginX = random.nextInt(200001) - 100000;
            worldOriginY = random.nextInt(200001) - 100000;
            playerX = worldOriginX;
            playerY = worldOriginY;
            revealAt(worldOriginX, worldOriginY);
            saveProgress();
        }
        setLayerType(View.LAYER_TYPE_SOFTWARE, null);
    }

    private long key(int x, int y) {
        return (((long) x) << 32) ^ (y & 0xffffffffL);
    }
    private int keyX(long k) { return (int) (k >> 32); }
    private int keyY(long k) { return (int) k; }

    private void loadProgress() {
        started = prefs.getBoolean("started", false);
        elapsedBefore = prefs.getLong("elapsed", 0L);
        discoveredTotal = prefs.getLong("discovered", 0L);
        flagsPlacedTotal = prefs.getLong("flags_placed", 0L);
        playerX = Math.round(prefs.getFloat("player_x", 0f));
        playerY = Math.round(prefs.getFloat("player_y", 0f));
        worldOriginX = prefs.getInt("world_origin_x", 0);
        worldOriginY = prefs.getInt("world_origin_y", 0);
        selectedTheme = prefs.getInt("theme", 0);
        haptics = prefs.getBoolean("haptics", true);
        revealed.addAll(readLongSet(prefs.getStringSet("revealed", null)));
        flags.addAll(readLongSet(prefs.getStringSet("flags", null)));
        hitMines.addAll(readLongSet(prefs.getStringSet("hit", null)));
        for (String value : prefs.getStringSet("achievements", new HashSet<String>())) {
            try { achievements.add(Integer.parseInt(value)); } catch (NumberFormatException ignored) { }
        }
        unlockedThemes.add(0);
        for (String value : prefs.getStringSet("themes", new HashSet<String>())) {
            try { unlockedThemes.add(Integer.parseInt(value)); } catch (NumberFormatException ignored) { }
        }
        if (selectedTheme < 0 || selectedTheme >= THEMES.length || !unlockedThemes.contains(selectedTheme)) selectedTheme = 0;
    }

    private HashSet<Long> readLongSet(Set<String> values) {
        HashSet<Long> result = new HashSet<>();
        if (values != null) for (String value : values) {
            try { result.add(Long.parseLong(value)); } catch (NumberFormatException ignored) { }
        }
        return result;
    }

    private Set<String> stringSetFromLongs(Set<Long> values) {
        HashSet<String> result = new HashSet<>();
        for (Long value : values) result.add(String.valueOf(value));
        return result;
    }

    private void saveProgress() {
        SharedPreferences.Editor e = prefs.edit();
        e.putBoolean("started", started);
        e.putLong("elapsed", getElapsed());
        e.putLong("discovered", discoveredTotal);
        e.putLong("flags_placed", flagsPlacedTotal);
        e.putFloat("player_x", playerX);
        e.putFloat("player_y", playerY);
        e.putInt("world_origin_x", worldOriginX);
        e.putInt("world_origin_y", worldOriginY);
        e.putInt("theme", selectedTheme);
        e.putBoolean("haptics", haptics);
        e.putStringSet("revealed", stringSetFromLongs(revealed));
        e.putStringSet("flags", stringSetFromLongs(flags));
        e.putStringSet("hit", stringSetFromLongs(hitMines));
        HashSet<String> a = new HashSet<>();
        for (Integer value : achievements) a.add(String.valueOf(value));
        e.putStringSet("achievements", a);
        HashSet<String> t = new HashSet<>();
        for (Integer value : unlockedThemes) t.add(String.valueOf(value));
        e.putStringSet("themes", t);
        e.apply();
    }

    public void onAppPaused() {
        stopClock();
        saveProgress();
    }

    public void onAppResumed() {
        if (started && !paused && screen == GAME) activeSince = SystemClock.elapsedRealtime();
        lastFrame = 0L;
        invalidate();
    }

    public boolean handleBack() {
        if (screen == GAME) {
            if (!paused) openPause();
            else { resumeGame(); }
        } else if (screen == PAUSE) {
            screen = GAME;
            resumeGame();
        } else {
            screen = PAUSE;
            paused = true;
        }
        invalidate();
        return true;
    }

    private long getElapsed() {
        if (activeSince > 0L) return elapsedBefore + Math.max(0L, SystemClock.elapsedRealtime() - activeSince);
        return elapsedBefore;
    }

    private void startClock() {
        if (started && !paused && activeSince == 0L) activeSince = SystemClock.elapsedRealtime();
    }

    private void stopClock() {
        if (activeSince > 0L) {
            elapsedBefore += Math.max(0L, SystemClock.elapsedRealtime() - activeSince);
            activeSince = 0L;
        }
    }

    private void openPause() {
        stopClock();
        paused = true;
        screen = PAUSE;
        saveProgress();
    }

    private void resumeGame() {
        paused = false;
        screen = GAME;
        startClock();
        lastFrame = 0L;
    }

    private void startFirstTile() {
        if (!started) {
            started = true;
            revealAt((int) Math.round(playerX), (int) Math.round(playerY));
            startClock();
            checkAchievements();
        }
    }

    private long mix(long z) {
        z = (z ^ (z >>> 30)) * 0xbf58476d1ce4e5b9L;
        z = (z ^ (z >>> 27)) * 0x94d049bb133111ebL;
        return z ^ (z >>> 31);
    }

    private boolean isMine(int x, int y) {
        int relativeX = x - worldOriginX;
        int relativeY = y - worldOriginY;
        int ring = Math.max(Math.abs(relativeX), Math.abs(relativeY));
        if (ring <= 1) return false;
        // A guaranteed mine ring keeps the edge of the starting clearing numbered.
        if (ring == 3) return ((relativeX + relativeY) & 1) == 0;
        long seed = mix((((long) relativeX) * 0x9E3779B97F4A7C15L) ^ (((long) relativeY) * 0xC2B2AE3D27D4EB4FL) ^ 0x53534D494E45534CL);
        double value = (seed >>> 11) * 0x1.0p-53;
        return value < 0.12;
    }

    private int numberAt(int x, int y) {
        if (isMine(x, y)) return -1;
        int count = 0;
        for (int dy = -1; dy <= 1; dy++) for (int dx = -1; dx <= 1; dx++) {
            if ((dx != 0 || dy != 0) && isMine(x + dx, y + dy)) count++;
        }
        return count;
    }

    private void revealAt(int x, int y) {
        ArrayList<Long> pending = new ArrayList<>();
        pending.add(key(x, y));
        boolean changed = false;
        for (int index = 0; index < pending.size(); index++) {
            long current = pending.get(index);
            int cx = keyX(current), cy = keyY(current);
            if (flags.contains(current) || revealed.contains(current) || isMine(cx, cy)) continue;
            if (!revealed.add(current)) continue;
            discoveredTotal++;
            changed = true;
            if (numberAt(cx, cy) == 0) {
                for (int dy = -1; dy <= 1; dy++) {
                    for (int dx = -1; dx <= 1; dx++) {
                        if (dx == 0 && dy == 0) continue;
                        long neighbor = key(cx + dx, cy + dy);
                        if (!revealed.contains(neighbor) && !flags.contains(neighbor)
                                && !isMine(cx + dx, cy + dy)) {
                            pending.add(neighbor);
                        }
                    }
                }
            }
        }
        if (changed) checkAchievements();
    }

    private void checkPlayerTile() {
        int x = Math.round(playerX), y = Math.round(playerY);
        long k = key(x, y);
        if (flags.contains(k)) return;
        if (isMine(x, y)) {
            hitMines.add(k);
            saveProgress();
            return;
        }
        revealAt(x, y);
    }

    private int nextMilestone(int index) {
        if (index < MILESTONES.length) return MILESTONES[index];
        return 5000 + (index - MILESTONES.length + 1) * 1000;
    }

    private void checkAchievements() {
        int index = 0;
        while (discoveredTotal >= nextMilestone(index)) {
            int target = nextMilestone(index);
            if (!achievements.contains(target)) {
                achievements.add(target);
                int themeIndex = Math.min(THEMES.length - 1, 1 + achievements.size() - 1);
                unlockedThemes.add(themeIndex);
                achievementBanner = "Achievement unlocked  •  " + target + " tiles";
                achievementBannerUntil = SystemClock.elapsedRealtime() + 3200L;
                saveProgress();
                if (haptics) performHapticFeedback(android.view.HapticFeedbackConstants.KEYBOARD_TAP);
            }
            index++;
            if (index > 10000) break;
        }
    }

    private float dp(float value) { return value * density; }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        canvas.drawColor(0xFF101A18);
        if (screen == GAME) {
            updatePlayer();
            drawWorld(canvas);
            drawHud(canvas);
            if (achievementBannerUntil > SystemClock.elapsedRealtime()) drawAchievementBanner(canvas);
            postInvalidateDelayed(80L);
        } else {
            drawWorld(canvas);
            drawHud(canvas);
            drawMenu(canvas);
        }
    }

    private void updatePlayer() {
        lastFrame = SystemClock.elapsedRealtime();
    }

    private void drawWorld(Canvas c) {
        int theme = selectedTheme;
        int light = THEME_COLORS[theme][0], dark = THEME_COLORS[theme][1], accent = THEME_COLORS[theme][2];
        c.drawColor(0xFF15221F);
        int halfX = (int) Math.ceil(getWidth() / (2f * tileSize)) + 2;
        int halfY = (int) Math.ceil(getHeight() / (2f * tileSize)) + 2;
        int centerX = Math.round(playerX), centerY = Math.round(playerY);
        for (int y = centerY - halfY; y <= centerY + halfY; y++) {
            for (int x = centerX - halfX; x <= centerX + halfX; x++) {
                float sx = getWidth() / 2f + (x - playerX) * tileSize;
                float sy = getHeight() / 2f + (y - playerY) * tileSize;
                RectF r = new RectF(sx - tileSize / 2f + dp(1), sy - tileSize / 2f + dp(1),
                        sx + tileSize / 2f - dp(1), sy + tileSize / 2f - dp(1));
                long k = key(x, y);
                boolean known = revealed.contains(k);
                if (hitMines.contains(k)) {
                    p.setColor(0xFFB63D3D);
                } else if (known) {
                    p.setColor((x + y) % 2 == 0 ? 0xFFE2D2B2 : 0xFFD4C19D);
                } else {
                    p.setColor((x + y) % 2 == 0 ? light : dark);
                }
                c.drawRoundRect(r, dp(5), dp(5), p);
                if (known) {
                    int number = numberAt(x, y);
                    if (number > 0) {
                        p.setColor(numberColor(number));
                        p.setTextAlign(Paint.Align.CENTER);
                        p.setTypeface(android.graphics.Typeface.create("sans-serif-black", android.graphics.Typeface.BOLD));
                        p.setTextSize(dp(24));
                        c.drawText(String.valueOf(number), sx, sy + dp(8), p);
                    } else if (number == 0) {
                        p.setColor(0x337FBA9B);
                        c.drawCircle(sx, sy, dp(3), p);
                    }
                }
                if (flags.contains(k)) drawFlag(c, sx, sy, accent);
            }
        }
        drawPlayer(c, getWidth() / 2f, getHeight() / 2f, centerX, centerY);
    }

    private int numberColor(int n) {
        switch (n) {
            case 1: return 0xFF245A9B;
            case 2: return 0xFF287044;
            case 3: return 0xFFB52D2D;
            case 4: return 0xFF56368B;
            case 5: return 0xFF9A4E16;
            case 6: return 0xFF176D70;
            case 7: return 0xFF49412E;
            case 8: return 0xFF454B55;
            default: return 0xFF8E2525;
        }
    }

    private void drawFlag(Canvas c, float x, float y, int accent) {
        p.setColor(0xFF18201F);
        p.setStrokeWidth(dp(2.5f));
        p.setStrokeCap(Paint.Cap.ROUND);
        c.drawLine(x - dp(7), y + dp(13), x + dp(7), y + dp(13), p);
        c.drawLine(x, y - dp(13), x, y + dp(13), p);
        p.setColor(accent);
        c.drawRect(x, y - dp(13), x + dp(15), y - dp(3), p);
    }

    private void drawPlayer(Canvas c, float x, float y, int tileX, int tileY) {
        long playerTile = key(tileX, tileY);
        if (revealed.contains(playerTile)) {
            int number = numberAt(tileX, tileY);
            String label = String.valueOf(number);
            float badgeWidth = dp(38);
            RectF badge = new RectF(x - badgeWidth / 2f, y - dp(48), x + badgeWidth / 2f, y - dp(25));
            p.setColor(0xF022302B);
            c.drawRoundRect(badge, dp(9), dp(9), p);
            p.setColor(number > 0 ? numberColor(number) : 0xFFE9E2D2);
            p.setTextAlign(Paint.Align.CENTER);
            p.setTypeface(android.graphics.Typeface.create("sans-serif-black", android.graphics.Typeface.BOLD));
            p.setTextSize(dp(16));
            c.drawText(label, x, badge.centerY() + dp(5), p);
            p.setTypeface(android.graphics.Typeface.DEFAULT);
        }
        p.setColor(0x55000000);
        c.drawCircle(x, y + dp(4), dp(17), p);
        p.setColor(0xFFF3F0E7);
        c.drawCircle(x, y, dp(13), p);
        p.setColor(0xFF18221F);
        c.drawCircle(x - dp(4), y - dp(2), dp(2), p);
        c.drawCircle(x + dp(4), y - dp(2), dp(2), p);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(dp(1.7f));
        c.drawArc(new RectF(x - dp(5), y - dp(1), x + dp(5), y + dp(7)), 15, 150, false, p);
        p.setStyle(Paint.Style.FILL);
    }

    private void drawHud(Canvas c) {
        float pad = dp(16);
        p.setColor(0xDD17231F);
        c.drawRoundRect(new RectF(pad, pad, pad + dp(48), pad + dp(48)), dp(15), dp(15), p);
        p.setColor(0xFFF2F2EA);
        p.setTextAlign(Paint.Align.CENTER);
        p.setTextSize(dp(25));
        c.drawText("Ⅱ", pad + dp(24), pad + dp(32), p);

        p.setColor(0xDD17231F);
        c.drawRoundRect(new RectF(pad + dp(58), pad, pad + dp(106), pad + dp(48)), dp(15), dp(15), p);
        p.setColor(0xFFE8C77A);
        p.setTextSize(dp(23));
        c.drawText("★", pad + dp(82), pad + dp(32), p);

        p.setColor(0xDD17231F);
        RectF timer = new RectF(getWidth() / 2f - dp(66), pad, getWidth() / 2f + dp(66), pad + dp(42));
        c.drawRoundRect(timer, dp(14), dp(14), p);
        p.setColor(0xFFF2F2EA);
        p.setTextSize(dp(17));
        c.drawText(formatTime(getElapsed()), getWidth() / 2f, pad + dp(27), p);

        drawDirectionPad(c);

        p.setTextAlign(Paint.Align.LEFT);
        p.setColor(0x99FFFFFF);
        p.setTextSize(dp(11));
        c.drawText("DISCOVERED  " + discoveredTotal, pad, getHeight() - dp(18), p);
    }

    private void drawDirectionPad(Canvas c) {
        float cx = dp(100), cy = getHeight() - dp(145), size = dp(58), gap = dp(14);
        drawDirectionButton(c, new RectF(cx - size / 2f, cy - size - gap, cx + size / 2f, cy - gap), "↑");
        drawDirectionButton(c, new RectF(cx - size - gap, cy - size / 2f, cx - gap, cy + size / 2f), "←");
        drawDirectionButton(c, new RectF(cx + gap, cy - size / 2f, cx + size + gap, cy + size / 2f), "→");
        drawDirectionButton(c, new RectF(cx - size / 2f, cy + gap, cx + size / 2f, cy + size + gap), "↓");
    }

    private void drawDirectionButton(Canvas c, RectF r, String arrow) {
        p.setColor(0xEE263B34);
        c.drawRoundRect(r, dp(11), dp(11), p);
        p.setColor(0xFFF3EBDD);
        p.setTextAlign(Paint.Align.CENTER);
        p.setTypeface(android.graphics.Typeface.create("sans-serif", android.graphics.Typeface.BOLD));
        p.setTextSize(dp(25));
        c.drawText(arrow, r.centerX(), r.centerY() + dp(9), p);
        p.setTypeface(android.graphics.Typeface.DEFAULT);
    }

    private String formatTime(long ms) {
        long seconds = ms / 1000L;
        return String.format(Locale.US, "%02d:%02d:%02d", seconds / 3600, (seconds / 60) % 60, seconds % 60);
    }

    private void drawAchievementBanner(Canvas c) {
        float w = Math.min(getWidth() - dp(32), dp(300));
        RectF r = new RectF(getWidth() - w - dp(16), getHeight() - dp(182),
                getWidth() - dp(16), getHeight() - dp(128));
        p.setColor(0xF022302B);
        c.drawRoundRect(r, dp(13), dp(13), p);
        p.setColor(0xFFE8C77A);
        p.setTextAlign(Paint.Align.CENTER);
        p.setTextSize(dp(11));
        c.drawText("✦  ACHIEVEMENT UNLOCKED", r.centerX(), r.top + dp(20), p);
        p.setColor(0xFFFFFFFF);
        p.setTextSize(dp(13));
        c.drawText(achievementBanner.replace("Achievement unlocked  •  ", ""), r.centerX(), r.top + dp(40), p);
    }

    private void drawMenu(Canvas c) {
        p.setColor(0xB9000000);
        c.drawRect(0, 0, getWidth(), getHeight(), p);
        float cardW = Math.min(getWidth() - dp(34), dp(370));
        float cardH = Math.min(getHeight() - dp(90), dp(560));
        RectF card = new RectF((getWidth() - cardW) / 2f, (getHeight() - cardH) / 2f,
                (getWidth() + cardW) / 2f, (getHeight() + cardH) / 2f);
        p.setColor(0xFF1C2A25);
        c.drawRoundRect(card, dp(24), dp(24), p);
        p.setTextAlign(Paint.Align.CENTER);
        p.setColor(0xFFF4F0E5);
        p.setTypeface(android.graphics.Typeface.create("sans-serif", android.graphics.Typeface.BOLD));
        p.setTextSize(dp(25));
        String title = screen == PAUSE ? "Paused" : screen == SHOP ? "Flag shop" : screen == SETTINGS ? "Settings" : "Statistics";
        c.drawText(title, card.centerX(), card.top + dp(48), p);
        p.setTypeface(android.graphics.Typeface.DEFAULT);
        if (screen == PAUSE) {
            drawMenuButton(c, card, 0, "Resume", "Continue exploring");
            drawMenuButton(c, card, 1, "Shop", "Unlock flag themes");
            drawMenuButton(c, card, 2, "Settings", "Game preferences");
            drawMenuButton(c, card, 3, "Stats", "Your exploration record");
        } else if (screen == SHOP) {
            p.setTextSize(dp(12));
            p.setColor(0xFFB9C9BE);
            c.drawText("Earn new flag styles by discovering tiles", card.centerX(), card.top + dp(76), p);
            for (int i = 0; i < THEMES.length; i++) {
                float y = card.top + dp(108 + i * 48);
                if (y > card.bottom - dp(62)) break;
                boolean unlocked = unlockedThemes.contains(i);
                p.setColor(unlocked ? THEME_COLORS[i][0] : 0xFF34413B);
                c.drawRoundRect(new RectF(card.left + dp(18), y - dp(21), card.right - dp(18), y + dp(21)), dp(10), dp(10), p);
                p.setColor(0xFFF4F0E5);
                p.setTextAlign(Paint.Align.LEFT);
                p.setTextSize(dp(14));
                c.drawText(THEMES[i] + (unlocked ? (selectedTheme == i ? "  •  EQUIPPED" : "  •  UNLOCKED") : "  •  LOCKED"), card.left + dp(32), y + dp(5), p);
                p.setTextAlign(Paint.Align.RIGHT);
                p.setTextSize(dp(11));
                c.drawText(unlocked ? (selectedTheme == i ? "✓" : "SELECT") : milestoneForTheme(i) + " tiles", card.right - dp(30), y + dp(4), p);
            }
            drawBottomButton(c, card, "Back");
        } else if (screen == SETTINGS) {
            drawInfoRow(c, card, card.top + dp(115), "Haptic feedback", haptics ? "ON" : "OFF");
            drawInfoRow(c, card, card.top + dp(175), "World", "Infinite");
            drawInfoRow(c, card, card.top + dp(235), "Lives", "Unlimited");
            drawBottomButton(c, card, "Back");
        } else {
            drawStat(c, card, card.top + dp(115), "Tiles discovered", String.valueOf(discoveredTotal));
            drawStat(c, card, card.top + dp(175), "Flags placed", String.valueOf(flagsPlacedTotal));
            drawStat(c, card, card.top + dp(235), "Achievements unlocked", String.valueOf(achievements.size()));
            drawStat(c, card, card.top + dp(295), "Time explored", formatTime(getElapsed()));
            drawBottomButton(c, card, "Back");
        }
    }

    private void drawMenuButton(Canvas c, RectF card, int index, String title, String subtitle) {
        float y = card.top + dp(112 + index * 82);
        RectF r = new RectF(card.left + dp(22), y, card.right - dp(22), y + dp(64));
        p.setColor(0xFF2B3D35);
        c.drawRoundRect(r, dp(13), dp(13), p);
        p.setTextAlign(Paint.Align.CENTER);
        p.setColor(0xFFF4F0E5);
        p.setTextSize(dp(17));
        c.drawText(title, r.centerX(), r.top + dp(27), p);
        p.setColor(0xFFB9C9BE);
        p.setTextSize(dp(11));
        c.drawText(subtitle, r.centerX(), r.top + dp(46), p);
    }

    private void drawBottomButton(Canvas c, RectF card, String label) {
        RectF r = new RectF(card.left + dp(22), card.bottom - dp(58), card.right - dp(22), card.bottom - dp(18));
        p.setColor(0xFF496B58);
        c.drawRoundRect(r, dp(12), dp(12), p);
        p.setColor(0xFFFFFFFF);
        p.setTextAlign(Paint.Align.CENTER);
        p.setTextSize(dp(14));
        c.drawText(label, r.centerX(), r.centerY() + dp(5), p);
    }

    private void drawInfoRow(Canvas c, RectF card, float y, String left, String right) {
        p.setTextAlign(Paint.Align.LEFT);
        p.setTextSize(dp(15));
        p.setColor(0xFFF0F0E8);
        c.drawText(left, card.left + dp(28), y, p);
        p.setTextAlign(Paint.Align.RIGHT);
        p.setColor(0xFFE5C47B);
        c.drawText(right, card.right - dp(28), y, p);
    }

    private void drawStat(Canvas c, RectF card, float y, String left, String right) {
        p.setTextAlign(Paint.Align.LEFT);
        p.setTextSize(dp(13));
        p.setColor(0xFFB9C9BE);
        c.drawText(left, card.left + dp(28), y, p);
        p.setTextAlign(Paint.Align.RIGHT);
        p.setTextSize(dp(18));
        p.setColor(0xFFF4F0E5);
        c.drawText(right, card.right - dp(28), y, p);
    }

    private int milestoneForTheme(int theme) {
        if (theme <= 1) return 500;
        int index = theme - 1;
        return index < MILESTONES.length ? MILESTONES[index] : 5000 + (index - MILESTONES.length + 1) * 1000;
    }

    private RectF menuCard() {
        float w = Math.min(getWidth() - dp(34), dp(370));
        float h = Math.min(getHeight() - dp(90), dp(560));
        return new RectF((getWidth() - w) / 2f, (getHeight() - h) / 2f,
                (getWidth() + w) / 2f, (getHeight() + h) / 2f);
    }

    private void toggleFlagAt(int x, int y) {
        long k = key(x, y);
        // Flags are only allowed on tiles that have not been discovered.
        if (revealed.contains(k)) return;
        if (flags.contains(k)) {
            flags.remove(k);
            hitMines.remove(k);
        } else {
            flags.add(k);
            flagsPlacedTotal++;
            hitMines.remove(k);
        }
        if (haptics) performHapticFeedback(android.view.HapticFeedbackConstants.KEYBOARD_TAP);
        saveProgress();
    }

    private void handleMenuTap(float x, float y) {
        RectF card = menuCard();
        if (screen == PAUSE) {
            for (int i = 0; i < 4; i++) {
                float top = card.top + dp(112 + i * 82);
                if (x >= card.left + dp(22) && x <= card.right - dp(22) && y >= top && y <= top + dp(64)) {
                    if (i == 0) resumeGame();
                    else if (i == 1) { screen = SHOP; menuScroll = 0; }
                    else if (i == 2) screen = SETTINGS;
                    else screen = STATS;
                    invalidate();
                    return;
                }
            }
        } else if (screen == SHOP) {
            float top = card.top + dp(87);
            for (int i = 0; i < THEMES.length; i++) {
                float rowY = card.top + dp(108 + i * 48);
                if (rowY > card.bottom - dp(62)) break;
                if (y >= rowY - dp(21) && y <= rowY + dp(21)) {
                    if (unlockedThemes.contains(i)) {
                        selectedTheme = i;
                        saveProgress();
                    }
                    invalidate();
                    return;
                }
            }
            if (y >= card.bottom - dp(62)) { screen = PAUSE; invalidate(); }
        } else if (screen == SETTINGS) {
            if (y > card.top + dp(75) && y < card.top + dp(155)) {
                haptics = !haptics;
                saveProgress();
                invalidate();
                return;
            }
            if (y >= card.bottom - dp(62)) { screen = PAUSE; invalidate(); }
        } else if (screen == STATS) {
            if (y >= card.bottom - dp(62)) { screen = PAUSE; invalidate(); }
        }
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        float x = event.getX(), y = event.getY();
        if (screen != GAME) {
            if (event.getAction() == MotionEvent.ACTION_DOWN) handleMenuTap(x, y);
            return true;
        }
        switch (event.getAction()) {
            case MotionEvent.ACTION_DOWN:
                if (x < dp(78) && y < dp(78)) {
                    openPause();
                    invalidate();
                    return true;
                }
                if (handleDirectionTap(x, y)) {
                    invalidate();
                    return true;
                }
                int tx = Math.round(playerX + (x - getWidth() / 2f) / tileSize);
                int ty = Math.round(playerY + (y - getHeight() / 2f) / tileSize);
                if (!started) {
                    started = true;
                    startClock();
                }
                toggleFlagAt(tx, ty);
                invalidate();
                return true;
            case MotionEvent.ACTION_MOVE:
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                return true;
        }
        return true;
    }

    private boolean handleDirectionTap(float x, float y) {
        float cx = dp(100), cy = getHeight() - dp(145), size = dp(58), gap = dp(6);
        if (new RectF(cx - size / 2f, cy - size - gap, cx + size / 2f, cy - gap).contains(x, y)) {
            movePlayer(0, -1); return true;
        }
        if (new RectF(cx - size - gap, cy - size / 2f, cx - gap, cy + size / 2f).contains(x, y)) {
            movePlayer(-1, 0); return true;
        }
        if (new RectF(cx + gap, cy - size / 2f, cx + size + gap, cy + size / 2f).contains(x, y)) {
            movePlayer(1, 0); return true;
        }
        if (new RectF(cx - size / 2f, cy + gap, cx + size / 2f, cy + size + gap).contains(x, y)) {
            movePlayer(0, 1); return true;
        }
        return false;
    }

    private void movePlayer(int dx, int dy) {
        long now = SystemClock.elapsedRealtime();
        if (lastDirectionMoveAt > 0L && now - lastDirectionMoveAt < 250L) return;
        lastDirectionMoveAt = now;
        if (!started) {
            started = true;
            startClock();
        }
        playerX += dx;
        playerY += dy;
        checkPlayerTile();
        if (haptics) performHapticFeedback(android.view.HapticFeedbackConstants.KEYBOARD_TAP);
        saveProgress();
    }
}
