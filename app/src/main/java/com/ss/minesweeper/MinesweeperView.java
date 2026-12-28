package com.ss.minesweeper;

import android.app.AlertDialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.os.SystemClock;
import android.text.InputType;
import android.view.MotionEvent;
import android.view.View;
import android.widget.EditText;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

public class MinesweeperView extends View {
    private static final int GAME = 0, PAUSE = 1, SHOP = 2, SETTINGS = 3, STATS = 4, ACHIEVEMENTS = 5, FORM_PREVIEW = 6;
    private static final String[] FLAG_FORMS = {"Classic", "Square", "Circle", "Long Staff", "Diamond", "Triangle", "Pennant", "Wave", "Heart", "Banner", "Star", "Arrow", "Split", "Leaf", "Lightning", "Crown"};
    // TEMPORARY TEST MODE: every form is available without tile requirements.
    private static final int[] FORM_MILESTONES = {0, 250, 500, 750, 1000, 1250, 1500, 1750, 2000, 2250, 2500, 2750, 3000, 3250, 3500, 3750};
    private static final int[] MILESTONES = {100, 250, 500, 750, 1000, 1250, 1500, 2000, 2500, 3000, 3500, 4000, 4500, 5000, 5500, 6000, 6500, 7000, 7500, 8000, 9000, 10000, 11000, 12000, 13000, 14000, 15000};
    // TEMPORARY TEST MODE: every theme is available without tile requirements.
    private static final int[] THEME_MILESTONES = {0, 500, 1000, 1500, 2000, 2500, 3000, 3500, 4000, 4500, 5000, 5500, 6000, 6500, 7000, 7500, 8000};
    private static final String[] THEMES = {"Classic", "Red", "Orange", "Yellow", "Light Green", "Dark Green", "Light Blue", "Dark Blue", "Purple", "Pink", "White", "Gray", "Black", "Brown", "Christmas", "Halloween", "Rainbow"};
    private static final int[][] THEME_COLORS = {
            {0xFF31594B, 0xFF24463B, 0xFFE34B4B},
            {0xFF9B3535, 0xFF762626, 0xFFFF7777},
            {0xFFB9682B, 0xFF8F4A1F, 0xFFFFB45C},
            {0xFFB59A32, 0xFF8C7523, 0xFFFFE477},
            {0xFF568C55, 0xFF3B6C3D, 0xFFB2E99C},
            {0xFF285A3D, 0xFF1C432D, 0xFF70B987},
            {0xFF68AFC7, 0xFF438AA8, 0xFFC1F0FF},
            {0xFF315D91, 0xFF23466F, 0xFF80B7F0},
            {0xFF704B9A, 0xFF523675, 0xFFC7A1F2},
            {0xFFB96D91, 0xFF914D70, 0xFFFFB6D2},
            {0xFFE5E5DF, 0xFFC9CAC5, 0xFFFFFFFF},
            {0xFF777D7B, 0xFF555B59, 0xFFB8BFBC},
            {0xFF343638, 0xFF202224, 0xFF000000},
            {0xFF79563C, 0xFF593D2B, 0xFFC99A6B},
            {0xFF315B45, 0xFF203F32, 0xFFE45B55},
            {0xFFB97843, 0xFFA96A3B, 0xFF292522},
            {0xFF31594B, 0xFF24463B, 0xFFE34B4B}
    };

