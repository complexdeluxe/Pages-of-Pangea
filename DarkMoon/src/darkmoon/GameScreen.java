// ============================================================================
//  GameScreen.java  -  one run of Dark Moon
// ============================================================================
//  This is where onStep() from the original lives now (see update()).
//
//  The timeline of a run:
//    Stage 0      from 0:00 until stage 1 starts (~6-7 s). Shows the difficulty
//                 and the active sub modes. Nothing spawns yet.
//    Stages 1..N  switch at the exact song times in DifficultyList.java.
//                 The last 2 stages are the "endgame": "The End draws near...",
//                 blue dash trail, longer dash invincibility.
//    BREAKs       nothing new spawns.
//    DS windows   spikes come out of the floor and roof (and sometimes extra
//                 obstacles are allowed).
//    Victory      when the song reaches the end of the last stage the screen
//                 fades to black: "Victory is Yours".
//
//  The game clock follows the music's actual position, so stage changes stay
//  locked to the song even if the computer stutters.
//
//  Most sub modes are handled here: search for has_sub_mode( to find them.
//
//  "implements Screen, GameEffects" = this class keeps BOTH promises: it can
//  fill the window (Screen) and obstacles can ask it to do things (GameEffects).
// ============================================================================

package darkmoon;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.event.KeyEvent;
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class GameScreen implements Screen, GameEffects {

    private static final int TPS = GamePanel.TICKS_PER_SECOND;
    /** The original's stage timings (used for Masochist's "original rules" sizes). */
    private static final double[] ORIGINAL_STAGE_STARTS = {0, 40, 80, 120, 160, 200, 250, 300, 350, 400};

    /** PLAYING = the run is on. ENDED = dead or won, showing the end screen. */
    private enum Phase { PLAYING, ENDED }

    /** The 8 phases of the moon, in order (Dark Moon sub mode). */
    private enum MoonPhase {
        NEW_MOON("New Moon"), WAXING_CRESCENT("Waxing Crescent"), FIRST_QUARTER("First Quarter"),
        WAXING_GIBBOUS("Waxing Gibbous"), FULL_MOON("Full Moon"), WANING_GIBBOUS("Waning Gibbous"),
        THIRD_QUARTER("Third Quarter"), WANING_CRESCENT("Waning Crescent");

        final String display_name;
        MoonPhase(String display_name) { this.display_name = display_name; }
    }

    private final GamePanel panel;
    private final RunSettings settings;
    private final Difficulty difficulty;
    private final Theme theme = new ClassicTheme();
    private final List<Player> players = new ArrayList<>();
    private final List<Obstacle> obstacles = new ArrayList<>();
    private final ObstacleSpawner spawner;
    private final Spikes spikes = new Spikes();
    private final Audio.Music music;
    private final Random rng = new Random();
    private final PlayerModifiers mods = new PlayerModifiers();

    private Phase phase = Phase.PLAYING;
    private double game_time;          // seconds into the song
    private long alive_ticks;          // for the score (+1 every 5 CMU steps)
    private long ended_ticks;          // ticks since the run ended
    private int score;                 // what's shown (score_exact rounded down)
    private double score_exact;        // the real score, with the sub mode bonus (+10%, +20%, x5...)
    private final double score_multiplier;
    private int deaths;                // Practice mode
    private boolean practice_touching; // Practice: still touching the thing that "killed" you
    private int stage_number = 0;      // 0 = intro
    private boolean endgame;
    private boolean victory;
    private boolean paused;
    private boolean new_best;
    private final int best_before;

    // ---- on-screen text ----
    private String message = "";
    private double message_opacity = 0;
    private String notice = "";        // smaller line under the message (sub mode news)
    private double notice_opacity = 0;

    // ---- fades ----
    private double cover_opacity = 100;   // black cover: fades out at the start, in at victory
    private double ui_opacity = 100;
    private double bar_slide;             // the bars slide apart after the run ends
    private double red_tint;              // Practice: flashes red when you "die"
    private double hint_opacity = 100;    // the control hints fade during a blackout

    // ---- sub mode timers (all in seconds) ----
    private double blackout_left;         // > 0 = screen is blacked out
    private double blackout_warning_left; // > 0 = flickering before a blackout
    private double next_blackout = 15;
    private boolean flicker_flipped;      // Gravity Flicker's current state
    private double next_flicker = 10;
    private double flicker_warning_left;
    private double wind_timer = 10;       // next wind check
    private double wind_left;             // > 0 = a gust is blowing
    private int wind_dir;                 // -1 left, +1 right
    private MoonPhase moon_phase = null;

    public GameScreen(GamePanel panel, RunSettings settings) {
        this.panel = panel;
        this.settings = settings;
        this.difficulty = settings.difficulty();
        Arena.reset();
        this.spawner = new ObstacleSpawner(difficulty, settings);
        this.music = new Audio.Music(difficulty.song_path);
        this.best_before = SaveData.best_score(settings.save_key());
        this.score_multiplier = settings.score_multiplier();
        Controls c = Controls.player_one();
        Player p1 = new Player(0, c, 190, 190);
        p1.ghost = settings.practice;
        players.add(p1);
        // 2 player mode later: players.add(new Player(1, Controls.player_two(), 150, 190));
        if (settings.has_sub_mode(SubMode.UPSIDE_DOWN)) p1.y = Arena.roof;
    }

    @Override public void on_show() { music.play(); }

    @Override
    public void on_hide() {
        music.stop();
        Arena.reset();
    }

    private boolean has(SubMode m) { return settings.has_sub_mode(m); }

    private boolean anyone_alive() {
        for (Player p : players) if (p.is_alive()) return true;
        return false;
    }

    /** The player homing things chase (the first one still alive). */
    private Player main_player() {
        for (Player p : players) if (p.is_alive()) return p;
        return players.get(0);
    }

    /** How big/fast obstacles are right now. */
    private double intensity() {
        if (difficulty.original_rules) {
            // Masochist: exactly the original's app.stage at this point in the song.
            int original_stage = 1;
            for (int i = 1; i < ORIGINAL_STAGE_STARTS.length; i++) {
                if (game_time >= ORIGINAL_STAGE_STARTS[i]) original_stage = i + 1;
            }
            return original_stage;
        }
        return difficulty.intensity_for_stage(Math.max(1, stage_number));
    }

    /** The stage number used for colors and player speed (stage 0 looks like stage 1). */
    private int display_stage() { return Math.max(1, stage_number); }

    // ---- GameEffects: things obstacles can ask for ----
    @Override
    public void start_blackout(double seconds) {
        blackout_left = Math.max(blackout_left, seconds);
        show_notice("Blackout!");
    }

    @Override
    public double chain_duration_multiplier() { return has(SubMode.CHAIN_GANG) ? SubMode.CHAIN_GANG_MULTIPLIER : 1; }

    @Override
    public double chain_drag_multiplier() { return has(SubMode.CHAIN_GANG) ? SubMode.CHAIN_GANG_MULTIPLIER : 1; }

    // ========================================================================
    //  update - runs 60 times a second
    // ========================================================================
    @Override
    public void update(Input input) {
        if (phase == Phase.ENDED) {
            update_ended(input);
            return;
        }
        // ---- pause ----
        if (input.was_pressed(KeyEvent.VK_P) || input.was_pressed(KeyEvent.VK_ESCAPE)) {
            paused = !paused;
            if (paused) music.pause();
            else music.resume();
        }
        if (paused) {
            if (input.was_pressed(KeyEvent.VK_Q)) panel.set_screen(new MenuScreen(panel));
            return;
        }

        advance_clock();
        update_fades();
        update_stage();
        update_arena();
        update_sub_mode_timers();
        build_modifiers();

        alive_ticks++;
        if (alive_ticks % 10 == 0) {   // +1 every 5 CMU steps (= 10 of our ticks)
            // +1 point, times the sub mode bonus (x1.3 with 3 sub modes, x5 with Infernal...)
            score_exact += score_multiplier;
            score = (int) score_exact;
        }

        // ---- players ----
        for (Player p : players) {
            p.update(input, display_stage(), mods);
            if (p.dashed_this_tick) on_dash(p);
        }

        // ---- victory ----
        if (!victory && game_time >= difficulty.victory_seconds) {
            victory = true;
            obstacles.clear();
        }
        if (victory) {
            cover_opacity = Math.min(100, cover_opacity + GamePanel.STEP / 2);
            spikes.update(false, false, false, -1);
            if (cover_opacity >= 100) end_run();
            return;
        }

        // ---- obstacles move, finished ones leave, new ones arrive ----
        Player target = main_player();
        for (Obstacle o : obstacles) o.update(target);
        obstacles.removeIf(Obstacle::is_finished);   // remove every obstacle where is_finished() is true

        StageInfo stage = difficulty.stage_at(game_time);
        boolean can_spawn = stage != null && !difficulty.is_break(game_time);
        if (can_spawn) {
            List<ObstacleType> pool = new ArrayList<>(stage.obstacles);
            DangerWindow ds = difficulty.danger_at(game_time);
            if (ds != null) pool.addAll(ds.extra_obstacles);
            spawner.spawn(obstacles, pool, intensity(), obstacle_cap(ds != null));
            if (has(SubMode.CHAINED)) spawner.maybe_spawn_bonus_chain(obstacles, intensity());
            if (has(SubMode.STARFALL)) spawner.maybe_spawn_falling_star(obstacles, intensity());
        }

        update_spikes();
        check_hits();
        if (!anyone_alive()) end_run();
    }

    /** Things that happen when someone dashes: Dash Tax and Shadow Game. */
    private void on_dash(Player p) {
        if (has(SubMode.DASH_TAX) && !settings.practice) {
            int cost = settings.infernal ? SubMode.DASH_TAX_COST_INFERNAL : SubMode.DASH_TAX_COST;
            score_exact = Math.max(0, score_exact - cost);
            score = (int) score_exact;
            show_notice("-" + cost + " (Dash Tax)");
        }
        if (has(SubMode.SHADOW_GAME)) obstacles.add(new ShadowCloneObstacle(p));
    }

    /**
     * How many obstacles may be on screen right now: the difficulty's cap for
     * this stage, plus Crowded's extra (1, or 2 during a DS window).
     */
    private int obstacle_cap(boolean in_ds) {
        int cap = difficulty.cap_for_stage(display_stage());
        if (has(SubMode.CROWDED)) cap += in_ds ? 2 : 1;
        return cap;
    }

    /**
     * Moves the clock forward one tick, then nudges it toward the music's real
     * position so stage changes line up with the song.
     */
    private void advance_clock() {
        game_time += 1.0 / TPS;
        double song = music.position_seconds();
        if (song >= 0) {
            double diff = song - game_time;
            if (Math.abs(diff) > 0.5) game_time = song;   // way off (e.g. after a freeze): jump
            else game_time += diff * 0.05;                // slightly off: ease toward it
        }
    }

    private void update_fades() {
        double fade = GamePanel.STEP / 2;   // the original changed opacity by 1 every 2 steps
        message_opacity = Math.max(0, message_opacity - fade);
        notice_opacity = Math.max(0, notice_opacity - fade * 1.5);
        red_tint = Math.max(0, red_tint - 2.5);
        if (!victory && cover_opacity > 0) cover_opacity = Math.max(0, cover_opacity - fade * 2);
        boolean dark = blackout_left > 0;
        hint_opacity = dark ? Math.max(0, hint_opacity - 5) : Math.min(100, hint_opacity + 5);
    }

    private void update_stage() {
        StageInfo stage = difficulty.stage_at(game_time);
        int new_number = stage == null ? 0 : stage.number;
        if (new_number != stage_number) {
            stage_number = new_number;
            if (difficulty.is_endgame_stage(stage_number) && !endgame) {
                endgame = true;
                for (Player p : players) p.endgame = true;
                show_message("The End draws near...");
            } else if (stage_number == 1) {
                show_message("Dodge Obstacles Until the End...");
            } else if (stage_number > 1) {
                show_message("Obstacle Size and Speed Increased!");
            }
        }
        if (difficulty.is_break(game_time) && message_opacity <= 0) show_message("Break");
    }

    /** Shrinking Arena: the bars close in a little more every stage, 25% by the last one. */
    private void update_arena() {
        if (!has(SubMode.SHRINKING_ARENA)) return;
        double progress = difficulty.max_stage() <= 1 ? 0
                : Math.max(0, stage_number - 1) / (double) (difficulty.max_stage() - 1);
        double total = (Arena.NORMAL_FLOOR - Arena.NORMAL_ROOF) * SubMode.SHRINK_MAX * progress;
        double target_roof = Arena.NORMAL_ROOF + total / 2;
        double target_floor = Arena.NORMAL_FLOOR - total / 2;
        double step = 4.0 / TPS;   // the bars move 4 px per second
        Arena.roof += Math.max(-step, Math.min(step, target_roof - Arena.roof));
        Arena.floor += Math.max(-step, Math.min(step, target_floor - Arena.floor));
    }

    /** Blackout, Gravity Flicker, Wind and Dark Moon all run on timers. */
    private void update_sub_mode_timers() {
        double dt = 1.0 / TPS;
        boolean running = stage_number >= 1 && !victory;

        // ---- Blackout ----
        if (blackout_left > 0) blackout_left -= dt;
        if (has(SubMode.BLACKOUT) && running) {
            if (blackout_warning_left > 0) {
                blackout_warning_left -= dt;
                if (blackout_warning_left <= 0) blackout_left = Math.max(blackout_left, 3.0);
            } else if (blackout_left <= 0) {
                next_blackout -= dt;
                if (next_blackout <= 0) {
                    blackout_warning_left = 1.5;
                    next_blackout = 12 + rng.nextDouble() * 8;
                }
            }
        }

        // ---- Gravity Flicker ----
        if (has(SubMode.GRAVITY_FLICKER) && running) {
            if (flicker_warning_left > 0) {
                flicker_warning_left -= dt;
                if (flicker_warning_left <= 0) {
                    flicker_flipped = !flicker_flipped;
                    show_notice("Gravity flipped!");
                }
            } else {
                next_flicker -= dt;
                if (next_flicker <= 0) {
                    flicker_warning_left = 1.5;
                    next_flicker = 8 + rng.nextDouble() * 5;
                    show_notice("Gravity is about to flip...");
                }
            }
        }

        // ---- Wind ----
        if (wind_left > 0) wind_left -= dt;
        if (has(SubMode.WIND) && running) {
            wind_timer -= dt;
            if (wind_timer <= 0) {
                wind_timer = 10;
                double gust_chance = settings.infernal ? SubMode.WIND_CHANCE_INFERNAL : SubMode.WIND_CHANCE;
                if (rng.nextDouble() < gust_chance && wind_left <= 0) {
                    wind_left = 5;
                    wind_dir = rng.nextBoolean() ? 1 : -1;
                    show_notice(wind_dir == 1 ? "A gust of wind blows right  >>>" : "<<<  A gust of wind blows left");
                }
            }
        }

        // ---- Dark Moon ----
        if (has(SubMode.DARK_MOON)) {
            int index = (1 + (int) (game_time / SubMode.DARK_MOON_PHASE_SECONDS)) % 8;
            MoonPhase now = MoonPhase.values()[index];
            if (now != moon_phase) {
                String lost = moon_effect(moon_phase);
                String gained = moon_effect(now);
                if (lost != null) show_notice(lost + " restored");
                if (gained != null) show_notice(now.display_name + ": " + gained + " cut by 50%");
                moon_phase = now;
            }
        }
    }

    /** What a moon phase weakens (or null if nothing). */
    private static String moon_effect(MoonPhase phase) {
        if (phase == null) return null;
        return switch (phase) {
            case NEW_MOON -> "Dash distance";
            case FULL_MOON -> "Jump height";
            case FIRST_QUARTER -> "Dash invincibility";
            case THIRD_QUARTER -> "Fast fall speed";
            default -> null;
        };
    }

    /** Works out every multiplier for the player this tick. */
    private void build_modifiers() {
        mods.gravity = 1;
        mods.jump_height = 1;
        mods.dash_length = 1;
        mods.i_frames = 1;
        mods.fast_fall = 1;
        mods.dash_cooldown = 0;
        // Heavy and Featherweight: +50% / -50%. With both on (Infernal) they cancel out.
        if (has(SubMode.HEAVY) != has(SubMode.FEATHERWEIGHT)) {   // "!=" on booleans = exactly one is on
            if (has(SubMode.HEAVY)) {
                mods.gravity = SubMode.HEAVY_GRAVITY;
                mods.jump_height = SubMode.HEAVY_JUMP;
            } else {
                mods.gravity = SubMode.FEATHER_GRAVITY;
                mods.jump_height = SubMode.FEATHER_JUMP;
            }
        }
        if (has(SubMode.GLASS_CANNON)) mods.i_frames *= SubMode.GLASS_CANNON_IFRAMES;
        if (has(SubMode.DASH_TAX)) {
            mods.dash_cooldown = settings.infernal ? SubMode.DASH_TAX_COOLDOWN_INFERNAL : SubMode.DASH_TAX_COOLDOWN;
        }
        if (moon_phase != null) {
            double cut = SubMode.DARK_MOON_CUT;
            switch (moon_phase) {
                case NEW_MOON -> mods.dash_length *= cut;
                case FULL_MOON -> mods.jump_height *= cut;
                case FIRST_QUARTER -> mods.i_frames *= cut;
                case THIRD_QUARTER -> mods.fast_fall *= cut;
                default -> { }
            }
        }
        int dir = 1;
        if (has(SubMode.UPSIDE_DOWN)) dir = -dir;
        if (flicker_flipped) dir = -dir;
        mods.base_gravity_dir = dir;
        // Wind eases in and out over the first/last second of the gust.
        double strength = wind_left > 0 ? Math.min(1, Math.min(wind_left, 5 - wind_left)) : 0;
        mods.wind = wind_dir * SubMode.WIND_PUSH * strength;
    }

    private void update_spikes() {
        DangerWindow now = difficulty.danger_at(game_time);
        boolean ds = now != null && now.spikes;
        boolean bed = has(SubMode.SPIKE_FLOOR) && stage_number >= 1;
        DangerWindow next = difficulty.next_danger_after(game_time);
        double until_next = next == null ? -1 : next.start_seconds - game_time;
        if (has(SubMode.SPIKE_FLOOR) && stage_number == 0) {
            until_next = difficulty.first_stage_start() - game_time;   // warn before they come up for good
        }
        spikes.update(bed || ds, bed && ds, has(SubMode.HARDCORE_STAGES) && ds, until_next);
    }

    /** Did anything hit anyone? Kills them (or counts a death in Practice). */
    private void check_hits() {
        Rectangle2D world = new Rectangle2D.Double(0, 0, GamePanel.WORLD_SIZE, GamePanel.WORLD_SIZE);
        for (Player p : players) {
            if (!p.is_alive()) continue;
            boolean hit = false;
            // Every obstacle gets a chance to act on the player (chains grab,
            // boulders push, fields flip gravity) even if something already hit.
            for (Obstacle o : obstacles) {
                // A mirrored obstacle (Mirror sub mode) lives in a flipped world, so
                // flip the player into that world, check, then flip back.
                if (o.mirrored) p.mirror();
                if (o.interact(p, this)) hit = true;
                if (o.mirrored) p.mirror();
            }
            if (spikes.is_dangerous()
                    && (spikes.danger_zone(true).intersects(p.bounds()) || spikes.danger_zone(false).intersects(p.bounds()))) {
                hit = true;
            }
            if (!world.intersects(p.bounds())) {
                hit = true;                                       // left the screen
                if (p.ghost) p.x = Math.max(0, Math.min(GamePanel.WORLD_SIZE - Player.SIZE, p.x));   // Practice: put them back
            }
            if (p.is_invincible()) hit = false;                   // dash i-frames
            if (p.ghost) {
                // Practice: count a death once per touch, tint the screen red.
                if (hit && !practice_touching) {
                    deaths++;
                    red_tint = 45;
                }
                practice_touching = hit;
            } else if (hit) {
                p.die();
            }
        }
    }

    private void end_run() {
        phase = Phase.ENDED;
        for (Player p : players) {
            if (p.is_alive()) {
                p.die();
                p.survived = victory;
            }
        }
        music.stop();
        if (!victory) Audio.play_random_death_sound();
        if (settings.saves_progress()) {
            new_best = SaveData.submit_score(settings.save_key(), score);
            if (victory) SaveData.mark_cleared(difficulty.id);
        }
    }

    private void update_ended(Input input) {
        ended_ticks++;
        double fade = GamePanel.STEP / 2;
        for (Player p : players) {
            p.opacity = Math.max(0, p.opacity - fade);
            p.update(input, display_stage(), mods);   // only fades the dash trail now
        }
        ui_opacity = Math.max(0, ui_opacity - fade * 2);
        bar_slide += .35 * fade;
        message_opacity = Math.max(0, message_opacity - fade);
        notice_opacity = Math.max(0, notice_opacity - fade);
        spikes.update(false, false, false, -1);

        if (ended_ticks > TPS) {   // wait a second so you don't skip it by accident
            if (input.was_pressed(KeyEvent.VK_R)) {
                panel.set_screen(new GameScreen(panel, settings));        // same settings again
            } else if (input.was_pressed(KeyEvent.VK_ENTER) || input.was_pressed(KeyEvent.VK_ESCAPE)) {
                // (Not Space: you're probably mashing jump when you die.)
                panel.set_screen(new MenuScreen(panel));                  // back to the menu
            }
        }
    }

    private void show_message(String text) {
        message = text;
        message_opacity = 100;
    }

    private void show_notice(String text) {
        notice = text;
        notice_opacity = 100;
    }

    // ========================================================================
    //  render - draws everything, back to front
    // ========================================================================
    @Override
    public void render(Graphics2D g0) {
        Graphics2D g = (Graphics2D) g0.create();
        int size = GamePanel.WORLD_SIZE;

        boolean flicker_now = blackout_warning_left > 0 && (int) (blackout_warning_left * 12) % 2 == 0;
        boolean dark = blackout_left > 0 || flicker_now;
        if (has(SubMode.SPOTLIGHT) && phase == Phase.PLAYING) {
            // Everything as outlines, then the normal picture only inside a circle around you.
            draw_playfield(g, true, outline_opacity(dark, true));
            Player p = main_player();
            double r = SubMode.SPOTLIGHT_RADIUS;
            Graphics2D lit = (Graphics2D) g.create();
            lit.clip(new Ellipse2D.Double(p.center_x() - r, p.center_y() - r, r * 2, r * 2));
            draw_playfield(lit, false, 100);
            lit.dispose();
            g.setColor(Colors.with_opacity(theme.outline(), 30));
            g.draw(new Ellipse2D.Double(p.center_x() - r, p.center_y() - r, r * 2, r * 2));
        } else {
            draw_playfield(g, dark, outline_opacity(dark, false));
        }

        if (cover_opacity > 0) {
            g.setColor(Colors.with_opacity(Color.BLACK, cover_opacity));
            g.fillRect(0, 0, size, size);
            for (Player p : players) p.draw(g, theme);   // you stay visible over the fade
        }
        g.dispose();

        if (red_tint > 0) {   // Practice: a red flash on every "death"
            g0.setColor(Colors.with_opacity(Colors.get("red"), red_tint));
            g0.fillRect(0, 0, size, size);
        }
        if (flicker_warning_left > 0 && (int) (flicker_warning_left * 8) % 2 == 0) {
            // Gravity Flicker warning: the edges glow.
            g0.setColor(Colors.with_opacity(theme.inverse_field_color(), 60));
            g0.setStroke(new BasicStroke(6f));
            g0.draw(new Rectangle2D.Double(3, Arena.roof + 3, size - 6, Arena.height() - 6));
        }

        draw_bars(g0);
        draw_labels(g0);
        if (stage_number == 0 && phase == Phase.PLAYING) draw_intro(g0);

        Hud.draw_text(g0, message, 200, 200, Assets.font(Font.PLAIN, 18), theme.text(), message_opacity);
        Hud.draw_text(g0, notice, 200, 228, Assets.font(Font.PLAIN, 11), theme.text(), notice_opacity);

        if (phase == Phase.ENDED) draw_end_screen(g0);
        if (paused && phase == Phase.PLAYING) {
            g0.setColor(new Color(0, 0, 0, 150));
            g0.fillRect(0, 0, size, size);
            Hud.draw_text(g0, "Paused", 200, 180, Assets.font(Font.PLAIN, 28), theme.text(), 100);
            Hud.draw_text(g0, "P to resume     Q to quit to menu", 200, 215, Assets.font(Font.PLAIN, 10), theme.text(), 80);
        }
    }

    /**
     * How visible obstacle outlines are (0-100) in the dark:
     *   Blackout alone 50%, Spotlight alone 50%, both together 25%,
     *   Infernal only 10%. (Inside the spotlight you see everything normally.)
     */
    private double outline_opacity(boolean dark, boolean spotlight) {
        if (settings.infernal) return 100 * SubMode.INFERNAL_OUTLINE;
        double opacity = 100;
        if (dark) opacity *= SubMode.BLACKOUT_OUTLINE;
        if (spotlight) opacity *= SubMode.SPOTLIGHT_OUTLINE;
        return opacity;
    }

    /**
     * Everything inside the playfield: background, moon, spawn warnings,
     * obstacles, spikes, players, wind.
     * outline_only = Blackout / Spotlight look (black, white outlines only).
     * outline_opacity = how visible the obstacle outlines are then (0-100).
     */
    private void draw_playfield(Graphics2D g, boolean outline_only, double outline_opacity) {
        int size = GamePanel.WORLD_SIZE;
        int stage = display_stage();
        Color outline = Colors.with_opacity(theme.outline(), outline_opacity);

        if (outline_only) {
            g.setColor(Color.BLACK);
            g.fillRect(0, 0, size, size);
        } else {
            g.setPaint(theme.background(stage, Math.min(1, game_time / difficulty.victory_seconds)));
            g.fillRect(0, 0, size, size);
            if (moon_phase != null) draw_moon(g);
        }

        draw_spawn_indicators(g);

        for (Obstacle o : obstacles) {
            Graphics2D og = o.mirrored ? mirrored(g) : g;   // Mirror: draw it flipped
            if (outline_only) o.draw_outline(og, outline);
            else o.draw(og, theme, stage);
            if (og != g) og.dispose();
        }
        spikes.draw(g, theme, outline_only);
        for (Player p : players) {
            if (outline_only) p.draw_outline(g, theme.outline());   // you always stay fully visible
            else p.draw(g, theme);
        }
        if (wind_left > 0) draw_wind(g);
    }

    /**
     * A copy of the pen that draws everything flipped left <-> right, for
     * obstacles coming from the left (Mirror). translate + scale(-1, 1) is
     * "move the origin to the right edge, then point x the other way".
     */
    private static Graphics2D mirrored(Graphics2D g) {
        Graphics2D flipped = (Graphics2D) g.create();
        flipped.translate(GamePanel.WORLD_SIZE, 0);
        flipped.scale(-1, 1);
        return flipped;
    }

    /**
     * A red glow at the edge of the screen where each incoming obstacle will
     * appear: at the top for an Upper Pillar, the bottom for a Lower Pillar,
     * top AND bottom for a Gap, around its height for floating things.
     */
    private void draw_spawn_indicators(Graphics2D g) {
        int size = GamePanel.WORLD_SIZE;
        Color red = theme.spawn_indicator();
        double pulse = 0.75 + 0.25 * Math.sin(game_time * 14);
        for (Obstacle o : obstacles) {
            if (o instanceof LaserObstacle || o instanceof ShadowCloneObstacle) continue;   // they warn on their own
            // A mirrored obstacle's glow is drawn flipped, so it shows on the LEFT edge.
            Graphics2D g0 = g;
            if (o.mirrored) g = mirrored(g0);
            for (Shape s : o.visual_shapes()) {
                Rectangle2D b = s.getBounds2D();
                if (b.getMinX() > size - 12) {
                    // Coming from the right: glow on the right edge, as tall as the shape.
                    double strength = Math.max(0.3, 1 - (b.getMinX() - size) / 300) * pulse;
                    double top = Math.max(Arena.roof, b.getMinY());
                    double bottom = Math.min(Arena.floor, b.getMaxY());
                    if (bottom <= top) continue;
                    g.setPaint(new GradientPaint(size - 40, 0, Colors.with_opacity(red, 0),
                            size, 0, Colors.with_opacity(red, 65 * strength)));
                    g.fill(new Rectangle2D.Double(size - 40, top, 40, bottom - top));
                } else if (b.getMaxY() < Arena.roof + 2) {
                    // Coming from the sky: glow along the top, as wide as the shape.
                    double left = Math.max(0, b.getMinX() - 10);
                    double right = Math.min(size, b.getMaxX() + 10);
                    if (right <= left) continue;
                    g.setPaint(new GradientPaint(0, (float) Arena.roof, Colors.with_opacity(red, 65 * pulse),
                            0, (float) Arena.roof + 30, Colors.with_opacity(red, 0)));
                    g.fill(new Rectangle2D.Double(left, Arena.roof, right - left, 30));
                }
            }
            if (o.mirrored) {
                g.dispose();
                g = g0;
            }
        }
    }

    /** Dark Moon: the moon in the sky, drawn in its current phase. */
    private void draw_moon(Graphics2D g) {
        double cx = 345, cy = Arena.roof + 45, r = 22;
        // fraction: 0 = new, 0.5 = full, back to 1 = new again
        double fraction = moon_phase.ordinal() / 8.0;
        double lit = (1 - Math.cos(fraction * 2 * Math.PI)) / 2;   // how much of the face is lit, 0..1
        boolean waxing = fraction < 0.5;
        Ellipse2D.Double disk = new Ellipse2D.Double(cx - r, cy - r, r * 2, r * 2);
        g.setColor(Colors.with_opacity(Color.BLACK, 55));
        g.fill(disk);
        // The lit half (right side when waxing, left when waning), then widen it
        // or narrow it with an ellipse to get crescents and gibbous moons.
        Area half = new Area(new Rectangle2D.Double(waxing ? cx : cx - r, cy - r, r, r * 2));
        half.intersect(new Area(disk));
        double ew = r * Math.abs(1 - 2 * lit);
        Area ellipse = new Area(new Ellipse2D.Double(cx - ew, cy - r, ew * 2, r * 2));
        if (lit < 0.5) half.subtract(ellipse);
        else half.add(ellipse);
        g.setColor(theme.moon());
        g.fill(half);
        g.setColor(Colors.with_opacity(theme.moon(), 50));
        g.setStroke(new BasicStroke(1f));
        g.draw(disk);
    }

    /** Wind streaks blowing across the screen. */
    private void draw_wind(Graphics2D g) {
        g.setColor(Colors.with_opacity(Color.WHITE, 35));
        g.setStroke(new BasicStroke(1.2f));
        for (int i = 0; i < 12; i++) {
            double y = Arena.roof + 15 + (i * 53) % Math.max(1, (int) Arena.height() - 30);
            double travel = (game_time * 260 + i * 97) % 480;
            double x = wind_dir > 0 ? travel - 40 : 440 - travel;
            g.draw(new Line2D.Double(x, y, x - 30 * wind_dir, y));
        }
    }

    private void draw_bars(Graphics2D g) {
        g.setStroke(new BasicStroke(1f));
        Rectangle2D roof = new Rectangle2D.Double(-5, -75 - bar_slide, 410, Arena.roof + 75);
        Rectangle2D floor = new Rectangle2D.Double(-5, Arena.floor + bar_slide, 410, 480 - Arena.floor);
        // "new Rectangle2D[] {roof, floor}" = a 2-item array made on the spot.
        for (Rectangle2D r : new Rectangle2D[] {roof, floor}) {
            g.setColor(theme.bar_fill());
            g.fill(r);
            g.setColor(theme.bar_border());
            g.draw(r);
        }
    }

    private void draw_labels(Graphics2D g) {
        Font hint = new Font(Font.SANS_SERIF, Font.BOLD | Font.ITALIC, 1).deriveFont(7.5f);
        Font label = Assets.font(Font.PLAIN, 18);
        Color text = theme.text();
        Controls c = Controls.player_one();
        double hints = Math.min(ui_opacity, hint_opacity);
        double top_y = Arena.roof - 15, bottom_y = Arena.floor + 15;

        Hud.draw_text(g, "Press |" + c.left_name + "| and |" + c.right_name + "| to move left and right", 75, bottom_y, hint, theme.hint_text(), hints);
        Hud.draw_text(g, "Press |" + c.fast_fall_name + "| in the air to fall down faster", 315, bottom_y, hint, theme.hint_text(), hints);
        Hud.draw_text(g, "Press |" + c.jump_name + "| to jump into the air", 65, top_y, hint, theme.hint_text(), hints);
        Hud.draw_text(g, "Press |" + c.dash_name + "| to dash either left or right", 330, top_y, hint, theme.hint_text(), hints);

        Hud.draw_text(g, Hud.format_time(game_time), 240, top_y, label, text, ui_opacity);
        Hud.draw_text(g, "Stage:", 185, bottom_y, label, text, ui_opacity);
        Hud.draw_text(g, Integer.toString(stage_number), 230, bottom_y, Assets.font(Font.PLAIN, theme.stage_number_size(stage_number)),
                theme.stage_number_fill(stage_number), theme.stage_number_border(stage_number), ui_opacity);

        if (phase == Phase.PLAYING) {
            if (victory) Hud.draw_text(g, "Victory is Yours", 160, top_y, Assets.font(Font.PLAIN, 7.5f), text, 100);
            else if (settings.practice) {
                // Practice: the death count sits where the score would be, in red,
                // with a tiny "deaths" label above it.
                Hud.draw_text(g, Integer.toString(deaths), 160, top_y + 1, label, Colors.get("salmon"), 100);
                Hud.draw_text(g, "DEATHS", 160, top_y - 11, Assets.font(Font.PLAIN, 5), Colors.get("salmon"), 80);
            }
            else Hud.draw_text(g, Integer.toString(score), 160, top_y, label, text, 100);
        }
        Player p = players.get(0);
        if (has(SubMode.DASH_TAX) && p.dash_cooldown_left() > 0 && phase == Phase.PLAYING) {
            Hud.draw_text(g, String.format("Dash %.1fs", p.dash_cooldown_left()), 200, Arena.roof + 12,
                    Assets.font(Font.PLAIN, 9), text, 70);
        }
        if (DevMode.is_active()) {
            Hud.draw_text(g, "DEV MODE - nothing is saved", 200, Arena.floor - 10, Assets.font(Font.ITALIC, 8), text, 35);
        }
    }

    /** Stage 0: the difficulty name and which sub modes are on. */
    private void draw_intro(Graphics2D g) {
        double time_left = difficulty.first_stage_start() - game_time;
        double opacity = Math.min(100, time_left * 100);   // fades out in the last second
        Color text = theme.text();
        Hud.draw_text(g, settings.title(), 200, 90, Assets.font(Font.PLAIN, 22), text, opacity);
        List<String> lines = new ArrayList<>();
        for (SubMode m : settings.active_sub_modes()) lines.add(m.display_name);
        String joined = lines.isEmpty() ? "No sub modes" : String.join("  -  ", lines);
        // Wrap the list of names onto several short lines.
        List<String> rows = wrap(joined, 62);
        double y = 120;
        for (String row : rows) {
            Hud.draw_text(g, row, 200, y, Assets.font(Font.PLAIN, 9), text, opacity * 0.9);
            y += 14;
        }
        if (score_multiplier != 1 && !settings.practice) {
            Hud.draw_text(g, String.format("Score x%.1f", score_multiplier), 200, y + 4,
                    Assets.font(Font.PLAIN, 10), Colors.get("gold"), opacity);
            y += 14;
        }
        Hud.draw_text(g, "Get ready...  " + (int) Math.ceil(Math.max(0, time_left)), 200, y + 14,
                Assets.font(Font.PLAIN, 12), Colors.get("gold"), opacity);
    }

    /** Splits text into lines of at most "width" characters, breaking at spaces. */
    private static List<String> wrap(String text, int width) {
        List<String> rows = new ArrayList<>();
        StringBuilder row = new StringBuilder();
        for (String word : text.split(" ")) {
            if (row.length() + word.length() + 1 > width && row.length() > 0) {
                rows.add(row.toString().trim());
                row.setLength(0);
            }
            row.append(word).append(' ');
        }
        if (row.length() > 0) rows.add(row.toString().trim());
        return rows;
    }

    private void draw_end_screen(Graphics2D g) {
        Color text = theme.text();
        double dim = Math.min(55, ended_ticks * 1.5);   // dim the field so the text is readable
        g.setColor(Colors.with_opacity(Color.BLACK, dim));
        g.fillRect(0, 0, GamePanel.WORLD_SIZE, GamePanel.WORLD_SIZE);

        String headline = victory ? "Victory is Yours" : Integer.toString(score);
        Hud.draw_text(g, headline, 200, 190, Assets.font(Font.PLAIN, 28), text, 100);
        String detail = settings.practice ? "Deaths: " + deaths
                : victory ? "Score: " + score : "Stage " + stage_number;
        Hud.draw_text(g, settings.title() + "  -  " + detail, 200, 222, Assets.font(Font.PLAIN, 11), text, 90);

        double appear = Math.min(100, (ended_ticks - TPS) * 2.0);
        if (appear <= 0) return;
        Font small = Assets.font(Font.PLAIN, 11);
        String best;
        if (settings.practice) best = "Practice run: nothing saved";
        else if (DevMode.is_active()) best = "Dev mode: nothing saved";
        else if (new_best) best = "NEW BEST!  (old best " + best_before + ")";
        else best = "Best: " + Math.max(best_before, score);
        Hud.draw_text(g, best, 200, 245, small, new_best ? Colors.get("gold") : text, appear);
        if (victory && difficulty == DifficultyList.HARD && settings.saves_progress()) {
            Hud.draw_text(g, "Eternity is now unlocked...", 200, 268, small, Colors.get("aquamarine"), appear);
        }
        Hud.draw_text(g, "R  retry          Enter  menu", 200, 305, small, text, appear * 0.8);
    }
}
