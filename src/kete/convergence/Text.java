package kete.convergence;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.TextPanelAPI;
import com.fs.starfarer.api.ui.LabelAPI;
import com.fs.starfarer.api.ui.TooltipMakerAPI;
import com.fs.starfarer.api.util.Misc;
import org.apache.log4j.Logger;
import org.json.JSONArray;
import org.json.JSONObject;

import java.awt.Color;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Player-facing text from data/strings/convergence_text.json, so it can be
 * edited without touching code. See the file's header for the format.
 */
public final class Text {
    private static final Logger log = Global.getLogger(Text.class);
    public static final String PATH = "data/strings/convergence_text.json";
    private static final Map<String, List<String>> text = new HashMap<>();
    /** Placeholders filled in without highlighting (grammar, ship-name fragments). */
    private static final java.util.Set<String> PLAIN = new java.util.HashSet<>(java.util.Arrays.asList("s", "was", "ship"));

    private Text() {}

    public static void load() {
        text.clear();
        try {
            JSONObject j = Global.getSettings().getMergedJSONForMod(PATH, ConvIds.MOD_ID);
            JSONArray names = j.names();
            if (names == null) return;
            for (int i = 0; i < names.length(); i++) {
                String key = names.getString(i);
                List<String> paras = new ArrayList<>();
                JSONArray arr = j.optJSONArray(key);
                if (arr != null) {
                    for (int k = 0; k < arr.length(); k++) paras.add(clean(key, arr.getString(k)));
                } else {
                    paras.add(clean(key, j.getString(key)));
                }
                text.put(key, paras);
            }
            log.info("Convergence: loaded " + text.size() + " text entries");
        } catch (Exception ex) {
            log.error("Convergence: could not load " + PATH, ex);
            Guard.notice("config:" + PATH, "The Convergence couldn't read " + PATH + "; its dialogs will show placeholders. "
                    + "Details are in starsector.log.");
        }
    }

    /** The game's text panels treat '%' as a formatting code; keep it out. */
    private static String clean(String key, String s) {
        if (s.indexOf('%') < 0) return s;
        log.warn("Convergence: '%' in text entry " + key + " replaced with 'percent'");
        return s.replace("%", " percent");
    }

    private static List<String> raw(String key) {
        List<String> p = text.get(key);
        if (p == null) {
            log.warn("Convergence: missing text entry " + key);
            return Collections.singletonList("[" + key + "]");
        }
        return p;
    }

    private static final class Para {
        String body;
        Color color;          // whole-paragraph colour, or null
        final List<String> values = new ArrayList<>();
    }

    private static Para para(String template, String... kv) {
        Para p = new Para();
        String s = template;
        if (s.startsWith("!h ")) {
            p.color = Misc.getHighlightColor();
            s = s.substring(3);
        } else if (s.startsWith("!good ")) {
            p.color = Misc.getPositiveHighlightColor();
            s = s.substring(6);
        } else if (s.startsWith("!bad ")) {
            p.color = Misc.getNegativeHighlightColor();
            s = s.substring(5);
        }
        for (int i = 0; i + 1 < kv.length; i += 2) {
            String token = "{" + kv[i] + "}";
            String v = kv[i + 1] == null ? "" : kv[i + 1];
            if (s.contains(token)) {
                s = s.replace(token, v);
                if (!v.trim().isEmpty() && !PLAIN.contains(kv[i])) p.values.add(v.trim());
            }
        }
        p.body = s;
        return p;
    }

    /** One line of text (an option label, a title): the first paragraph, placeholders filled in. */
    public static String get(String key, String... kv) {
        return para(raw(key).get(0), kv).body;
    }

    /** Adds every paragraph of an entry to a dialog's text panel, highlighting the filled-in values. */
    public static void add(TextPanelAPI panel, String key, String... kv) {
        for (String t : raw(key)) {
            Para p = para(t, kv);
            if (p.color != null) {
                panel.addPara(p.body, p.color);
            } else {
                panel.addPara(p.body);
                if (!p.values.isEmpty()) panel.highlightInLastPara(Misc.getHighlightColor(), p.values.toArray(new String[0]));
            }
        }
    }

    /** Adds every paragraph of an entry to a tooltip (intel descriptions). */
    public static void add(TooltipMakerAPI info, float pad, String key, String... kv) {
        for (String t : raw(key)) {
            Para p = para(t, kv);
            LabelAPI l = p.color != null ? info.addPara(p.body, p.color, pad)
                    : info.addPara(p.body, pad);
            if (p.color == null && !p.values.isEmpty()) {
                l.setHighlight(p.values.toArray(new String[0]));
                l.setHighlightColor(Misc.getHighlightColor());
            }
        }
    }

    /** "1 day" / "5 days". */
    public static String days(float d) {
        int n = (int) Math.ceil(d);
        return n + (n == 1 ? " day" : " days");
    }

    public static String plural(int n) {
        return n == 1 ? "" : "s";
    }
}