    private final Paint p = new Paint(3);
    private final SharedPreferences prefs;
    private final HashSet<Long> revealed = new HashSet<>();
    private final HashSet<Long> flags = new HashSet<>();
    private final HashSet<Long> hitMines = new HashSet<>();
    private final HashSet<String> achievements = new HashSet<>();
    private final HashSet<Integer> unlockedThemes = new HashSet<>();
    private int screen = GAME;
    private int selectedTheme = 0;
    private int selectedForm = 0;
    private int previewForm = 0;
    private boolean shopFormsTab = false;
    private int menuScroll = 0;
    private float menuTouchStartY = 0f;
    private float menuLastY = 0f;
    private float menuTouchStartX = 0f;
    private boolean menuDragging = false;
    private boolean started = false;
    private boolean haptics = true;
    // Lives: 0 = infinite, 1 = custom amount, 2 = hardcore.
    private int livesMode = 0;
    private int configuredLives = 3;
    private int currentLives = 3;
    // World: 0 = infinite, 1 = classic, 2 = brutal.
    private int worldMode = 0;
    private long roundSeed = 1L;
    private final HashSet<Long> boardMines = new HashSet<>();
    // Brutal map chunks are 30x16 tiles; (0,0) is the original board.
    private final HashSet<Long> brutalChunks = new HashSet<>();
    private boolean paused = false;
    private float playerX = 0f, playerY = 0f;
    private int worldOriginX = 0, worldOriginY = 0;
    private long lastFrame = 0L;
    private long lastDirectionMoveAt = 0L;
    private long elapsedBefore = 0L;
    private long activeSince = 0L;
    private long discoveredTotal = 0L;
    private long flagsPlacedTotal = 0L;
    private long correctFlagsTotal = 0L, roundsPlayed = 0L, currentStreak = 0L, longestStreak = 0L, comboPoints = 0L, hardcoreFieldsDiscovered = 0L;
    private final long[] bestModeStreak = new long[4];
    private static final String[] ACHIEVEMENT_IDS = {"first_field","first_flag","correct_flags_10","correct_flags_50","hardcore_100","streak_10","streak_25","rounds_5","classic_round","brutal_round","fields_100","fields_500","fields_1000","fields_2500","fields_5000","fields_10000","fields_15000"};
    private static final String[] ACHIEVEMENT_NAMES = {"First Steps","Bullseye","Sharp Eyes","Flag Master","Hardcore Explorer","On a Roll","Unstoppable","Regular Explorer","Classic Conqueror","Brutal Survivor","100 Fields Discovered","500 Fields Discovered","1,000 Fields Discovered","2,500 Fields Discovered","5,000 Fields Discovered","10,000 Fields Discovered","15,000 Fields Discovered"};
    private static final String[] ACHIEVEMENT_DESCRIPTIONS = {"Discover your first field","Place your first flag on a mine","Correctly flag 10 mines","Correctly flag 50 mines","Discover 100 fields in Hardcore","Reach a 10-field streak","Reach a 25-field streak","Play 5 rounds","Complete a Classic round","Complete a Brutal round","Discover 100 fields","Discover 500 fields","Discover 1,000 fields","Discover 2,500 fields","Discover 5,000 fields","Discover 10,000 fields","Discover 15,000 fields"};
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
            startNewRound(false);
        }
        checkAchievements();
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
        correctFlagsTotal = prefs.getLong("correct_flags", 0L);
        hardcoreFieldsDiscovered = prefs.getLong("hardcore_fields", 0L);
        roundsPlayed = prefs.getLong("rounds_played", 0L);
        currentStreak = prefs.getLong("current_streak", 0L);
        longestStreak = prefs.getLong("longest_streak", 0L);
        comboPoints = prefs.getLong("combo_points", 0L);
        for (int i = 0; i < bestModeStreak.length; i++) bestModeStreak[i] = prefs.getLong("best_streak_" + i, 0L);
        playerX = Math.round(prefs.getFloat("player_x", 0f));
        playerY = Math.round(prefs.getFloat("player_y", 0f));
        worldOriginX = prefs.getInt("world_origin_x", 0);
        worldOriginY = prefs.getInt("world_origin_y", 0);
        selectedTheme = prefs.getInt("theme", 0);
        selectedForm = prefs.getInt("flag_form", 0);
        haptics = prefs.getBoolean("haptics", true);
        livesMode = Math.max(0, Math.min(2, prefs.getInt("lives_mode", 0)));
        configuredLives = Math.max(1, Math.min(999, prefs.getInt("configured_lives", 3)));
        currentLives = Math.max(1, Math.min(999, prefs.getInt("current_lives", configuredLives)));
        worldMode = Math.max(0, Math.min(2, prefs.getInt("world_mode", 0)));
        roundSeed = prefs.getLong("round_seed", System.currentTimeMillis());
        if (worldMode != 0) {
            if (worldMode == 2) brutalChunks.addAll(readLongSet(prefs.getStringSet("brutal_chunks", null)));
            generateFiniteBoard();
        }
        revealed.addAll(readLongSet(prefs.getStringSet("revealed", null)));
        flags.addAll(readLongSet(prefs.getStringSet("flags", null)));
        hitMines.addAll(readLongSet(prefs.getStringSet("hit", null)));
        for (String value : prefs.getStringSet("achievements", new HashSet<String>())) {
            if (value.startsWith("a_")) achievements.add(value.substring(2));
            else {
                try { int oldTarget = Integer.parseInt(value); if (oldTarget > 0) achievements.add("fields_" + oldTarget); }
                catch (NumberFormatException ignored) { }
            }
        }
        // Rebuild theme unlocks from the current tile total so old test-mode unlocks do not remain.
        unlockedThemes.clear();
        for (int i = 0; i < THEMES.length; i++) {
            if (discoveredTotal >= THEME_MILESTONES[i]) unlockedThemes.add(i);
        }
        if (selectedTheme < 0 || selectedTheme >= THEMES.length || !unlockedThemes.contains(selectedTheme)) selectedTheme = 0;
        if (selectedForm < 0 || selectedForm >= FLAG_FORMS.length || discoveredTotal < FORM_MILESTONES[selectedForm]) selectedForm = 0;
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
        e.putLong("correct_flags", correctFlagsTotal);
        e.putLong("hardcore_fields", hardcoreFieldsDiscovered);
        e.putLong("rounds_played", roundsPlayed);
        e.putLong("current_streak", currentStreak);
        e.putLong("longest_streak", longestStreak);
        e.putLong("combo_points", comboPoints);
        for (int i = 0; i < bestModeStreak.length; i++) e.putLong("best_streak_" + i, bestModeStreak[i]);
        e.putFloat("player_x", playerX);
        e.putFloat("player_y", playerY);
        e.putInt("world_origin_x", worldOriginX);
        e.putInt("world_origin_y", worldOriginY);
        e.putInt("theme", selectedTheme);
        e.putInt("flag_form", selectedForm);
        e.putBoolean("haptics", haptics);
        e.putInt("lives_mode", livesMode);
        e.putInt("configured_lives", configuredLives);
        e.putInt("current_lives", currentLives);
        e.putInt("world_mode", worldMode);
        e.putLong("round_seed", roundSeed);
        e.putStringSet("brutal_chunks", stringSetFromLongs(brutalChunks));
        e.putStringSet("revealed", stringSetFromLongs(revealed));
        e.putStringSet("flags", stringSetFromLongs(flags));
        e.putStringSet("hit", stringSetFromLongs(hitMines));
        HashSet<String> a = new HashSet<>();
        for (String value : achievements) a.add("a_" + value);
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
        } else if (screen == FORM_PREVIEW) {
            screen = SHOP;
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

    private boolean isInsideBoard(int x, int y) {
        if (worldMode == 0) return true;
        if (worldMode == 1) return x >= 0 && x < 30 && y >= 0 && y < 16;
        int chunkX = Math.floorDiv(x, 30);
        int chunkY = Math.floorDiv(y, 16);
        return brutalChunks.contains(key(chunkX, chunkY));
    }

    private boolean isMine(int x, int y) {
        if (worldMode != 0) return boardMines.contains(key(x, y));
        int relativeX = x - worldOriginX;
        int relativeY = y - worldOriginY;
        int ring = Math.max(Math.abs(relativeX), Math.abs(relativeY));
        if (ring <= 1) return false;
        if (ring == 3) return ((relativeX + relativeY) & 1) == 0;
        long seed = mix((((long) relativeX) * 0x9E3779B97F4A7C15L) ^ (((long) relativeY) * 0xC2B2AE3D27D4EB4FL) ^ roundSeed ^ 0x53534D494E45534CL);
        double value = (seed >>> 11) * 0x1.0p-53;
        return value < 0.12;
    }

    private void generateFiniteBoard() {
        boardMines.clear();
        if (worldMode == 0) return;
        if (worldMode == 2) {
            if (brutalChunks.isEmpty()) brutalChunks.add(key(0, 0));
            for (long chunk : new HashSet<>(brutalChunks)) generateBrutalChunk(keyX(chunk), keyY(chunk));
            return;
        }
        java.util.Random random = new java.util.Random(roundSeed);
        ArrayList<Long> eligible = new ArrayList<>();
        for (int y = 0; y < 16; y++) for (int x = 0; x < 30; x++) {
            if (Math.max(Math.abs(x - worldOriginX), Math.abs(y - worldOriginY)) > 1) eligible.add(key(x, y));
        }
        if (worldMode == 1) {
            java.util.Collections.shuffle(eligible, random);
            for (int i = 0; i < 99 && i < eligible.size(); i++) boardMines.add(eligible.get(i));
        } 
    }

    private void generateBrutalChunk(int chunkX, int chunkY) {
        long chunkSeed = mix(roundSeed ^ (((long) chunkX) * 0x9E3779B97F4A7C15L)
                ^ (((long) chunkY) * 0xC2B2AE3D27D4EB4FL));
        java.util.Random random = new java.util.Random(chunkSeed);
        ArrayList<Long> candidates = new ArrayList<>();
        int left = chunkX * 30, top = chunkY * 16;
        for (int y = top; y < top + 16; y++) {
            for (int x = left; x < left + 30; x++) {
                // Keep the original starting clearing safe in the first chunk.
                if (chunkX == 0 && chunkY == 0
                        && Math.max(Math.abs(x - worldOriginX), Math.abs(y - worldOriginY)) <= 1) continue;
                candidates.add(key(x, y));
            }
        }
        java.util.Collections.shuffle(candidates, random);
        int mineCount = 260 + random.nextInt(61);
        for (int i = 0; i < mineCount && i < candidates.size(); i++) boardMines.add(candidates.get(i));
    }

    private void trySpawnBrutalChunk() {
        if (worldMode != 2 || Math.random() >= 0.0015) return;
        int[][] directions = {{1,0},{-1,0},{0,1},{0,-1}};
        java.util.ArrayList<Long> choices = new java.util.ArrayList<>();
        for (long chunk : brutalChunks) {
            int cx = keyX(chunk), cy = keyY(chunk);
            for (int[] d : directions) {
                long next = key(cx + d[0], cy + d[1]);
                if (!brutalChunks.contains(next) && !choices.contains(next)) choices.add(next);
            }
        }
        if (choices.isEmpty()) return;
        long next = choices.get(new java.util.Random(roundSeed ^ SystemClock.elapsedRealtime()).nextInt(choices.size()));
        brutalChunks.add(next);
        generateBrutalChunk(keyX(next), keyY(next));
        saveProgress();
    }

    private void startNewRound(boolean keepClock) {
        revealed.clear();
        flags.clear();
        hitMines.clear();
        java.util.Random random = new java.util.Random();
        long previousSeed = roundSeed;
        do { roundSeed = random.nextLong(); } while (roundSeed == previousSeed);
        if (worldMode == 2) brutalChunks.clear();
        roundsPlayed++;
        currentStreak = 0L;
        if (worldMode == 0) {
            worldOriginX = random.nextInt(200001) - 100000;
            worldOriginY = random.nextInt(200001) - 100000;
            playerX = worldOriginX;
            playerY = worldOriginY;
        } else {
            worldOriginX = random.nextInt(30);
            worldOriginY = random.nextInt(16);
            playerX = worldOriginX;
            playerY = worldOriginY;
            generateFiniteBoard();
        }
        currentLives = livesMode == 2 ? 1 : configuredLives;
        started = keepClock;
        if (!keepClock) {
            elapsedBefore = 0L;
            activeSince = 0L;
        }
        revealSpawnTile(worldOriginX, worldOriginY);
        if (started && !paused && screen == GAME) startClock();
        saveProgress();
        invalidate();
    }

    private void revealSpawnTile(int x, int y) {
        long k = key(x, y);
        if (!isMine(x, y) && revealed.add(k)) {
            discoveredTotal++;
            registerSafeDiscovery();
            checkAchievements();
        }
    }

    private void checkRoundComplete() {
        if (worldMode != 0) {
            int boardTiles = worldMode == 1 ? 30 * 16 : brutalChunks.size() * 30 * 16;
            if (revealed.size() >= boardTiles - boardMines.size()) {
                if (worldMode == 1) unlockAchievement("classic_round");
                if (worldMode == 2) unlockAchievement("brutal_round");
                startNewRound(true);
            }
        }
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
            if (!isInsideBoard(cx, cy) || flags.contains(current) || revealed.contains(current) || isMine(cx, cy)) continue;
            if (!revealed.add(current)) continue;
            discoveredTotal++;
            registerSafeDiscovery();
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
        if (changed) {
            checkAchievements();
            if (worldMode == 2) trySpawnBrutalChunk();
            checkRoundComplete();
        }
    }

    private void checkPlayerTile() {
        int x = Math.round(playerX), y = Math.round(playerY);
        long k = key(x, y);
        if (flags.contains(k)) return;
        if (isMine(x, y)) {
            currentStreak = 0L;
            if (hitMines.add(k) && livesMode != 0) {
                currentLives = Math.max(0, currentLives - 1);
                if (currentLives == 0) {
                    startNewRound(true);
                    return;
                }
            }
            saveProgress();
            return;
        }
        revealAt(x, y);
    }

    private int nextMilestone(int index) {
        if (index < MILESTONES.length) return MILESTONES[index];
        return 5000 + (index - MILESTONES.length + 1) * 1000;
    }

    private int streakCategory() {
        if (livesMode == 2) return 3;
        return worldMode == 1 ? 1 : worldMode == 2 ? 2 : 0;
    }

    private void registerSafeDiscovery() {
        if (livesMode == 2) hardcoreFieldsDiscovered++;
        currentStreak++;
        comboPoints += Math.min(5L, 1L + (currentStreak - 1L) / 5L);
        if (currentStreak > longestStreak) longestStreak = currentStreak;
        int category = streakCategory();
        if (currentStreak > bestModeStreak[category]) bestModeStreak[category] = currentStreak;
        if (currentStreak >= 10) unlockAchievement("streak_10");
        if (currentStreak >= 25) unlockAchievement("streak_25");
        if (hardcoreFieldsDiscovered >= 100) unlockAchievement("hardcore_100");
        saveProgress();
    }

    private void unlockAchievement(String id) {
        if (!achievements.add(id)) return;
        int index = -1;
        for (int i = 0; i < ACHIEVEMENT_IDS.length; i++) if (ACHIEVEMENT_IDS[i].equals(id)) { index = i; break; }
        achievementBanner = "Achievement unlocked  •  " + (index >= 0 ? ACHIEVEMENT_NAMES[index] : id);
        achievementBannerUntil = SystemClock.elapsedRealtime() + 3200L;
        saveProgress();
        if (haptics) performHapticFeedback(android.view.HapticFeedbackConstants.KEYBOARD_TAP);
    }

    private void checkAchievements() {
        if (discoveredTotal >= 1) unlockAchievement("first_field");
        if (discoveredTotal >= 100) unlockAchievement("fields_100");
        if (discoveredTotal >= 500) unlockAchievement("fields_500");
        if (discoveredTotal >= 1000) unlockAchievement("fields_1000");
        if (discoveredTotal >= 2500) unlockAchievement("fields_2500");
        if (discoveredTotal >= 5000) unlockAchievement("fields_5000");
        if (discoveredTotal >= 10000) unlockAchievement("fields_10000");
        if (discoveredTotal >= 15000) unlockAchievement("fields_15000");
        if (correctFlagsTotal >= 1) unlockAchievement("first_flag");
        if (correctFlagsTotal >= 10) unlockAchievement("correct_flags_10");
        if (correctFlagsTotal >= 50) unlockAchievement("correct_flags_50");
        if (roundsPlayed >= 5) unlockAchievement("rounds_5");
        for (int i = 1; i < THEME_MILESTONES.length; i++) {
            if (discoveredTotal >= THEME_MILESTONES[i] && !unlockedThemes.contains(i)) {
                unlockedThemes.add(i);
                achievementBanner = THEMES[i] + " flag unlocked!";
                achievementBannerUntil = SystemClock.elapsedRealtime() + 3200L;
                saveProgress();
            }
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
                if (!isInsideBoard(x, y)) continue;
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
                } else if (theme == 15) {
                    // Halloween uses a calm orange-only tile surface.
                    p.setColor((x + y) % 2 == 0 ? light : dark);
                } else if (theme == 16) {
                    p.setColor(rainbowColor(x, y, 0x51A7L));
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
                if (flags.contains(k)) drawFlag(c, sx, sy, theme == 16 ? rainbowColor(x, y, 0xF1A6L) : accent);
            }
        }
        drawPlayer(c, getWidth() / 2f, getHeight() / 2f, centerX, centerY);
    }

    private int rainbowColor(int x, int y, long salt) {
        int[] colors = {0xFFD98278, 0xFFE0A66F, 0xFFE0CB78, 0xFF91B58A, 0xFF80B7B0, 0xFF829FC4, 0xFFA18DBB, 0xFFC18FA9};
        long value = mix((((long) x) * 0x9E3779B97F4A7C15L) ^ (((long) y) * 0xC2B2AE3D27D4EB4FL) ^ salt);
        return colors[(int) Math.floorMod(value, colors.length)];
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
        drawFormPreview(c, x - dp(6), y - dp(2), selectedForm, accent);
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
        if (livesMode != 0) drawLivesHud(c);
        if (currentStreak > 1) {
            p.setColor(0xDD17231F);
            RectF combo = new RectF(getWidth() / 2f - dp(65), pad + dp(50), getWidth() / 2f + dp(65), pad + dp(82));
            c.drawRoundRect(combo, dp(11), dp(11), p);
            p.setTextAlign(Paint.Align.CENTER);
            p.setColor(0xFFE8C77A);
            p.setTextSize(dp(12));
            long multiplier = Math.min(5L, 1L + (currentStreak - 1L) / 5L);
            c.drawText(currentStreak + " STREAK  •  " + multiplier + "x", combo.centerX(), combo.centerY() + dp(4), p);
        }
    }

    private void drawLivesHud(Canvas c) {
        float x = getWidth() - dp(52), y = getHeight() - dp(40);
        android.graphics.Path heart = new android.graphics.Path();
        heart.moveTo(x, y + dp(12));
        heart.cubicTo(x - dp(31), y - dp(7), x - dp(19), y - dp(27), x, y - dp(13));
        heart.cubicTo(x + dp(19), y - dp(27), x + dp(31), y - dp(7), x, y + dp(12));
        heart.close();
        p.setColor(0x99F0444F);
        c.drawPath(heart, p);
        p.setColor(0xCCFFFFFF);
        p.setTextAlign(Paint.Align.LEFT);
        p.setTypeface(android.graphics.Typeface.create("sans-serif", android.graphics.Typeface.BOLD));
        p.setTextSize(dp(17));
        c.drawText(String.valueOf(currentLives), x + dp(21), y + dp(5), p);
        p.setTypeface(android.graphics.Typeface.DEFAULT);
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
        p.setColor(0xD9000000);
        c.drawRect(0, 0, getWidth(), getHeight(), p);
        RectF card = menuCard();
        p.setColor(0xFF17231F);
        c.drawRoundRect(card, dp(25), dp(25), p);
        p.setColor(0xFF344A3F);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(dp(1));
        c.drawRoundRect(card, dp(25), dp(25), p);
        p.setStyle(Paint.Style.FILL);

        p.setTextAlign(Paint.Align.CENTER);
        p.setColor(0xFFE8C77A);
        p.setTextSize(dp(10));
        p.setTypeface(android.graphics.Typeface.create("sans-serif", android.graphics.Typeface.BOLD));
        c.drawText("S • S   /   MINESWEEPER", card.centerX(), card.top + dp(27), p);
        p.setColor(0xFFF4F0E5);
        p.setTextSize(dp(25));
        String title = screen == PAUSE ? "Paused" : screen == SHOP ? "Customize" : screen == FORM_PREVIEW ? "Flag preview" : screen == SETTINGS ? "Settings" : screen == STATS ? "Statistics" : "Achievements";
        c.drawText(title, card.centerX(), card.top + dp(57), p);
        p.setTypeface(android.graphics.Typeface.DEFAULT);
        p.setColor(0xFF9FB5A8);
        p.setTextSize(dp(11));
        String subtitle = screen == PAUSE ? "Take a breather, explorer" :
                screen == SHOP ? "Make every marker your own" : screen == FORM_PREVIEW ? FLAG_FORMS[previewForm] + "  •  preview" :
                screen == SETTINGS ? "Make the world feel right" :
                screen == STATS ? "Your journey so far" : "Small steps, big discoveries";
        c.drawText(subtitle, card.centerX(), card.top + dp(79), p);
        p.setColor(0xFF536B5C);
        c.drawLine(card.left + dp(22), card.top + dp(94), card.right - dp(22), card.top + dp(94), p);

        if (screen == FORM_PREVIEW) {
            drawCloseButton(c, card);
            float cx = card.centerX(), cy = card.centerY() - dp(12);
            p.setColor(0xFF293B32);
            c.drawRoundRect(new RectF(cx - dp(74), cy - dp(72), cx + dp(74), cy + dp(72)), dp(22), dp(22), p);
            drawFormPreview(c, cx, cy, previewForm, THEME_COLORS[selectedTheme][2]);
            p.setColor(0xFFB9C9BE); p.setTextAlign(Paint.Align.CENTER); p.setTextSize(dp(11));
            c.drawText("Your flags will use this shape", cx, cy + dp(105), p);
        } else if (screen == PAUSE) {
            drawMenuButton(c, card, 0, "Resume", "Back to exploring");
            drawMenuButton(c, card, 1, "Flag shop", "Preview and equip flag styles");
            drawMenuButton(c, card, 2, "Settings", "Game preferences");
            drawMenuButton(c, card, 3, "Statistics", "Your exploration record");
            drawMenuButton(c, card, 4, "Achievements", "Milestones and rewards");
        } else if (screen == SHOP) {
            drawCloseButton(c, card);
            drawShopTabs(c, card);
            c.save();
            c.clipRect(card.left + dp(8), card.top + dp(145), card.right - dp(8), card.bottom - dp(16));
            if (!shopFormsTab) {
                for (int i = 0; i < THEMES.length; i++) {
                    float y = card.top + dp(166 + i * 38) - menuScroll;
                    if (y < card.top + dp(128) || y > card.bottom + dp(28)) continue;
                    boolean unlocked = unlockedThemes.contains(i);
                    RectF row = new RectF(card.left + dp(16), y - dp(15), card.right - dp(16), y + dp(15));
                    p.setColor(unlocked ? 0xFF2A4035 : 0xFF222F2A); c.drawRoundRect(row, dp(9), dp(9), p);
                    p.setColor(i == 15 ? 0xFFFF7900 : THEME_COLORS[i][2]); c.drawCircle(row.left + dp(15), y, dp(6), p);
                    p.setTextAlign(Paint.Align.LEFT); p.setColor(unlocked ? 0xFFF4F0E5 : 0xFF8C9B91); p.setTextSize(dp(11));
                    c.drawText(THEMES[i], row.left + dp(29), y + dp(4), p);
                    p.setTextAlign(Paint.Align.RIGHT); p.setTextSize(dp(8));
                    p.setColor(unlocked && selectedTheme == i ? 0xFFE8C77A : 0xFFB9C9BE);
                    c.drawText(unlocked ? (selectedTheme == i ? "EQUIPPED" : "TAP TO EQUIP") : milestoneForTheme(i) + " tiles", row.right - dp(10), y + dp(4), p);
                }
            } else {
                for (int i = 0; i < FLAG_FORMS.length; i++) {
                    float y = card.top + dp(166 + i * 38) - menuScroll;
                    if (y < card.top + dp(128) || y > card.bottom + dp(28)) continue;
                    boolean unlocked = discoveredTotal >= FORM_MILESTONES[i];
                    RectF row = new RectF(card.left + dp(16), y - dp(15), card.right - dp(16), y + dp(15));
                    p.setColor(unlocked ? 0xFF2A4035 : 0xFF222F2A); c.drawRoundRect(row, dp(9), dp(9), p);
                    p.setTextAlign(Paint.Align.LEFT); p.setColor(unlocked ? 0xFFF4F0E5 : 0xFF8C9B91); p.setTextSize(dp(11));
                    c.drawText(FLAG_FORMS[i], row.left + dp(13), y + dp(4), p);
                    p.setTextAlign(Paint.Align.RIGHT); p.setTextSize(dp(8));
                    if (unlocked) {
                        p.setColor(selectedForm == i ? 0xFFE8C77A : 0xFFB9C9BE);
                        c.drawText(selectedForm == i ? "EQUIPPED" : "TAP TO EQUIP", row.right - dp(42), y + dp(4), p);
                    } else {
                        p.setColor(0xFF9AA99F); c.drawText(FORM_MILESTONES[i] + " tiles", row.right - dp(42), y + dp(4), p);
                    }
                    drawEye(c, row.right - dp(17), y);
                }
            }
            c.restore();
        } else if (screen == SETTINGS) {
            drawCloseButton(c, card);
            drawSettingsRow(c, card, card.top + dp(132), "Haptic feedback", haptics ? "ON" : "OFF", "Tap to toggle");
            String worldLabel = worldMode == 0 ? "INFINITE" : worldMode == 1 ? "CLASSIC" : "BRUTAL";
            String worldHint = worldMode == 0 ? "Explore without borders" : worldMode == 1 ? "30 x 16  •  99 mines" : "30 x 16  •  clustered mines";
            drawSettingsRow(c, card, card.top + dp(202), "World size", worldLabel, worldHint);
            String livesLabel = livesMode == 0 ? "INFINITE" : livesMode == 2 ? "HARDCORE" : configuredLives + " LIVES";
            String livesHint = livesMode == 0 ? "No game over" : livesMode == 2 ? "One life  •  flags stay locked" : "Lose one life on each mine";
            drawSettingsRow(c, card, card.top + dp(272), "Lives", livesLabel, livesHint);
        } else if (screen == STATS) {
            drawCloseButton(c, card);
            c.save();
            c.clipRect(card.left + dp(8), card.top + dp(105), card.right - dp(8), card.bottom - dp(14));
            String[] labels = {"Fields discovered","Flags placed","Correct flags","Rounds played","Current streak","Longest streak","Best streak • Infinite","Best streak • Classic","Best streak • Brutal","Best streak • Hardcore","Combo points","Time explored","Achievements"};
            String[] values = {String.valueOf(discoveredTotal),String.valueOf(flagsPlacedTotal),String.valueOf(correctFlagsTotal),String.valueOf(roundsPlayed),String.valueOf(currentStreak),String.valueOf(longestStreak),String.valueOf(bestModeStreak[0]),String.valueOf(bestModeStreak[1]),String.valueOf(bestModeStreak[2]),String.valueOf(bestModeStreak[3]),String.valueOf(comboPoints),formatTime(getElapsed()),achievements.size() + " / " + ACHIEVEMENT_IDS.length};
            for (int i = 0; i < labels.length; i++) {
                float y = card.top + dp(132 + i * 54) - menuScroll;
                if (y < card.top + dp(108) || y > card.bottom + dp(28)) continue;
                drawStatCard(c, card, y, labels[i], values[i], i == 9 ? "MULTIPLIER BONUS" : "RECORD");
            }
            c.restore();
        } else if (screen == ACHIEVEMENTS) {
            drawCloseButton(c, card);
            p.setTextAlign(Paint.Align.CENTER);
            p.setColor(0xFFE8C77A);
            p.setTextSize(dp(13));
            c.drawText(achievements.size() + " / " + ACHIEVEMENT_IDS.length + " achievements unlocked", card.centerX(), card.top + dp(119), p);
            c.save();
            c.clipRect(card.left + dp(8), card.top + dp(145), card.right - dp(8), card.bottom - dp(16));
            for (int i = 0; i < ACHIEVEMENT_IDS.length; i++) {
                float y = card.top + dp(166 + i * 44) - menuScroll;
                if (y < card.top + dp(128) || y > card.bottom + dp(38)) continue;
                boolean done = achievements.contains(ACHIEVEMENT_IDS[i]);
                RectF row = new RectF(card.left + dp(16), y - dp(18), card.right - dp(16), y + dp(18));
                p.setColor(done ? 0xFF304B3C : 0xFF222F2A);
                c.drawRoundRect(row, dp(9), dp(9), p);
                p.setTextAlign(Paint.Align.LEFT);
                p.setColor(done ? 0xFFE8C77A : 0xFF829188);
                p.setTextSize(dp(12));
                c.drawText(done ? "✦" : "○", row.left + dp(12), y + dp(4), p);
                p.setColor(done ? 0xFFF4F0E5 : 0xFF9AA99F);
                p.setTextSize(dp(10));
                c.drawText(ACHIEVEMENT_NAMES[i], row.left + dp(32), y - dp(2), p);
                p.setColor(0xFF9AA99F);
                p.setTextSize(dp(8));
                c.drawText(ACHIEVEMENT_DESCRIPTIONS[i], row.left + dp(32), y + dp(11), p);
                p.setTextAlign(Paint.Align.RIGHT);
                p.setTextSize(dp(8));
                c.drawText(done ? "UNLOCKED" : "LOCKED", row.right - dp(9), y + dp(4), p);
            }
            c.restore();
        }
        p.setTypeface(android.graphics.Typeface.DEFAULT);
        p.setTextAlign(Paint.Align.CENTER);
    }

    private void drawFlagPreview(Canvas c, float x, float y, int color, boolean unlocked) {
        p.setColor(0xFF101A16);
        p.setStrokeWidth(dp(2));
        c.drawLine(x, y - dp(11), x, y + dp(11), p);
        c.drawLine(x - dp(5), y + dp(11), x + dp(5), y + dp(11), p);
        p.setColor(unlocked ? color : 0xFF69766E);
        PathFlag(c, x, y);
    }

    private void PathFlag(Canvas c, float x, float y) {
        android.graphics.Path flag = new android.graphics.Path();
        flag.moveTo(x, y - dp(11));
        flag.lineTo(x + dp(15), y - dp(7));
        flag.lineTo(x, y - dp(1));
        flag.close();
        c.drawPath(flag, p);
    }

    private void drawCloseButton(Canvas c, RectF card) {
        float x = card.left + dp(29), y = card.top + dp(29);
        p.setColor(0xFF30463A); c.drawCircle(x, y, dp(15), p);
        p.setColor(0xFFF4F0E5); p.setStrokeWidth(dp(1.8f)); p.setStrokeCap(Paint.Cap.ROUND);
        c.drawLine(x - dp(5), y - dp(5), x + dp(5), y + dp(5), p);
        c.drawLine(x + dp(5), y - dp(5), x - dp(5), y + dp(5), p);
    }

    private void drawShopTabs(Canvas c, RectF card) {
        float y = card.top + dp(119);
        RectF a = new RectF(card.left + dp(18), y - dp(15), card.centerX() - dp(4), y + dp(15));
        RectF b = new RectF(card.centerX() + dp(4), y - dp(15), card.right - dp(18), y + dp(15));
        p.setColor(!shopFormsTab ? 0xFF496B58 : 0xFF26382F); c.drawRoundRect(a, dp(9), dp(9), p);
        p.setColor(shopFormsTab ? 0xFF496B58 : 0xFF26382F); c.drawRoundRect(b, dp(9), dp(9), p);
        p.setTextAlign(Paint.Align.CENTER); p.setTextSize(dp(11)); p.setColor(0xFFF4F0E5);
        c.drawText("THEMES", a.centerX(), a.centerY() + dp(4), p);
        c.drawText("FORMS", b.centerX(), b.centerY() + dp(4), p);
    }

    private void drawEye(Canvas c, float x, float y) {
        p.setColor(0xFF9FB5A8); p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(dp(1.4f));
        c.drawOval(new RectF(x - dp(7), y - dp(4), x + dp(7), y + dp(4)), p);
        p.setStyle(Paint.Style.FILL); c.drawCircle(x, y, dp(2), p);
    }

    private void drawFormPreview(Canvas c, float x, float y, int form, int color) {
        p.setColor(0xFF18201F); p.setStrokeWidth(dp(2.5f)); p.setStrokeCap(Paint.Cap.ROUND);
        float poleTop = form == 3 ? y - dp(27) : y - dp(19);
        c.drawLine(x, poleTop, x, y + dp(22), p);
        c.drawLine(x - dp(9), y + dp(22), x + dp(9), y + dp(22), p);
        p.setColor(color);
        android.graphics.Path shape = new android.graphics.Path();
        float top = poleTop, left = x, right = x + dp(27), bottom = top + dp(18);
        switch (form) {
            case 1: c.drawRect(left, top, right, bottom, p); break;
            case 2: c.drawOval(left, top, right, bottom, p); break;
            case 3: c.drawRect(left, top, x + dp(32), top + dp(15), p); break;
            case 4: shape.moveTo(x,top); shape.lineTo(x+dp(16),top+dp(9)); shape.lineTo(x,bottom); shape.lineTo(x-dp(16),top+dp(9)); shape.close(); c.drawPath(shape,p); break;
            case 5: shape.moveTo(x,top); shape.lineTo(right,bottom); shape.lineTo(x,bottom); shape.close(); c.drawPath(shape,p); break;
            case 6: shape.moveTo(x,top); shape.lineTo(right,top+dp(5)); shape.lineTo(x+dp(20),bottom); shape.close(); c.drawPath(shape,p); break;
            case 7: shape.moveTo(x,top); shape.cubicTo(x+dp(9),top+dp(12),x+dp(18),top-dp(2),right,top+dp(9)); shape.lineTo(right,bottom+dp(5)); shape.cubicTo(x+dp(18),bottom-dp(4),x+dp(9),bottom+dp(10),x,bottom); shape.close(); c.drawPath(shape,p); break;
            case 8:
                shape.moveTo(x, top + dp(9));
                shape.cubicTo(x + dp(2), top - dp(2), x + dp(14), top - dp(3), x + dp(14), top + dp(6));
                shape.cubicTo(x + dp(14), top - dp(3), x + dp(26), top - dp(2), x + dp(27), top + dp(9));
                shape.cubicTo(x + dp(27), top + dp(17), x + dp(14), bottom + dp(3), x + dp(14), bottom + dp(3));
                shape.cubicTo(x + dp(14), bottom + dp(3), x, top + dp(17), x, top + dp(9));
                shape.close(); c.drawPath(shape, p); break;
            case 9: c.drawRect(left,top,right+dp(5),bottom,p); break;
            case 10:
                for(int j=0;j<10;j++){double a=-Math.PI/2+j*Math.PI/5;float rr=dp(j%2==0?14:6);float px=x+dp(13)+(float)Math.cos(a)*rr;float py=top+dp(9)+(float)Math.sin(a)*rr;if(j==0)shape.moveTo(px,py);else shape.lineTo(px,py);}shape.close();c.drawPath(shape,p);break;
            case 11: shape.moveTo(x,top);shape.lineTo(right+dp(9),top+dp(9));shape.lineTo(x,bottom);shape.lineTo(x+dp(7),top+dp(9));shape.close();c.drawPath(shape,p);break;
            case 12: c.drawRect(left,top,x+dp(13),bottom,p);p.setColor(0xFFECE5D6);c.drawRect(x+dp(13),top,right,bottom,p);break;
            case 13: shape.moveTo(x,top);shape.cubicTo(x+dp(32),top+dp(3),x+dp(22),bottom+dp(18),x+dp(5),bottom);shape.cubicTo(x+dp(9),top+dp(12),x-dp(4),top+dp(8),x,top);shape.close();c.drawPath(shape,p);break;
            case 14: shape.moveTo(x,top+dp(9));shape.lineTo(x+dp(13),top);shape.lineTo(x+dp(9),top+dp(7));shape.lineTo(x+dp(27),top+dp(7));shape.lineTo(x+dp(13),bottom);shape.lineTo(x+dp(17),top+dp(11));shape.close();c.drawPath(shape,p);break;
            case 15: shape.moveTo(x,top);shape.lineTo(x+dp(8),top+dp(6));shape.lineTo(x+dp(16),top);shape.lineTo(x+dp(23),top+dp(7));shape.lineTo(right,bottom);shape.lineTo(x+dp(8),bottom-dp(2));shape.close();c.drawPath(shape,p);break;
            default: shape.moveTo(x,top);shape.lineTo(right,top+dp(5));shape.lineTo(x,bottom);shape.close();c.drawPath(shape,p);break;
        }
    }

    private void drawSettingsRow(Canvas c, RectF card, float y, String left, String right, String hint) {
        RectF r = new RectF(card.left + dp(18), y - dp(25), card.right - dp(18), y + dp(25));
        p.setColor(0xFF26382F);
        c.drawRoundRect(r, dp(11), dp(11), p);
        p.setTextAlign(Paint.Align.LEFT);
        p.setColor(0xFFF1EEE4);
        p.setTextSize(dp(13));
        c.drawText(left, r.left + dp(12), y - dp(2), p);
        p.setColor(0xFF9FB5A8);
        p.setTextSize(dp(9));
        c.drawText(hint, r.left + dp(12), y + dp(13), p);
        p.setTextAlign(Paint.Align.RIGHT);
        p.setColor(0xFFE8C77A);
        p.setTextSize(dp(12));
        c.drawText(right, r.right - dp(12), y + dp(4), p);
    }

    private void drawStatCard(Canvas c, RectF card, float y, String label, String value, String tag) {
        RectF r = new RectF(card.left + dp(18), y - dp(25), card.right - dp(18), y + dp(25));
        p.setColor(0xFF26382F);
        c.drawRoundRect(r, dp(11), dp(11), p);
        p.setTextAlign(Paint.Align.LEFT);
        p.setColor(0xFF9FB5A8);
        p.setTextSize(dp(9));
        c.drawText(tag, r.left + dp(12), y - dp(7), p);
        p.setColor(0xFFF1EEE4);
        p.setTextSize(dp(13));
        c.drawText(label, r.left + dp(12), y + dp(12), p);
        p.setTextAlign(Paint.Align.RIGHT);
        p.setColor(0xFFE8C77A);
        p.setTextSize(dp(16));
        c.drawText(value, r.right - dp(12), y + dp(5), p);
    }

    private void drawMenuButton(Canvas c, RectF card, int index, String title, String subtitle) {
        float y = card.top + dp(108 + index * 68);
        RectF r = new RectF(card.left + dp(20), y, card.right - dp(20), y + dp(56));
        p.setColor(0xFF2B3D35);
        c.drawRoundRect(r, dp(13), dp(13), p);
        p.setTextAlign(Paint.Align.CENTER);
        p.setColor(0xFFF4F0E5);
        p.setTextSize(dp(17));
        c.drawText(title, r.centerX(), r.top + dp(24), p);
        p.setColor(0xFFB9C9BE);
        p.setTextSize(dp(11));
        c.drawText(subtitle, r.centerX(), r.top + dp(42), p);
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
        return theme >= 0 && theme < THEME_MILESTONES.length ? THEME_MILESTONES[theme] : 0;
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
            if (livesMode == 2) return;
            flags.remove(k);
        } else {
            flags.add(k);
            flagsPlacedTotal++;
            if (isMine(x, y)) {
                correctFlagsTotal++;
                checkAchievements();
            }
        }
        if (haptics) performHapticFeedback(android.view.HapticFeedbackConstants.KEYBOARD_TAP);
        saveProgress();
    }

    private void showWorldSizeDialog() {
        final String[] choices = {"INFINITE", "CLASSIC", "BRUTAL"};
        new AlertDialog.Builder(getContext()).setTitle("World size").setItems(choices, (dialog, which) -> {
            if (worldMode != which) {
                worldMode = which;
                startNewRound(true);
            }
            saveProgress();
        }).show();
    }

    private void showLivesDialog() {
        final String[] choices = {"INFINITE", "WITH LIVES", "HARDCORE"};
        new AlertDialog.Builder(getContext()).setTitle("Lives").setItems(choices, (dialog, which) -> {
            if (which == 0) {
                livesMode = 0;
            } else if (which == 2) {
                livesMode = 2;
                currentLives = 1;
            } else {
                EditText amount = new EditText(getContext());
                amount.setInputType(InputType.TYPE_CLASS_NUMBER);
                amount.setSingleLine(true);
                amount.setText(String.valueOf(configuredLives));
                new AlertDialog.Builder(getContext()).setTitle("How many lives?").setView(amount)
                    .setNegativeButton("CANCEL", null)
                    .setPositiveButton("SAVE", (d, w) -> {
                        String value = amount.getText().toString().trim();
                        try {
                            int parsed = Integer.parseInt(value);
                            if (parsed > 0) {
                                configuredLives = Math.min(999, parsed);
                                currentLives = configuredLives;
                                livesMode = 1;
                                saveProgress();
                                invalidate();
                            }
                        } catch (NumberFormatException ignored) { }
                    }).show();
                return;
            }
            if (livesMode == 1) currentLives = configuredLives;
            saveProgress();
            invalidate();
        }).show();
    }

    private void handleMenuTap(float x, float y) {
        RectF card = menuCard();
        if (screen == PAUSE) {
            for (int i = 0; i < 5; i++) {
                float top = card.top + dp(108 + i * 68);
                if (x >= card.left + dp(20) && x <= card.right - dp(20) && y >= top && y <= top + dp(56)) {
                    if (i == 0) resumeGame();
                    else if (i == 1) { screen = SHOP; menuScroll = 0; }
                    else if (i == 2) { screen = SETTINGS; menuScroll = 0; }
                    else if (i == 3) { screen = STATS; menuScroll = 0; }
                    else { screen = ACHIEVEMENTS; menuScroll = 0; }
                    invalidate();
                    return;
                }
            }
        } else if (screen == SHOP) {
            if (x < card.left + dp(58) && y < card.top + dp(58)) { screen = PAUSE; invalidate(); return; }
            if (y >= card.top + dp(102) && y <= card.top + dp(137)) {
                boolean nextTab = x >= card.centerX();
                if (nextTab != shopFormsTab) menuScroll = 0;
                shopFormsTab = nextTab;
                invalidate(); return;
            }
            if (!shopFormsTab) {
                for (int i = 0; i < THEMES.length; i++) {
                    float rowY = card.top + dp(166 + i * 38) - menuScroll;
                    if (rowY < card.top + dp(128) || rowY > card.bottom + dp(28)) continue;
                    if (y >= rowY - dp(15) && y <= rowY + dp(15)) {
                        if (unlockedThemes.contains(i)) { selectedTheme = i; saveProgress(); }
                        invalidate(); return;
                    }
                }
            } else {
                for (int i = 0; i < FLAG_FORMS.length; i++) {
                    float rowY = card.top + dp(166 + i * 38) - menuScroll;
                    if (rowY < card.top + dp(128) || rowY > card.bottom + dp(28)) continue;
                    if (y >= rowY - dp(15) && y <= rowY + dp(15)) {
                        if (x >= card.right - dp(39)) {
                            previewForm = i; screen = FORM_PREVIEW;
                        } else if (x < card.right - dp(43) && discoveredTotal >= FORM_MILESTONES[i]) {
                            selectedForm = i; saveProgress();
                        }
                        invalidate(); return;
                    }
                }
            }
        } else if (screen == SETTINGS) {
            if (x < card.left + dp(58) && y < card.top + dp(58)) { screen = PAUSE; invalidate(); return; }
            if (y > card.top + dp(105) && y < card.top + dp(160)) {
                haptics = !haptics;
                saveProgress();
                invalidate();
                return;
            }
            if (y > card.top + dp(175) && y < card.top + dp(230)) {
                showWorldSizeDialog();
                return;
            }
            if (y > card.top + dp(245) && y < card.top + dp(300)) {
                showLivesDialog();
                return;
            }
        } else if (screen == STATS || screen == ACHIEVEMENTS) {
            if (x < card.left + dp(58) && y < card.top + dp(58)) {
                screen = PAUSE;
                invalidate();
            }
        }
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        float x = event.getX(), y = event.getY();
        if (screen != GAME) {
            RectF card = menuCard();
            if (event.getAction() == MotionEvent.ACTION_DOWN) {
                menuTouchStartY = y;
                menuLastY = y;
                menuTouchStartX = x;
                menuDragging = false;
                return true;
            }
            if (event.getAction() == MotionEvent.ACTION_MOVE) {
                float totalDy = y - menuTouchStartY;
                if (screen == SHOP || screen == ACHIEVEMENTS || screen == STATS) {
                    if (Math.abs(totalDy) > dp(7)) menuDragging = true;
                    if (menuDragging) {
                        menuScroll += Math.round(menuLastY - y);
                        int count = screen == ACHIEVEMENTS ? ACHIEVEMENT_IDS.length : screen == STATS ? 13 : (shopFormsTab ? FLAG_FORMS.length : THEMES.length);
                        int contentHeight = count * (screen == ACHIEVEMENTS ? 44 : screen == STATS ? 54 : 38) + 20;
                        int viewportHeight = Math.max(0, Math.round(card.height() - dp(165)));
                        int maxScroll = Math.max(0, Math.round(dp(contentHeight) - viewportHeight));
                        menuScroll = Math.max(0, Math.min(maxScroll, menuScroll));
                        invalidate();
                    }
                }
                menuLastY = y;
                return true;
            }
            if (event.getAction() == MotionEvent.ACTION_UP) {
                if (!menuDragging) {
                    if (screen == FORM_PREVIEW) {
                        if (x < card.left + dp(58) && y < card.top + dp(58)) { screen = SHOP; invalidate(); }
                    } else handleMenuTap(x, y);
                }
                menuDragging = false;
                return true;
            }
            if (event.getAction() == MotionEvent.ACTION_CANCEL) { menuDragging = false; return true; }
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
        float cx = dp(100), cy = getHeight() - dp(145), size = dp(58), gap = dp(14);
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
        int nextX = Math.round(playerX) + dx;
        int nextY = Math.round(playerY) + dy;
        if (!isInsideBoard(nextX, nextY)) return;
        playerX = nextX;
        playerY = nextY;
        checkPlayerTile();
        if (haptics) performHapticFeedback(android.view.HapticFeedbackConstants.KEYBOARD_TAP);
        saveProgress();
    }
}
